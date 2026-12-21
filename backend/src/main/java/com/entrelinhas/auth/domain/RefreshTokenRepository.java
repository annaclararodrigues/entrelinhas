package com.entrelinhas.auth.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

	// The reader comes along: rotation needs it to issue the new access token
	@EntityGraph(attributePaths = "reader")
	Optional<RefreshToken> findByTokenHash(String tokenHash);

	/** Returns 0 when the token was already revoked, e.g. by a concurrent request. */
	@Modifying
	@Query("""
			update RefreshToken t set t.revokedAt = :now, t.revokedReason = :reason
			where t.tokenHash = :tokenHash and t.revokedAt is null""")
	int revoke(@Param("tokenHash") String tokenHash, @Param("reason") RevocationReason reason,
			@Param("now") Instant now);

	/**
	 * Waits for any rotation in the family that is still running, so the next statement
	 * also sees the token that rotation creates.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from RefreshToken t where t.familyId = :familyId")
	List<RefreshToken> lockFamily(@Param("familyId") UUID familyId);

	// Tokens revoked earlier keep their original reason
	@Modifying
	@Query("""
			update RefreshToken t set t.revokedAt = :now, t.revokedReason = :reason
			where t.familyId = :familyId and t.revokedAt is null""")
	int revokeFamily(@Param("familyId") UUID familyId, @Param("reason") RevocationReason reason,
			@Param("now") Instant now);

	@Modifying
	@Query("delete from RefreshToken t where t.expiresAt <= :now")
	int deleteExpired(@Param("now") Instant now);

}
