package com.ECommerce.App.modules.user;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class DefaultRegistrationOtpSender implements RegistrationOtpSender {

	private static final Logger LOGGER = LoggerFactory.getLogger(DefaultRegistrationOtpSender.class);

	private final JavaMailSender mailSender;
	private final String fromAddress;
	private final String deliveryMode;

	public DefaultRegistrationOtpSender(
			JavaMailSender mailSender,
			@Value("${app.mail.from:no-reply@shopsphere.local}") String fromAddress,
			@Value("${app.otp.delivery-mode:log}") String deliveryMode) {
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
		this.deliveryMode = deliveryMode == null ? "log" : deliveryMode.trim().toLowerCase();
	}

	@Override
	public void sendOtp(String email, String phoneNumber, String otpCode, Instant expiresAt) {
		long minutes = Math.max(1, Duration.between(Instant.now(), expiresAt).toMinutes());
		if ("log".equals(deliveryMode)) {
			LOGGER.info("Registration OTP for {} (phone {}): {} (valid for {} minutes)",
					email, phoneNumber, otpCode, minutes);
			return;
		}

		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(email);
		message.setSubject("Your ShopSphere verification code");
		message.setText("Your ShopSphere registration verification code is: " + otpCode
				+ "\n\nThis code expires in " + minutes + " minutes."
				+ "\nIf you did not request this code, you can ignore this message.");
		try {
			mailSender.send(message);
		} catch (MailException exception) {
			LOGGER.error("Registration OTP email delivery failed for {}", email, exception);
			throw new OtpDeliveryException(
					"Unable to deliver verification OTP because email delivery is not configured correctly.");
		}
	}
}
