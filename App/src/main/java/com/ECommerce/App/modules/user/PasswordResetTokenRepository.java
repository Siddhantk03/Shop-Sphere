package com.ECommerce.App.modules.user;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

	void deleteByUser_Id(Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select token from PasswordResetToken token
			where token.tokenHash = :tokenHash and token.expiresAt > :now
			""")
	Optional<PasswordResetToken> findValidTokenForUpdate(
			@Param("tokenHash") String tokenHash,
			@Param("now") Instant now);
}
