package com.ECommerce.App.modules.user;

public class OtpRateLimitException extends RuntimeException {

	public OtpRateLimitException(String message) {
		super(message);
	}
}
