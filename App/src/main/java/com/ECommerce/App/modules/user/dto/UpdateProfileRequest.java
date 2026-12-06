package com.ECommerce.App.modules.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
		@Size(max = 100, message = "Full name must not exceed 100 characters")
		String fullName,
		@Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,20}$", message = "Phone number format is invalid")
		String phoneNumber,
		@Size(max = 500, message = "Bio must not exceed 500 characters")
		String bio) {
}
