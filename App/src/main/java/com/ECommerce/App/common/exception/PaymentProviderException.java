package com.ECommerce.App.common.exception;

public class PaymentProviderException extends RuntimeException {

	public PaymentProviderException() {
		super("The payment provider could not complete the request. Please try again.");
	}
}
