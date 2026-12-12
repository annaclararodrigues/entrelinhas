package com.entrelinhas.auth.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.entrelinhas.reader.domain.Reader;
import com.entrelinhas.reader.domain.ReaderModel;

/**
 * Opaque refresh tokens with rotation and reuse detection (ADR 005). Only the SHA-256
 * hash is stored: the token is 256 random bits, so a fast hash is enough and can be
 * looked up through the unique index.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

	private static final int TOKEN_BYTES = 32;

	private final SecureRandom random = new SecureRandom();

	private final RefreshTokenRepository tokens;

	private final RefreshTokenProperties properties;

	private final Clock clock;

	/** Each login starts a new family, so reuse revokes only that device (RN09). */
	@Transactional
	public String startFamily(Reader reader) {
		return issue(reader, UUID.randomUUID(), clock.instant());
	}

	/**
	 * Rejections are returned instead of thrown: an exception would roll back the family
	 * revocation that reuse detection just made.
	 */
	@Transactional
	public Rotation rotate(String rawToken) {
		Instant now = clock.instant();
		String hash = hash(rawToken);
		RefreshToken current = tokens.findByTokenHash(hash).orElse(null);

		if (current == null || current.isExpiredAt(now)) {
			return new Rotation.Rejected(false);
		}
		if (current.isRevoked()) {
			// Two tabs refreshing together, or a lost response: a race, not a stolen copy
			if (current.wasRotatedWithin(properties.reuseGracePeriod(), now)) {
				return new Rotation.Rejected(true);
			}
			int revoked = revokeFamily(current.getFamilyId(), RevocationReason.REUSE, now);
			log.warn("Refresh token reuse detected: family {} revoked ({} active tokens)", current.getFamilyId(),
					revoked);
			return new Rotation.Rejected(false);
		}
		// The conditional update makes a concurrent request with the same token lose here
		if (tokens.revoke(hash, RevocationReason.ROTATED, now) == 0) {
			return new Rotation.Rejected(true);
		}
		String next = issue(current.getReader(), current.getFamilyId(), now);
		return new Rotation.Rotated(ReaderModel.from(current.getReader()), next);
	}

	/**
	 * Ends the device's session (RN10): the whole family, even when the token was already
	 * replaced, so a newer token the browser never received dies too. Unknown tokens are
	 * ignored, so logging out twice is harmless.
	 */
	@Transactional
	public void endSession(String rawToken) {
		tokens.findByTokenHash(hash(rawToken))
			.ifPresent(token -> revokeFamily(token.getFamilyId(), RevocationReason.LOGOUT, clock.instant()));
	}

	// Revoked tokens are kept until they expire, because they are what detects reuse
	@Scheduled(cron = "${app.refresh-token.cleanup-cron}", zone = "UTC")
	@Transactional
	public void deleteExpired() {
		int deleted = tokens.deleteExpired(clock.instant());
		log.info("Deleted {} expired refresh tokens", deleted);
	}

	private int revokeFamily(UUID familyId, RevocationReason reason, Instant now) {
		// Waits for a rotation still running, so the token it creates is revoked too
		tokens.lockFamily(familyId);
		return tokens.revokeFamily(familyId, reason, now);
	}

	private String issue(Reader reader, UUID familyId, Instant now) {
		byte[] bytes = new byte[TOKEN_BYTES];
		random.nextBytes(bytes);
		String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		tokens.save(new RefreshToken(reader, hash(rawToken), familyId, now.plus(properties.ttl())));
		return rawToken;
	}

	static String hash(String rawToken) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException ex) {
			// Every Java runtime is required to provide SHA-256
			throw new IllegalStateException(ex);
		}
	}

	public sealed interface Rotation {

		record Rotated(ReaderModel reader, String refreshToken) implements Rotation {
		}

		/**
		 * {@code recentlyReplaced}: a newer token was issued moments ago (race, not
		 * reuse).
		 */
		record Rejected(boolean recentlyReplaced) implements Rotation {
		}

	}

}
