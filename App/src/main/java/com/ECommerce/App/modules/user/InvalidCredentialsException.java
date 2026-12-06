package com.ECommerce.App.modules.user;

public class InvalidCredentialsException extends RuntimeException {

	public InvalidCredentialsException() {
		super("The email or password is incorrect.");
	}
}
