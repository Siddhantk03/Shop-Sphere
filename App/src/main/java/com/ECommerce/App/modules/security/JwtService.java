package com.ECommerce.App.modules.security;

import com.ECommerce.App.modules.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

	private final SecretKey signingKey;
	private final long accessExpirationMs;

	public JwtService(
			@Value("${app.security.jwt.secret}") String secret,
			@Value("${app.security.jwt.access-expiration-ms:900000}") long accessExpirationMs) {
		byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
		if (keyBytes.length < 32) {
			throw new IllegalStateException("JWT secret must be at least 32 bytes long");
		}
		this.signingKey = Keys.hmacShaKeyFor(keyBytes);
		this.accessExpirationMs = accessExpirationMs;
	}

	public String generateAccessToken(User user) {
		Instant now = Instant.now();
		Instant expiry = now.plusMillis(accessExpirationMs);
		return Jwts.builder()
				.subject(user.getEmail())
				.claim("uid", user.getId())
				.claim("role", user.getRole().name())
				.issuedAt(Date.from(now))
				.expiration(Date.from(expiry))
				.signWith(signingKey)
				.compact();
	}

	public String extractEmail(String token) {
		return parseClaims(token).getSubject();
	}

	public boolean isTokenValid(String token, String expectedEmail) {
		try {
			Claims claims = parseClaims(token);
			return claims.getSubject().equalsIgnoreCase(expectedEmail)
					&& claims.getExpiration().after(new Date());
		} catch (Exception ex) {
			return false;
		}
	}

	public long getAccessExpirationSeconds() {
		return Math.max(1L, accessExpirationMs / 1000L);
	}

	private Claims parseClaims(String token) {
		return Jwts.parser()
				.verifyWith(signingKey)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
