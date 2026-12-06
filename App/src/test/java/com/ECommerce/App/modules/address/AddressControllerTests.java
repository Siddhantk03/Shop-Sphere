package com.ECommerce.App.modules.address;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import com.ECommerce.App.modules.cart.Cart;
import com.ECommerce.App.modules.cart.CartItem;
import com.ECommerce.App.modules.cart.CartRepository;
import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.payment.RazorpayGateway;
import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.product.ProductRepository;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class AddressControllerTests {

	private MockMvc mockMvc;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AddressRepository addressRepository;

	@Autowired
	private CartRepository cartRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CustomerOrderRepository orderRepository;

	@Autowired
	private ObjectMapper objectMapper;

	@MockitoBean
	private RazorpayGateway razorpayGateway;

	private User buyer;
	private User otherUser;

	@BeforeEach
	void setUp() {
		mockMvc = webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
		orderRepository.deleteAll();
		cartRepository.deleteAll();
		addressRepository.deleteAll();
		productRepository.deleteAll();
		userRepository.deleteAll();
		buyer = userRepository.save(new User("buyer-addr@example.test", "9876543210", "hash"));
		otherUser = userRepository.save(new User("other-addr@example.test", "9876543211", "hash"));
	}

	@Test
	void requiresAuthenticationForAddressesAndCheckout() throws Exception {
		mockMvc.perform(get("/api/addresses"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/addresses").with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/orders/checkout").with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"addressId\":1}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void savesValidAddressAndEnforcesServerSideValidation() throws Exception {
		mockMvc.perform(post("/api/addresses")
						.with(user(buyer.getEmail()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "fullName": "",
								  "phoneNumber": "123",
								  "pincode": "00012",
								  "addressLine1": "",
								  "city": "Bengaluru",
								  "state": "Karnataka",
								  "addressType": "HOME",
								  "isDefault": true
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.phoneNumber").exists())
				.andExpect(jsonPath("$.errors.pincode").exists())
				.andExpect(jsonPath("$.errors.fullName").exists());

		mockMvc.perform(post("/api/addresses")
						.with(user(buyer.getEmail()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "fullName": "Asha Rao",
								  "phoneNumber": "9876543210",
								  "pincode": "560001",
								  "addressLine1": "12 MG Road",
								  "addressLine2": "Near Metro",
								  "city": "Bengaluru",
								  "state": "Karnataka",
								  "addressType": "HOME",
								  "isDefault": true
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.fullName").value("Asha Rao"))
				.andExpect(jsonPath("$.isDefault").value(true));

		mockMvc.perform(get("/api/addresses").with(user(buyer.getEmail())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].pincode").value("560001"))
				.andExpect(jsonPath("$[0].addressType").value("HOME"));
	}

	@Test
	void blocksCheckoutWithoutOwnedAddressAndAttachesAddressSnapshotToOrder() throws Exception {
		Product product = productRepository.save(new Product(
				"Brass Lamp", "Warm lamp", new BigDecimal("1500.00"), 5, "/lamp.png", null));
		Cart cart = new Cart(buyer);
		cart.addItem(new CartItem(cart, product, 1));
		cartRepository.save(cart);

		Address otherAddress = addressRepository.save(new Address(
				otherUser, "Other Person", "9999999999", "400001", "1 Marine Drive",
				null, "Mumbai", "Maharashtra", AddressType.WORK, true));

		mockMvc.perform(post("/api/orders/checkout")
						.with(user(buyer.getEmail()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.addressId").exists());

		mockMvc.perform(post("/api/orders/checkout")
						.with(user(buyer.getEmail()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"addressId\":" + otherAddress.getId() + "}"))
				.andExpect(status().isNotFound());

		Address buyerAddress = addressRepository.save(new Address(
				buyer, "Asha Rao", "9876543210", "560001", "12 MG Road",
				"Floor 2", "Bengaluru", "Karnataka", AddressType.HOME, true));

		when(razorpayGateway.createOrder(150000L, "INR"))
				.thenReturn(new RazorpayGateway.RazorpayOrder("order_addr_test_1", 150000L, "INR"));
		when(razorpayGateway.getKeyId()).thenReturn("rzp_test_public");

		MvcResult checkoutResult = mockMvc.perform(post("/api/orders/checkout")
						.with(user(buyer.getEmail()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"addressId\":" + buyerAddress.getId() + "}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.orderId").value("order_addr_test_1"))
				.andExpect(jsonPath("$.amount").value(150000))
				.andReturn();

		CustomerOrder savedOrder = orderRepository
				.findFirstByRazorpayOrderIdAndUser_Id("order_addr_test_1", buyer.getId())
				.orElseThrow();
		assertEquals("Asha Rao", savedOrder.getShippingFullName());
		assertEquals("560001", savedOrder.getShippingPincode());

		mockMvc.perform(get("/api/orders/" + savedOrder.getId()).with(user(buyer.getEmail())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shippingAddress.fullName").value("Asha Rao"))
				.andExpect(jsonPath("$.shippingAddress.pincode").value("560001"));
	}
}
