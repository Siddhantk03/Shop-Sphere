package com.ECommerce.App.common.exception;

public class InvalidPaymentSignatureException extends RuntimeException {

	public InvalidPaymentSignatureException() {
		super("Payment verification failed. The payment signature is invalid.");
	}
}
