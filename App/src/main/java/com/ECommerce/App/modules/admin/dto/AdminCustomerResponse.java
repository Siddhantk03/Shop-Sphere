package com.ECommerce.App.modules.admin.dto;

import com.ECommerce.App.modules.user.User;
import java.util.List;

public record AdminCustomerResponse(
		Long id,
		String maskedEmail,
		String maskedPhone,
		long orderCount) {

	public static AdminCustomerResponse from(User user, long orderCount) {
		return new AdminCustomerResponse(
				user.getId(),
				maskEmail(user.getEmail()),
				maskPhone(user.getPhoneNumber()),
				orderCount);
	}

	private static String maskEmail(String email) {
		int separator = email.indexOf('@');
		if (separator <= 1) return "***" + email.substring(Math.max(separator, 0));
		return email.charAt(0) + "***" + email.substring(separator);
	}

	private static String maskPhone(String phone) {
		if (phone == null || phone.isBlank()) return "Not provided";
		String digits = phone.replaceAll("\\D", "");
		return digits.length() <= 4 ? "****" : "****" + digits.substring(digits.length() - 4);
	}
}
