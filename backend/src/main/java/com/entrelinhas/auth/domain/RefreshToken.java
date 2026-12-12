package com.entrelinhas.auth.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.entrelinhas.reader.domain.Reader;

/**
 * Revocation happens through conditional updates in {@link RefreshTokenRepository}, so
 * two concurrent requests can never both rotate the same token.
 */
@Entity
@Table(name = "refresh_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reader_id", nullable = false, updatable = false)
	private Reader reader;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(name = "token_hash", nullable = false, unique = true, length = 64, updatable = false)
	private String tokenHash;

	@Column(name = "family_id", nullable = false, updatable = false)
	private UUID familyId;

	@Column(name = "expires_at", nullable = false, updatable = false)
	private Instant expiresAt;

	@Column(name = "revoked_at")
	private Instant revokedAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "revoked_reason", length = 20)
	private RevocationReason revokedReason;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	RefreshToken(Reader reader, String tokenHash, UUID familyId, Instant expiresAt) {
		this.reader = reader;
		this.tokenHash = tokenHash;
		this.familyId = familyId;
		this.expiresAt = expiresAt;
	}

	boolean isExpiredAt(Instant now) {
		return !expiresAt.isAfter(now);
	}

	boolean isRevoked() {
		return revokedAt != null;
	}

	/** Replaced so recently that seeing it again is a race, not a stolen copy (RN09). */
	boolean wasRotatedWithin(Duration gracePeriod, Instant now) {
		return revokedReason == RevocationReason.ROTATED && revokedAt.plus(gracePeriod).isAfter(now);
	}

}
