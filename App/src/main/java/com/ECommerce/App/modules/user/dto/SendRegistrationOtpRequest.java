package com.ECommerce.App.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendRegistrationOtpRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@Size(max = 30) String phoneNumber) {
}
