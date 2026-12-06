package com.ECommerce.App.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerifyRegistrationOtpRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "OTP must be a 6-digit code") String otp,
		@NotBlank
				@Size(max = 30)
				@Pattern(regexp = "^\\+?[0-9][0-9 ().-]{6,29}$", message = "Enter a valid phone number")
				String phoneNumber,
		@NotBlank @Size(min = 8, max = 72) String password) {
}
