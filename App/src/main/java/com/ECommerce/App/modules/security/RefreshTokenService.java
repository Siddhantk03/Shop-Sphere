package com.ECommerce.App.modules.security;

import com.ECommerce.App.modules.user.InvalidCredentialsException;
import com.ECommerce.App.modules.user.User;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RefreshTokenService {

	private final RefreshTokenRepository refreshTokenRepository;
	private final long refreshExpirationMs;

	public RefreshTokenService(
			RefreshTokenRepository refreshTokenRepository,
			@Value("${app.security.jwt.refresh-expiration-ms:604800000}") long refreshExpirationMs) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.refreshExpirationMs = refreshExpirationMs;
	}

	public RefreshToken createForUser(User user) {
		String tokenValue = UUID.randomUUID() + "." + UUID.randomUUID();
		RefreshToken token = new RefreshToken(
				tokenValue,
				user,
				Instant.now().plusMillis(refreshExpirationMs));
		return refreshTokenRepository.save(token);
	}

	public RefreshToken rotate(String rawToken) {
		RefreshToken existing = refreshTokenRepository.findByToken(rawToken)
				.orElseThrow(InvalidCredentialsException::new);
		if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
			throw new InvalidCredentialsException();
		}
		existing.revoke();
		refreshTokenRepository.save(existing);
		return createForUser(existing.getUser());
	}

	public void revokeAllForUser(User user) {
		refreshTokenRepository.revokeAllActiveByUser(user);
	}
}
