package com.ECommerce.App.modules.user.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SendOtpRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@JsonAlias("phoneNumber")
	@Size(max = 30)
	@Pattern(regexp = "^\\+?[0-9][0-9 ().-]{6,29}$", message = "Enter a valid phone number")
	String phone,
		@NotBlank(message = "CAPTCHA answer is required") @Size(max = 20) String captchaAnswer) {
}
