package com.entrelinhas.auth.domain;

import jakarta.annotation.PostConstruct;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.entrelinhas.auth.domain.RefreshTokenService.Rotation;
import com.entrelinhas.reader.domain.Reader;
import com.entrelinhas.reader.domain.ReaderRepository;
import com.entrelinhas.reader.domain.ReaderModel;

/**
 * No {@code @Transactional}: each repository call already runs in its own transaction,
 * and a surrounding one would hold a database connection while BCrypt works (~100 ms).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

	private final ReaderRepository readers;

	private final PasswordEncoder passwordEncoder;

	private final PasswordPolicy passwordPolicy;

	private final AccessTokenService accessTokens;

	private final RefreshTokenService refreshTokens;

	// Checked when the email does not exist, so a failed login takes the same time either
	// way
	private String dummyHash;

	@PostConstruct
	void prepareDummyHash() {
		this.dummyHash = passwordEncoder.encode("timing-protection-placeholder");
	}

	public AuthSession register(String name, String email, String rawPassword) {
		String password = PasswordPolicy.normalize(rawPassword);
		passwordPolicy.check(password, email);

		if (readers.existsByEmail(email)) {
			throw new EmailAlreadyRegisteredException();
		}
		Reader reader = new Reader(name, email, passwordEncoder.encode(password));
		try {
			readers.saveAndFlush(reader);
		}
		catch (DataIntegrityViolationException ex) {
			// Two simultaneous registrations with the same email
			throw new EmailAlreadyRegisteredException();
		}
		return startSession(reader);
	}

	public AuthSession login(String email, String rawPassword) {
		String password = PasswordPolicy.normalize(rawPassword);
		Reader reader = readers.findByEmail(email).orElse(null);
		// Past 72 bytes BCrypt would compare only the start, so a longer password never
		// matches
		boolean matches = PasswordPolicy.fitsInBcrypt(password)
				&& passwordEncoder.matches(password, reader != null ? reader.getPasswordHash() : dummyHash);

		if (reader == null || !matches) {
			throw new InvalidCredentialsException();
		}
		return startSession(reader);
	}

	public AuthSession refresh(String refreshToken) {
		if (refreshToken == null || refreshToken.isBlank()) {
			throw new InvalidRefreshTokenException(false);
		}
		return switch (refreshTokens.rotate(refreshToken)) {
			case Rotation.Rotated(ReaderModel reader, String newRefreshToken) -> session(reader, newRefreshToken);
			case Rotation.Rejected(boolean recentlyReplaced) ->
				throw new InvalidRefreshTokenException(recentlyReplaced);
		};
	}

	public void logout(String refreshToken) {
		if (refreshToken != null && !refreshToken.isBlank()) {
			refreshTokens.endSession(refreshToken);
		}
	}

	private AuthSession startSession(Reader reader) {
		return session(ReaderModel.from(reader), refreshTokens.startFamily(reader));
	}

	private AuthSession session(ReaderModel reader, String refreshToken) {
		return new AuthSession(accessTokens.issue(reader.id()), reader, refreshToken);
	}

}
