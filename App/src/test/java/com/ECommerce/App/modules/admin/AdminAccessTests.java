package com.ECommerce.App.modules.admin;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.CustomerOrderRepository;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import com.ECommerce.App.modules.user.UserRole;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class AdminAccessTests {

	private MockMvc mockMvc;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AdminAuditLogRepository auditRepository;

	@Autowired
	private CustomerOrderRepository orderRepository;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void configureRequestHandlingAndUsers() {
		mockMvc = webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
		saveUser("customer-admin-test@example.test", UserRole.CUSTOMER);
		saveUser("admin-admin-test@example.test", UserRole.ADMIN);
	}

	@Test
	@WithMockUser(username = "customer-admin-test@example.test")
	void customerCannotReadAdminDataOrWriteCatalog() throws Exception {
		mockMvc.perform(get("/api/admin/dashboard"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/products")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Restricted","price":10.00,"stockQuantity":3}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "admin-admin-test@example.test")
	void adminCanManageCatalogAndActionIsAudited() throws Exception {
		mockMvc.perform(get("/api/admin/dashboard"))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.jsonPath("$.revenueDefinition").exists());
		mockMvc.perform(get("/api/admin/customers"))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/products")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Admin-created item","price":10.00,"stockQuantity":3}
								"""))
				.andExpect(status().isCreated());

		org.assertj.core.api.Assertions.assertThat(auditRepository.findAll())
				.anySatisfy(entry -> {
					org.assertj.core.api.Assertions.assertThat(entry.getActorEmail())
							.isEqualTo("admin-admin-test@example.test");
					org.assertj.core.api.Assertions.assertThat(entry.getAction()).isEqualTo("PRODUCT_CREATED");
				});
	}

	@Test
	@WithMockUser(username = "admin-admin-test@example.test")
	void archivedProductsDisappearFromPublicCatalogAndLeaveAnAuditRecord() throws Exception {
		MvcResult created = mockMvc.perform(post("/api/admin/products")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Archive test item","price":15.00,"stockQuantity":3}
								"""))
				.andExpect(status().isCreated())
				.andReturn();
		long productId = objectMapper.readTree(created.getResponse().getContentAsString())
				.get("id").asLong();

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.patch("/api/admin/products/{id}/archive", productId)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"archived\":true}"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/products/{id}", productId))
				.andExpect(status().isNotFound());

		org.assertj.core.api.Assertions.assertThat(auditRepository.findAll())
				.anySatisfy(entry -> org.assertj.core.api.Assertions.assertThat(entry.getAction())
						.isEqualTo("PRODUCT_ARCHIVED"));
	}

	@Test
	@WithMockUser(username = "admin-admin-test@example.test")
	void fulfillmentUpdatesFollowValidTransitionsAndAreAudited() throws Exception {
		User customer = userRepository.findFirstByEmailIgnoreCase("customer-admin-test@example.test")
				.orElseThrow();
		CustomerOrder order = new CustomerOrder(
				customer, "order_admin_" + UUID.randomUUID(), 2500L, "INR");
		order.markPaid();
		order = orderRepository.save(order);

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.patch("/api/admin/orders/{id}/fulfillment", order.getId())
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"PROCESSING\"}"))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.jsonPath("$.fulfillmentStatus").value("PROCESSING"));

		org.assertj.core.api.Assertions.assertThat(auditRepository.findAll())
				.anySatisfy(entry -> {
					org.assertj.core.api.Assertions.assertThat(entry.getActorEmail())
							.isEqualTo("admin-admin-test@example.test");
					org.assertj.core.api.Assertions.assertThat(entry.getAction())
							.isEqualTo("ORDER_FULFILLMENT_UPDATED");
				});
	}

	private void saveUser(String email, UserRole role) {
		User user = userRepository.findFirstByEmailIgnoreCase(email)
				.orElseGet(() -> new User(email, null, "test-password-hash"));
		user.setRole(role);
		userRepository.save(user);
	}
}
