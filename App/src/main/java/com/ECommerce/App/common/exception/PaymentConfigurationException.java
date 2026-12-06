package com.ECommerce.App.common.exception;

public class PaymentConfigurationException extends RuntimeException {

	public PaymentConfigurationException() {
		super("Online checkout is unavailable because Razorpay is not configured. "
				+ "Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET on the backend, then restart the application.");
	}
}
