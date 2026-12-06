package com.ECommerce.App.common.exception;

import com.ECommerce.App.modules.user.EmailAlreadyRegisteredException;
import com.ECommerce.App.modules.user.InvalidCredentialsException;
import com.ECommerce.App.modules.user.InvalidCaptchaException;
import com.ECommerce.App.modules.user.InvalidPasswordResetTokenException;
import com.ECommerce.App.modules.user.InvalidRegistrationOtpException;
import com.ECommerce.App.modules.user.OtpRateLimitException;
import com.ECommerce.App.modules.user.OtpDeliveryException;
import com.ECommerce.App.modules.user.PasswordTooLongException;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ProblemDetail handleNotFound(ResourceNotFoundException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
	}

	@ExceptionHandler(ResourceConflictException.class)
	public ProblemDetail handleConflict(ResourceConflictException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
	}

	@ExceptionHandler(InvalidPaymentSignatureException.class)
	public ProblemDetail handleInvalidPaymentSignature(InvalidPaymentSignatureException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
	}

	@ExceptionHandler(PaymentConfigurationException.class)
	public ProblemDetail handlePaymentConfiguration(PaymentConfigurationException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.SERVICE_UNAVAILABLE,
				exception.getMessage());
		problem.setProperty("code", "PAYMENT_NOT_CONFIGURED");
		return problem;
	}

	@ExceptionHandler(PaymentProviderException.class)
	public ProblemDetail handlePaymentProvider(PaymentProviderException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, exception.getMessage());
	}

	@ExceptionHandler(EmailAlreadyRegisteredException.class)
	public ProblemDetail handleDuplicateEmail(EmailAlreadyRegisteredException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
		problem.setProperty("code", "EMAIL_ALREADY_REGISTERED");
		return problem;
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	public ProblemDetail handleInvalidCredentials(InvalidCredentialsException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.UNAUTHORIZED,
				exception.getMessage());
		problem.setProperty("code", "INVALID_CREDENTIALS");
		return problem;
	}

	@ExceptionHandler(InvalidCaptchaException.class)
	public ProblemDetail handleInvalidCaptcha(InvalidCaptchaException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
		problem.setProperty("code", "INVALID_CAPTCHA");
		return problem;
	}

	@ExceptionHandler(InvalidRegistrationOtpException.class)
	public ProblemDetail handleInvalidRegistrationOtp(InvalidRegistrationOtpException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
		problem.setProperty("code", "INVALID_OTP");
		return problem;
	}

	@ExceptionHandler(OtpRateLimitException.class)
	public ProblemDetail handleOtpRateLimit(OtpRateLimitException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.TOO_MANY_REQUESTS,
				exception.getMessage());
		problem.setProperty("code", "OTP_RATE_LIMITED");
		return problem;
	}

	@ExceptionHandler(OtpDeliveryException.class)
	public ProblemDetail handleOtpDelivery(OtpDeliveryException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.SERVICE_UNAVAILABLE,
				exception.getMessage());
		problem.setProperty("code", "OTP_DELIVERY_UNAVAILABLE");
		return problem;
	}

	@ExceptionHandler(InvalidPasswordResetTokenException.class)
	public ProblemDetail handleInvalidPasswordResetToken(InvalidPasswordResetTokenException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
		problem.setProperty("code", "INVALID_RESET_TOKEN");
		return problem;
	}

	@ExceptionHandler(PasswordTooLongException.class)
	public ProblemDetail handlePasswordTooLong(PasswordTooLongException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
		problem.setProperty("code", "PASSWORD_TOO_LONG");
		return problem;
	}

	@ExceptionHandler(AiConfigurationException.class)
	public ProblemDetail handleAiConfiguration(AiConfigurationException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.SERVICE_UNAVAILABLE,
				exception.getMessage());
		problem.setProperty("code", "AI_NOT_CONFIGURED");
		return problem;
	}

	@ExceptionHandler(AiProviderException.class)
	public ProblemDetail handleAiProvider(AiProviderException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.BAD_GATEWAY,
				exception.getMessage());
		problem.setProperty("code", "AI_PROVIDER_ERROR");
		return problem;
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ProblemDetail handleIllegalArgument(IllegalArgumentException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
		problem.setProperty("code", "INVALID_ARGUMENT");
		return problem;
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.BAD_REQUEST,
				"One or more request fields are invalid");
		Map<String, String> errors = exception.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(
						error -> error.getField(),
						error -> error.getDefaultMessage(),
						(first, ignored) -> first));
		problem.setProperty("errors", errors);
		return problem;
	}
}
