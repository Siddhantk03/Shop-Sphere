package com.ECommerce.App.modules.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class RegistrationOtpTests {

	private MockMvc mockMvc;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private RegistrationOtpRepository otpRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@MockitoBean
	private JavaMailSender mailSender;

	@BeforeEach
	void setUp() {
		mockMvc = webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
		otpRepository.deleteAll();
		userRepository.findFirstByEmailIgnoreCase("otp-user@example.test")
				.ifPresent(userRepository::delete);
	}

	@Test
	void sendsOtpVerifiesSingleUseCodeAndCreatesAuthenticatedUser() throws Exception {
		CsrfState csrf = fetchCsrf(null);
		mockMvc.perform(post("/api/auth/register/otp")
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"otp-user@example.test","phoneNumber":"+91 9876543210"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.expiresInSeconds").value(300));

		ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(mailCaptor.capture());
		Matcher matcher = Pattern.compile("(\\d{6})").matcher(mailCaptor.getValue().getText());
		assertTrue(matcher.find());
		String otpCode = matcher.group(1);

		// Resend cooldown enforced immediately after sending
		mockMvc.perform(post("/api/auth/register/otp")
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"otp-user@example.test","phoneNumber":"+91 9876543210"}
								"""))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.code").value("OTP_RATE_LIMITED"));

		// Invalid OTP rejected
		mockMvc.perform(post("/api/auth/register/verify")
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email":"otp-user@example.test",
								  "otp":"000000",
								  "phoneNumber":"+91 9876543210",
								  "password":"correct-horse-42"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_OTP"));

		// Valid OTP completes registration and starts authenticated session
		MvcResult verifyResult = mockMvc.perform(post("/api/auth/register/verify")
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email":"otp-user@example.test",
								  "otp":"%s",
								  "phoneNumber":"+91 9876543210",
								  "password":"correct-horse-42"
								}
								""".formatted(otpCode)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("otp-user@example.test"))
				.andReturn();

		User created = userRepository.findFirstByEmailIgnoreCase("otp-user@example.test").orElseThrow();
		assertTrue(passwordEncoder.matches("correct-horse-42", created.getPasswordHash()));

		MockHttpSession session = (MockHttpSession) verifyResult.getRequest().getSession(false);
		mockMvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("otp-user@example.test"));

		// Single-use OTP cannot be reused
		mockMvc.perform(post("/api/auth/register/verify")
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email":"otp-user@example.test",
								  "otp":"%s",
								  "phoneNumber":"+91 9876543210",
								  "password":"correct-horse-42"
								}
								""".formatted(otpCode)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_OTP"));
	}

	@Test
	void rejectsExpiredOtpAndLocksAfterMaxInvalidAttempts() throws Exception {
		byte[] digest = MessageDigest.getInstance("SHA-256")
				.digest("123456".getBytes(StandardCharsets.UTF_8));
		String hash = Base64.getEncoder().encodeToString(digest);

		otpRepository.save(new RegistrationOtp(
				"expired-otp@example.test",
				hash,
				Instant.now().minusSeconds(60),
				Instant.now().minusSeconds(120)));

		CsrfState csrf = fetchCsrf(null);
		mockMvc.perform(post("/api/auth/register/verify")
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email":"expired-otp@example.test",
								  "otp":"123456",
								  "phoneNumber":"+91 9876543210",
								  "password":"correct-horse-42"
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_OTP"));

		otpRepository.save(new RegistrationOtp(
				"locked-otp@example.test",
				hash,
				Instant.now().plusSeconds(600),
				Instant.now()));

		for (int attempt = 1; attempt <= 4; attempt++) {
			mockMvc.perform(post("/api/auth/register/verify")
							.cookie(csrf.cookie())
							.header("X-CSRF-TOKEN", csrf.token())
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{
									  "email":"locked-otp@example.test",
									  "otp":"999999",
									  "phoneNumber":"+91 9876543210",
									  "password":"correct-horse-42"
									}
									"""))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("INVALID_OTP"));
		}

		mockMvc.perform(post("/api/auth/register/verify")
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email":"locked-otp@example.test",
								  "otp":"999999",
								  "phoneNumber":"+91 9876543210",
								  "password":"correct-horse-42"
								}
								"""))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.code").value("OTP_RATE_LIMITED"));

		assertEquals(5, otpRepository.findFirstByEmailIgnoreCase("locked-otp@example.test")
				.orElseThrow().getAttempts());
	}

	@Test
	void sendOtpValidatesCaptchaAndAllowsCompletingRegistrationViaRegisterEndpoint() throws Exception {
		userRepository.findFirstByEmailIgnoreCase("send-otp@example.test")
				.ifPresent(userRepository::delete);

		CsrfState csrf = fetchCsrf(null);
		MvcResult captchaResult = mockMvc.perform(get("/api/auth/captcha"))
				.andExpect(status().isOk())
				.andReturn();
		MockHttpSession session = (MockHttpSession) captchaResult.getRequest().getSession(false);
		String question = objectMapper.readTree(captchaResult.getResponse().getContentAsString())
				.get("question").asText();
		Matcher questionMatcher = Pattern.compile("What is (\\d+) ([+-]) (\\d+)\\?")
				.matcher(question);
		assertTrue(questionMatcher.matches());
		int first = Integer.parseInt(questionMatcher.group(1));
		int second = Integer.parseInt(questionMatcher.group(3));
		String answer = Integer.toString(questionMatcher.group(2).equals("+")
				? first + second
				: first - second);

		mockMvc.perform(post("/api/auth/send-otp")
						.session(session)
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email":"send-otp@example.test",
								  "phone":"+91 9876543210",
								  "captchaAnswer":"%s"
								}
								""".formatted(answer)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.expiresInSeconds").value(300));

		ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(mailCaptor.capture());
		Matcher matcher = Pattern.compile("(\\d{6})").matcher(mailCaptor.getValue().getText());
		assertTrue(matcher.find());
		String otpCode = matcher.group(1);

		mockMvc.perform(post("/api/auth/register")
						.session(session)
						.cookie(csrf.cookie())
						.header("X-CSRF-TOKEN", csrf.token())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email":"send-otp@example.test",
								  "phoneNumber":"+91 9876543210",
								  "password":"correct-horse-42",
								  "captchaAnswer":"%s",
								  "otp":"%s"
								}
								""".formatted(answer, otpCode)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("send-otp@example.test"));
	}

	private CsrfState fetchCsrf(MockHttpSession session) throws Exception {
		var request = get("/api/auth/csrf");
		if (session != null) request.session(session);
		MvcResult result = mockMvc.perform(request).andExpect(status().isOk()).andReturn();
		JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
		Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
		return new CsrfState(body.get("token").asText(), cookie);
	}

	private record CsrfState(String token, Cookie cookie) {
	}
}
