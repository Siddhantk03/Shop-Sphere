package com.ECommerce.App.modules.user;

import com.ECommerce.App.modules.security.JwtService;
import com.ECommerce.App.modules.security.RefreshToken;
import com.ECommerce.App.modules.security.RefreshTokenService;
import com.ECommerce.App.modules.user.dto.AuthTokenResponse;
import com.ECommerce.App.modules.user.dto.CsrfResponse;
import com.ECommerce.App.modules.user.dto.CaptchaResponse;
import com.ECommerce.App.modules.user.dto.LoginRequest;
import com.ECommerce.App.modules.user.dto.PasswordResetCompletionRequest;
import com.ECommerce.App.modules.user.dto.PasswordResetRequest;
import com.ECommerce.App.modules.user.dto.PasswordResetRequestResponse;
import com.ECommerce.App.modules.user.dto.RefreshTokenRequest;
import com.ECommerce.App.modules.user.dto.RegisterRequest;
import com.ECommerce.App.modules.user.dto.RegistrationOtpResponse;
import com.ECommerce.App.modules.user.dto.SendOtpRequest;
import com.ECommerce.App.modules.user.dto.SendRegistrationOtpRequest;
import com.ECommerce.App.modules.user.dto.UserResponse;
import com.ECommerce.App.modules.user.dto.VerifyRegistrationOtpRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final UserAccountService userAccountService;
	private final CaptchaService captchaService;
	private final RegistrationOtpService registrationOtpService;
	private final PasswordResetService passwordResetService;
	private final SecurityContextRepository securityContextRepository;
	private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
	private final CsrfTokenRepository csrfTokenRepository;
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;
	private final boolean otpRequiredForRegistration;

	public AuthController(
			AuthenticationManager authenticationManager,
			UserAccountService userAccountService,
			CaptchaService captchaService,
			RegistrationOtpService registrationOtpService,
			PasswordResetService passwordResetService,
			SecurityContextRepository securityContextRepository,
			SessionAuthenticationStrategy sessionAuthenticationStrategy,
			CsrfTokenRepository csrfTokenRepository,
			JwtService jwtService,
			RefreshTokenService refreshTokenService,
			@Value("${app.otp.required-for-registration:true}") boolean otpRequiredForRegistration) {
		this.authenticationManager = authenticationManager;
		this.userAccountService = userAccountService;
		this.captchaService = captchaService;
		this.registrationOtpService = registrationOtpService;
		this.passwordResetService = passwordResetService;
		this.securityContextRepository = securityContextRepository;
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
		this.csrfTokenRepository = csrfTokenRepository;
		this.jwtService = jwtService;
		this.refreshTokenService = refreshTokenService;
		this.otpRequiredForRegistration = otpRequiredForRegistration;
	}

	@GetMapping("/csrf")
	public CsrfResponse csrf(
			CsrfToken csrfToken,
			HttpServletRequest request,
			HttpServletResponse response) {
		csrfTokenRepository.saveToken(csrfToken, request, response);
		return new CsrfResponse(csrfToken.getToken(), csrfToken.getHeaderName());
	}

	@GetMapping("/captcha")
	public CaptchaResponse captcha(HttpServletRequest request) {
		return captchaService.issue(request);
	}

	@GetMapping("/me")
	public UserResponse currentUser(Authentication authentication) {
		return userAccountService.findResponseByEmail(authentication.getName());
	}

	@PostMapping("/send-otp")
	public RegistrationOtpResponse sendOtp(
			@Valid @RequestBody SendOtpRequest request,
			HttpServletRequest servletRequest) {
		captchaService.validateAndConsume(servletRequest, request.captchaAnswer());
		return registrationOtpService.sendOtp(request.email(), request.phone());
	}

	@PostMapping("/register/otp")
	public RegistrationOtpResponse sendRegistrationOtp(
			@Valid @RequestBody SendRegistrationOtpRequest request) {
		return registrationOtpService.sendOtp(request.email(), request.phoneNumber());
	}

	@PostMapping("/register/verify")
	public ResponseEntity<UserResponse> verifyRegistrationOtp(
			@Valid @RequestBody VerifyRegistrationOtpRequest request,
			HttpServletRequest servletRequest,
			HttpServletResponse servletResponse) {
		registrationOtpService.verifyAndConsume(request.email(), request.otp());
		User user = userAccountService.register(
				request.email(),
				request.phoneNumber(),
				request.password());
		Authentication authentication = authenticate(user.getEmail(), request.password());
		establishSession(authentication, servletRequest, servletResponse);
		return ResponseEntity.status(HttpStatus.CREATED).body(buildTokenUserResponse(user));
	}

	@PostMapping("/register")
	public ResponseEntity<UserResponse> register(
			@Valid @RequestBody RegisterRequest request,
			HttpServletRequest servletRequest,
			HttpServletResponse servletResponse) {
		boolean hasOtp = request.otp() != null && !request.otp().isBlank();
		if (otpRequiredForRegistration || hasOtp) {
			registrationOtpService.verifyAndConsume(request.email(), request.otp());
		} else {
			captchaService.validateAndConsume(servletRequest, request.captchaAnswer());
		}
		User user = userAccountService.register(
				request.email(),
				request.phoneNumber(),
				request.password());
		Authentication authentication = authenticate(user.getEmail(), request.password());
		establishSession(authentication, servletRequest, servletResponse);
		return ResponseEntity.status(HttpStatus.CREATED).body(buildTokenUserResponse(user));
	}

	@PostMapping("/password-reset-requests")
	public PasswordResetRequestResponse requestPasswordReset(
			@Valid @RequestBody PasswordResetRequest request) {
		return passwordResetService.requestReset(request.email());
	}

	@PostMapping("/password-resets")
	public ResponseEntity<Void> resetPassword(
			@Valid @RequestBody PasswordResetCompletionRequest request) {
		passwordResetService.resetPassword(request.token(), request.password());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/login")
	public UserResponse login(
			@Valid @RequestBody LoginRequest request,
			HttpServletRequest servletRequest,
			HttpServletResponse servletResponse) {
		Authentication authentication = authenticate(request.email(), request.password());
		establishSession(authentication, servletRequest, servletResponse);
		User user = userAccountService.findByEmail(authentication.getName());
		return buildTokenUserResponse(user);
	}

	@PostMapping("/refresh")
	public AuthTokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
		RefreshToken rotated = refreshTokenService.rotate(request.refreshToken());
		User user = rotated.getUser();
		String accessToken = jwtService.generateAccessToken(user);
		return new AuthTokenResponse(
				accessToken,
				rotated.getToken(),
				"Bearer",
				jwtService.getAccessExpirationSeconds(),
				userAccountService.toResponse(user, accessToken, rotated.getToken()));
	}

	private UserResponse buildTokenUserResponse(User user) {
		String accessToken = jwtService.generateAccessToken(user);
		RefreshToken refreshToken = refreshTokenService.createForUser(user);
		return userAccountService.toResponse(user, accessToken, refreshToken.getToken());
	}

	private Authentication authenticate(String email, String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new InvalidCredentialsException();
		}
		try {
			return authenticationManager.authenticate(
					new UsernamePasswordAuthenticationToken(
							UserAccountService.normalizeEmail(email),
							password));
		} catch (AuthenticationException exception) {
			throw new InvalidCredentialsException();
		}
	}

	private void establishSession(
			Authentication authentication,
			HttpServletRequest request,
			HttpServletResponse response) {
		request.getSession(true);
		sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, request, response);
	}
}
