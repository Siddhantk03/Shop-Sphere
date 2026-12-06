package com.ECommerce.App.modules.user;

import com.ECommerce.App.modules.user.dto.CaptchaResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

@Service
public class CaptchaService {

	private static final String SESSION_ATTRIBUTE = CaptchaService.class.getName() + ".challenge";
	private static final SecureRandom RANDOM = new SecureRandom();

	public CaptchaResponse issue(HttpServletRequest request) {
		int first = RANDOM.nextInt(8) + 2;
		int second = RANDOM.nextInt(8) + 2;
		boolean add = RANDOM.nextBoolean();
		int answer = add ? first + second : Math.max(first, second) - Math.min(first, second);
		String question = add
				? "What is " + first + " + " + second + "?"
				: "What is " + Math.max(first, second) + " - " + Math.min(first, second) + "?";
		request.getSession(true).setAttribute(
				SESSION_ATTRIBUTE,
				new Challenge(Integer.toString(answer), Instant.now().plus(5, ChronoUnit.MINUTES)));
		return new CaptchaResponse(question);
	}

	public void validateAndConsume(HttpServletRequest request, String answer) {
		HttpSession session = request.getSession(false);
		Challenge challenge = session == null
				? null
				: (Challenge) session.getAttribute(SESSION_ATTRIBUTE);
		if (session != null) {
			session.removeAttribute(SESSION_ATTRIBUTE);
		}

		if (challenge == null
				|| challenge.expiresAt().isBefore(Instant.now())
				|| answer == null
				|| !MessageDigest.isEqual(
						challenge.answer().getBytes(StandardCharsets.UTF_8),
						answer.trim().getBytes(StandardCharsets.UTF_8))) {
			throw new InvalidCaptchaException();
		}
	}

	private record Challenge(String answer, Instant expiresAt) {
	}
}
