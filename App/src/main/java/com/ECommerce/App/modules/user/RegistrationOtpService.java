package com.ECommerce.App.modules.user;

import com.ECommerce.App.modules.user.dto.RegistrationOtpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationOtpService {

	private static final SecureRandom RANDOM = new SecureRandom();

	private final RegistrationOtpRepository otpRepository;
	private final UserRepository userRepository;
	private final RegistrationOtpSender otpSender;
	private final long expirationMinutes;
	private final long resendCooldownSeconds;
	private final int maxAttempts;
	private final long lockMinutes;

	public RegistrationOtpService(
			RegistrationOtpRepository otpRepository,
			UserRepository userRepository,
			RegistrationOtpSender otpSender,
			@Value("${app.otp.expiration-minutes:10}") long expirationMinutes,
			@Value("${app.otp.resend-cooldown-seconds:60}") long resendCooldownSeconds,
			@Value("${app.otp.max-attempts:5}") int maxAttempts,
			@Value("${app.otp.lock-minutes:15}") long lockMinutes) {
		this.otpRepository = otpRepository;
		this.userRepository = userRepository;
		this.otpSender = otpSender;
		this.expirationMinutes = expirationMinutes;
		this.resendCooldownSeconds = resendCooldownSeconds;
		this.maxAttempts = maxAttempts;
		this.lockMinutes = lockMinutes;
	}

	@Transactional
	public RegistrationOtpResponse sendOtp(String email, String phoneNumber) {
		String normalizedEmail = UserAccountService.normalizeEmail(email);
		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new EmailAlreadyRegisteredException();
		}

		Instant now = Instant.now();
		RegistrationOtp existing = otpRepository.findForUpdateByEmailIgnoreCase(normalizedEmail).orElse(null);
		if (existing != null) {
			if (existing.getLockedUntil() != null && existing.getLockedUntil().isAfter(now)) {
				long remainingSeconds = Math.max(1, Duration.between(now, existing.getLockedUntil()).getSeconds());
				throw new OtpRateLimitException(
						"Too many failed OTP attempts. Please try again in " + remainingSeconds + " seconds.");
			}
			Instant nextAllowedSend = existing.getLastSentAt().plusSeconds(resendCooldownSeconds);
			if (nextAllowedSend.isAfter(now)) {
				long waitSeconds = Math.max(1, Duration.between(now, nextAllowedSend).getSeconds());
				throw new OtpRateLimitException(
						"Please wait " + waitSeconds + " seconds before requesting a new OTP.");
			}
		}

		String otpCode = String.format("%06d", RANDOM.nextInt(1_000_000));
		Instant expiresAt = now.plus(Duration.ofMinutes(expirationMinutes));
		String otpHash = hash(otpCode);
		if (existing == null) {
			existing = new RegistrationOtp(normalizedEmail, otpHash, expiresAt, now);
		} else {
			existing.reissue(otpHash, expiresAt, now);
		}
		otpRepository.saveAndFlush(existing);
		otpSender.sendOtp(normalizedEmail, phoneNumber == null ? "" : phoneNumber.trim(), otpCode, expiresAt);

		return new RegistrationOtpResponse(
				"Verification OTP sent. Please check your inbox.",
				expirationMinutes * 60,
				resendCooldownSeconds);
	}

	@Transactional(noRollbackFor = { InvalidRegistrationOtpException.class, OtpRateLimitException.class })
	public void verifyAndConsume(String email, String rawOtp) {
		String normalizedEmail = UserAccountService.normalizeEmail(email);
		RegistrationOtp otpRecord = otpRepository.findForUpdateByEmailIgnoreCase(normalizedEmail)
				.orElseThrow(InvalidRegistrationOtpException::new);

		Instant now = Instant.now();
		if (otpRecord.getLockedUntil() != null && otpRecord.getLockedUntil().isAfter(now)) {
			long remainingSeconds = Math.max(1, Duration.between(now, otpRecord.getLockedUntil()).getSeconds());
			throw new OtpRateLimitException(
					"Too many failed OTP attempts. Please try again in " + remainingSeconds + " seconds.");
		}
		if (otpRecord.isUsed() || otpRecord.getExpiresAt().isBefore(now)) {
			throw new InvalidRegistrationOtpException("The verification OTP has expired. Please request a new code.");
		}

		String candidateHash = hash(rawOtp == null ? "" : rawOtp.trim());
		boolean matches = MessageDigest.isEqual(
				otpRecord.getOtpHash().getBytes(StandardCharsets.UTF_8),
				candidateHash.getBytes(StandardCharsets.UTF_8));
		if (!matches) {
			otpRecord.recordFailedAttempt(maxAttempts, now.plus(Duration.ofMinutes(lockMinutes)));
			otpRepository.saveAndFlush(otpRecord);
			if (otpRecord.getLockedUntil() != null) {
				throw new OtpRateLimitException(
						"Too many failed OTP attempts. Please request a new OTP after " + lockMinutes + " minutes.");
			}
			throw new InvalidRegistrationOtpException();
		}

		otpRecord.markUsed();
		otpRepository.saveAndFlush(otpRecord);
	}

	private String hash(String value) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(value.getBytes(StandardCharsets.UTF_8));
			return Base64.getEncoder().encodeToString(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}
}
