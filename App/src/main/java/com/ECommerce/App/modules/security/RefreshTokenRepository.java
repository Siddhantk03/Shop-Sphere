package com.ECommerce.App.modules.security;

import com.ECommerce.App.modules.user.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	Optional<RefreshToken> findByToken(String token);

	@Modifying
	@Query("update RefreshToken rt set rt.revoked = true where rt.user = :user and rt.revoked = false")
	void revokeAllActiveByUser(@Param("user") User user);
}
