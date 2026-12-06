package com.ECommerce.App.modules.user;

public class InvalidRegistrationOtpException extends RuntimeException {

	public InvalidRegistrationOtpException() {
		super("The verification OTP is invalid or has expired. Please request a new code.");
	}

	public InvalidRegistrationOtpException(String message) {
		super(message);
	}
}
