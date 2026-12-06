package com.ECommerce.App.modules.user;

public class InvalidCaptchaException extends RuntimeException {

	public InvalidCaptchaException() {
		super("The CAPTCHA answer is incorrect or expired. Please try again.");
	}
}
