package com.ECommerce.App.modules.user.dto;

public record UserProfileResponse(
		Long id,
		String email,
		String fullName,
		String phoneNumber,
		String bio,
		String role) {
}
