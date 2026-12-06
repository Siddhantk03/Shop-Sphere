package com.ECommerce.App.modules.user;

import java.time.Instant;

public interface RegistrationOtpSender {

	void sendOtp(String email, String phoneNumber, String otpCode, Instant expiresAt);
}
