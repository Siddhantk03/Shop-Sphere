package com.ECommerce.App.modules.user.dto;

public record AuthTokenResponse(
		String accessToken,
		String refreshToken,
		String tokenType,
		long expiresInSeconds,
		UserResponse user) {
}
