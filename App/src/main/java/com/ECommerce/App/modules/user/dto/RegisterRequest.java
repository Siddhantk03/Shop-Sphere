package com.ECommerce.App.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank
				@Size(max = 30)
				@Pattern(regexp = "^\\+?[0-9][0-9 ().-]{6,29}$", message = "Enter a valid phone number")
				String phoneNumber,
		@Size(max = 20) String captchaAnswer,
		@NotBlank @Size(min = 8, max = 72) String password,
		@Pattern(regexp = "^[0-9]{6}$", message = "OTP must be a 6-digit code") String otp) {

	public RegisterRequest(String email, String phoneNumber, String captchaAnswer, String password) {
		this(email, phoneNumber, captchaAnswer, password, null);
	}
}
