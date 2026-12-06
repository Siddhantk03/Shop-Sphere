package com.ECommerce.App.modules.user.dto;

public record UserResponse(
		Long id,
		String email,
		String phoneNumber,
		String role,
		String fullName,
		String accessToken,
		String refreshToken) {

	public UserResponse(Long id, String email, String phoneNumber, String role) {
		this(id, email, phoneNumber, role, null, null, null);
	}
}
