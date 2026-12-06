package com.ECommerce.App.modules.user;

public class EmailAlreadyRegisteredException extends RuntimeException {

	public EmailAlreadyRegisteredException() {
		super("An account with this email address already exists.");
	}
}
