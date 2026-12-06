package com.ECommerce.App.modules.user.dto;

public record RegistrationOtpResponse(
		String message,
		long expiresInSeconds,
		long resendCooldownSeconds) {
}
