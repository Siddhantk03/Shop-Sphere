package com.ECommerce.App.modules.product;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import com.ECommerce.App.modules.category.Category;
import com.ECommerce.App.modules.category.CategoryRepository;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import com.ECommerce.App.modules.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@WithMockUser
class ProductControllerTests {

	private MockMvc mockMvc;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@BeforeEach
	void configureRequestHandlingAndClearProducts() {
		mockMvc = webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
		productRepository.deleteAll();
		categoryRepository.deleteAll();
		User admin = userRepository.findFirstByEmailIgnoreCase("user")
				.orElseGet(() -> new User("user", null, "test-password-hash"));
		admin.setRole(UserRole.ADMIN);
		userRepository.save(admin);
	}

	@Test
	void supportsProductCrud() throws Exception {
		Category category = categoryRepository.save(new Category("Lighting", "Lamps and fixtures"));
		String request = """
				{
				  "name": "Desk Lamp",
				  "description": "Adjustable LED lamp",
				  "price": 29.99,
				  "stockQuantity": 12,
				  "imageUrl": "https://example.test/lamp.png",
				  "categoryId": %d
				}
				""".formatted(category.getId());

		mockMvc.perform(post("/api/products")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/products/\\d+")))
				.andExpect(jsonPath("$.name").value("Desk Lamp"))
				.andExpect(jsonPath("$.description").value("Adjustable LED lamp"))
				.andExpect(jsonPath("$.price").value(29.99))
				.andExpect(jsonPath("$.stockQuantity").value(12))
				.andExpect(jsonPath("$.imageUrl").value("https://example.test/lamp.png"))
				.andExpect(jsonPath("$.categoryName").value("Lighting"));

		mockMvc.perform(get("/api/products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].description").value("Adjustable LED lamp"))
				.andExpect(jsonPath("$[0].price").value(29.99))
				.andExpect(jsonPath("$[0].stockQuantity").value(12))
				.andExpect(jsonPath("$[0].imageUrl").value("https://example.test/lamp.png"));

		Long productId = productRepository.findAll().get(0).getId();
		mockMvc.perform(get("/api/products/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.price").value(29.99))
				.andExpect(jsonPath("$.categoryId").value(category.getId()));
		mockMvc.perform(get("/api/products").param("categoryId", category.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").value("Desk Lamp"));

		String updateRequest = """
				{
				  "name": "Desk Lamp",
				  "description": "Updated lamp",
				  "price": 34.50,
				  "stockQuantity": 8,
				  "imageUrl": "https://example.test/updated-lamp.png",
				  "categoryId": %d
				}
				""".formatted(category.getId());
		mockMvc.perform(put("/api/products/{id}", productId)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(updateRequest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value("Updated lamp"))
				.andExpect(jsonPath("$.price").value(34.50))
				.andExpect(jsonPath("$.stockQuantity").value(8))
				.andExpect(jsonPath("$.imageUrl").value("https://example.test/updated-lamp.png"));

		mockMvc.perform(delete("/api/products/{id}", productId))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/products/{id}", productId).with(csrf()))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/products/{id}", productId))
				.andExpect(status().isNotFound());
	}

	@Test
	void allowsCorsFromTheLocalReactOrigin() throws Exception {
		mockMvc.perform(options("/api/products")
						.header("Origin", "http://localhost:5173")
						.header("Access-Control-Request-Method", "GET")
						.header("Access-Control-Request-Headers", "authorization,x-csrf-token"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
				.andExpect(header().string(
						"Access-Control-Allow-Headers",
						org.hamcrest.Matchers.containsString("x-csrf-token")))
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"));
	}

	@Test
	void allowsCorsFromAnAdditionalConfiguredFrontendOrigin() throws Exception {
		mockMvc.perform(options("/api/products")
						.header("Origin", "http://localhost:5174")
						.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5174"));
	}

	@Test
	void rejectsInvalidProductRequests() throws Exception {
		String request = """
				{
				  "name": " ",
				  "price": 0,
				  "stockQuantity": -1
				}
				""";

		mockMvc.perform(post("/api/products")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(request))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.price").exists())
				.andExpect(jsonPath("$.errors.stockQuantity").exists());
	}
}
