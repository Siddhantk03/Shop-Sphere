package com.ECommerce.App.modules.user;

import com.ECommerce.App.modules.user.dto.PasswordResetRequestResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetService {

	private static final Logger LOGGER = LoggerFactory.getLogger(PasswordResetService.class);
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final String GENERIC_RESPONSE =
			"If the email is associated with an account, password reset instructions will be sent.";

	private final UserRepository userRepository;
	private final PasswordResetTokenRepository tokenRepository;
	private final UserAccountService userAccountService;
	private final JavaMailSender mailSender;
	private final String fromAddress;
	private final String frontendUrl;

	public PasswordResetService(
			UserRepository userRepository,
			PasswordResetTokenRepository tokenRepository,
			UserAccountService userAccountService,
			JavaMailSender mailSender,
			@Value("${app.mail.from}") String fromAddress,
			@Value("${app.frontend-url}") String frontendUrl) {
		this.userRepository = userRepository;
		this.tokenRepository = tokenRepository;
		this.userAccountService = userAccountService;
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
		this.frontendUrl = frontendUrl.replaceAll("/+$", "");
	}

	@Transactional
	public PasswordResetRequestResponse requestReset(String email) {
		userRepository.findFirstByEmailIgnoreCase(UserAccountService.normalizeEmail(email))
				.ifPresent(user -> sendResetMessage(user));
		return new PasswordResetRequestResponse(GENERIC_RESPONSE);
	}

	@Transactional
	public void resetPassword(String rawToken, String newPassword) {
		String tokenHash = hash(rawToken);
		PasswordResetToken token = tokenRepository
				.findValidTokenForUpdate(tokenHash, Instant.now())
				.orElseThrow(InvalidPasswordResetTokenException::new);
		User user = token.getUser();
		userAccountService.changePassword(user, newPassword);
		tokenRepository.delete(token);
	}

	private void sendResetMessage(User user) {
		byte[] randomToken = new byte[32];
		RANDOM.nextBytes(randomToken);
		String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomToken);
		tokenRepository.deleteByUser_Id(user.getId());
		tokenRepository.saveAndFlush(new PasswordResetToken(
				user,
				hash(rawToken),
				Instant.now().plus(30, ChronoUnit.MINUTES)));

		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(user.getEmail());
		message.setSubject("Reset your ShopSphere password");
		message.setText("Use this link within 30 minutes to set a new password:\n\n"
				+ frontendUrl + "/reset-password?token=" + rawToken
				+ "\n\nIf you did not request this, you can ignore this email.");
		try {
			mailSender.send(message);
		} catch (MailException exception) {
			tokenRepository.deleteByUser_Id(user.getId());
			LOGGER.error("Password-reset email delivery failed; check the configured SMTP service.", exception);
		}
	}

	private String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8));
			return Base64.getEncoder().encodeToString(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}
}
