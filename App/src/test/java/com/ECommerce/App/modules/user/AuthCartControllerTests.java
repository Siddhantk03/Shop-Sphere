package com.ECommerce.App.modules.user;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import com.ECommerce.App.modules.address.AddressRepository;
import com.ECommerce.App.modules.cart.CartRepository;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.product.ProductRepository;
import jakarta.servlet.http.Cookie;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.mockito.ArgumentCaptor;

import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class AuthCartControllerTests {

	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CartRepository cartRepository;

	@Autowired
	private CustomerOrderRepository orderRepository;

	@Autowired
	private AddressRepository addressRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@MockitoBean
	private JavaMailSender mailSender;

	@BeforeEach
	void setUp() {
		mockMvc = webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
		orderRepository.deleteAll();
		cartRepository.deleteAll();
		addressRepository.deleteAll();
		productRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	void registersWithHashedPasswordAndCreatesAnAuthenticatedSession() throws Exception {
		MvcResult result = register("new@example.test", "correct-horse-42");
		User user = userRepository.findFirstByEmailIgnoreCase("new@example.test").orElseThrow();

		assertEquals(UserRole.CUSTOMER, user.getRole());
		assertNotEquals("correct-horse-42", user.getPasswordHash());
		assertTrue(passwordEncoder.matches("correct-horse-42", user.getPasswordHash()));
		mockMvc.perform(get("/api/auth/me").session(sessionFrom(result)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("new@example.test"))
				.andExpect(jsonPath("$.phoneNumber").value("+1 555 123 4567"))
				.andExpect(jsonPath("$.role").value("CUSTOMER"));
	}

	@Test
	void rejectsDuplicateEmailsAndInvalidLoginCredentials() throws Exception {
		register("buyer@example.test", "correct-horse-42");

		mockMvc.perform(registrationRequest("BUYER@example.test", "+1 555 123 4567",
						"correct-horse-42", null))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));

		CsrfRequest csrf = fetchCsrf(null);
		mockMvc.perform(csrfRequest(post("/api/auth/login"), csrf)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"buyer@example.test","password":"incorrect-password"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
	}

	@Test
	void requiresAndConsumesAValidCaptchaBeforeRegistration() throws Exception {
		mockMvc.perform(registrationRequest(
						"captcha@example.test",
						"+1 555 123 4567",
						"correct-horse-42",
						"wrong"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_CAPTCHA"));
		assertTrue(userRepository.findFirstByEmailIgnoreCase("captcha@example.test").isEmpty());
	}

	@Test
	void sendsGenericResetResponsesAndChangesPasswordWithASingleUseToken() throws Exception {
		CsrfRequest csrf = fetchCsrf(null);
		MvcResult unknownEmailResult = mockMvc.perform(csrfRequest(
						post("/api/auth/password-reset-requests"),
						csrf)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"unknown@example.test"}
								"""))
				.andExpect(status().isOk())
				.andReturn();
		String genericMessage = objectMapper.readTree(
				unknownEmailResult.getResponse().getContentAsString()).get("message").asText();

		register("reset@example.test", "correct-horse-42");
		csrf = fetchCsrf(null);
		MvcResult knownEmailResult = mockMvc.perform(csrfRequest(
						post("/api/auth/password-reset-requests"),
						csrf)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"reset@example.test"}
								"""))
				.andExpect(status().isOk())
				.andReturn();
		assertEquals(genericMessage, objectMapper.readTree(
				knownEmailResult.getResponse().getContentAsString()).get("message").asText());

		ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(messageCaptor.capture());
		Matcher tokenMatcher = Pattern.compile("/reset-password\\?token=([^\\s]+)")
				.matcher(messageCaptor.getValue().getText());
		assertTrue(tokenMatcher.find());
		String token = tokenMatcher.group(1);

		csrf = fetchCsrf(null);
		mockMvc.perform(csrfRequest(post("/api/auth/password-resets"), csrf)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(java.util.Map.of(
								"token", token,
								"password", "new-correct-horse-99"))))
				.andExpect(status().isNoContent());
		csrf = fetchCsrf(null);
		mockMvc.perform(csrfRequest(post("/api/auth/password-resets"), csrf)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(java.util.Map.of(
								"token", token,
								"password", "another-correct-horse-88"))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));
		assertTrue(passwordEncoder.matches(
				"new-correct-horse-99",
				userRepository.findFirstByEmailIgnoreCase("reset@example.test")
						.orElseThrow()
						.getPasswordHash()));
	}

	@Test
	void rejectsPasswordsThatExceedBcryptsUtf8Limit() throws Exception {
		mockMvc.perform(registrationRequest(
						"long-password@example.test",
						"+1 555 123 4567",
						"🔐".repeat(19),
						null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("PASSWORD_TOO_LONG"));
	}

	@Test
	void rejectsCartRequestsWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/api/cart"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
	}

	@Test
	void requiresAuthenticationForPaymentConfigurationAndOrderCreation() throws Exception {
		mockMvc.perform(get("/api/payments/config"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
		CsrfRequest csrf = fetchCsrf(null);
		mockMvc.perform(csrfRequest(post("/api/payments/orders"), csrf))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
	}

	@Test
	void requiresAuthenticationForCustomerOrderHistoryAndDetails() throws Exception {
		mockMvc.perform(get("/api/orders"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
		mockMvc.perform(get("/api/orders/1"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
	}

	@Test
	void singularPaymentAliasesUseTheAuthenticatedCartPaymentFlow() throws Exception {
		MockHttpSession session = sessionFrom(register("payment-alias@example.test", "correct-horse-42"));
		CsrfRequest csrf = fetchCsrf(session);
		mockMvc.perform(get("/api/cart").session(session))
				.andExpect(status().isOk());

		mockMvc.perform(csrfRequest(post("/api/payment/create-order"), csrf)
						.session(session))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Your cart is empty."));

		mockMvc.perform(csrfRequest(post("/api/payment/verify"), csrf)
						.session(session)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"razorpayOrderId":"","razorpayPaymentId":"","razorpaySignature":""}
								"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void reportsAnExpiredSessionWithAReauthenticationMessage() throws Exception {
		mockMvc.perform(get("/api/cart").cookie(new Cookie("JSESSIONID", "expired-session")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("SESSION_EXPIRED"))
				.andExpect(jsonPath("$.detail").value("Your session has expired. Please sign in again."));
	}

	@Test
	void keepsCartItemsPrivateAndEnforcesStockOnTheServer() throws Exception {
		Product product = productRepository.save(new Product(
				"Desk Lamp",
				"Adjustable LED lamp",
				new java.math.BigDecimal("29.99"),
				3,
				"/images/lamp.svg",
				null));
		MockHttpSession firstUserSession = sessionFrom(register("first@example.test", "correct-horse-42"));

		CsrfRequest firstUserCsrf = fetchCsrf(firstUserSession);
		mockMvc.perform(csrfRequest(post("/api/cart/items"), firstUserCsrf)
						.session(firstUserSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"productId":%d,"quantity":1}
								""".formatted(product.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemCount").value(1))
				.andExpect(jsonPath("$.items[0].lineTotal").value(29.99));

		mockMvc.perform(csrfRequest(post("/api/cart/items"), firstUserCsrf)
						.session(firstUserSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"productId":%d,"quantity":1}
								""".formatted(product.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemCount").value(2));

		mockMvc.perform(csrfRequest(post("/api/cart/items"), firstUserCsrf)
						.session(firstUserSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"productId":%d,"quantity":2}
								""".formatted(product.getId())))
				.andExpect(status().isConflict());

		MockHttpSession secondUserSession = sessionFrom(register("second@example.test", "correct-horse-42"));
		mockMvc.perform(get("/api/cart").session(secondUserSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemCount").value(0))
				.andExpect(jsonPath("$.items").isEmpty());
		mockMvc.perform(get("/api/cart").session(firstUserSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemCount").value(2))
				.andExpect(jsonPath("$.items[0].productId").value(product.getId()));

		mockMvc.perform(csrfRequest(patch("/api/cart/items/{productId}", product.getId()), firstUserCsrf)
						.session(firstUserSession)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"quantity":3}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemCount").value(3));
		mockMvc.perform(csrfRequest(delete("/api/cart/items/{productId}", product.getId()), firstUserCsrf)
						.session(firstUserSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemCount").value(0));
	}

	@Test
	void allowsPublicCatalogReadsAndKeepsProductWritesProtected() throws Exception {
		mockMvc.perform(get("/api/products")).andExpect(status().isOk());
		CsrfRequest csrf = fetchCsrf(null);
		mockMvc.perform(csrfRequest(post("/api/products"), csrf)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Guest Product","price":12.50,"stockQuantity":1}
								"""))
				.andExpect(status().isUnauthorized());
	}

	private MvcResult register(String email, String password) throws Exception {
		return mockMvc.perform(registrationRequest(
						email,
						"+1 555 123 4567",
						password,
						null))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value(email.trim().toLowerCase()))
				.andReturn();
	}

	private MockHttpServletRequestBuilder registrationRequest(
			String email,
			String phoneNumber,
			String password,
			String answerOverride) throws Exception {
		CsrfRequest csrf = fetchCsrf(null);
		MockHttpServletRequestBuilder captchaRequest = get("/api/auth/captcha");
		if (csrf.session() != null) captchaRequest.session(csrf.session());
		MvcResult captchaResult = mockMvc.perform(captchaRequest)
				.andExpect(status().isOk())
				.andReturn();
		MockHttpSession session = (MockHttpSession) captchaResult.getRequest().getSession(false);
		String question = objectMapper.readTree(captchaResult.getResponse().getContentAsString())
				.get("question").asText();
		Matcher questionMatcher = Pattern.compile("What is (\\d+) ([+-]) (\\d+)\\?")
				.matcher(question);
		assertTrue(questionMatcher.matches(), "Unexpected CAPTCHA question: " + question);
		int first = Integer.parseInt(questionMatcher.group(1));
		int second = Integer.parseInt(questionMatcher.group(3));
		String answer = Integer.toString(questionMatcher.group(2).equals("+")
				? first + second
				: first - second);
		if (answerOverride != null) answer = answerOverride;
		CsrfRequest sessionCsrf = new CsrfRequest(csrf.token(), csrf.cookie(), session);
		return csrfRequest(post("/api/auth/register"), sessionCsrf)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(java.util.Map.of(
						"email", email,
						"phoneNumber", phoneNumber,
						"password", password,
						"captchaAnswer", answer)));
	}

	private CsrfRequest fetchCsrf(MockHttpSession session) throws Exception {
		MockHttpServletRequestBuilder request = get("/api/auth/csrf");
		if (session != null) request.session(session);
		MvcResult result = mockMvc.perform(request)
				.andExpect(status().isOk())
				.andReturn();
		JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
		Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
		assertTrue(cookie != null, "CSRF token " + body + ", cookies " + result.getResponse().getHeaderNames()
				+ ", set-cookie " + result.getResponse().getHeader("Set-Cookie"));
		MockHttpSession requestSession = (MockHttpSession) result.getRequest().getSession(false);
		return new CsrfRequest(body.get("token").asText(), cookie, requestSession);
	}

	private MockHttpServletRequestBuilder csrfRequest(
			MockHttpServletRequestBuilder request,
			CsrfRequest csrf) {
		request.cookie(csrf.cookie()).header("X-CSRF-TOKEN", csrf.token());
		if (csrf.session() != null) request.session(csrf.session());
		return request;
	}

	private MockHttpSession sessionFrom(MvcResult result) {
		return (MockHttpSession) result.getRequest().getSession(false);
	}

	private record CsrfRequest(String token, Cookie cookie, MockHttpSession session) {
	}
}
