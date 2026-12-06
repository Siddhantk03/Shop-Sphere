package com.ECommerce.App.modules.category;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.product.ProductRepository;
import com.ECommerce.App.modules.user.User;
import com.ECommerce.App.modules.user.UserRepository;
import com.ECommerce.App.modules.user.UserRole;
import java.math.BigDecimal;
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
class CategoryControllerTests {

	private MockMvc mockMvc;

	@Autowired
	private CategoryRepository categoryRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private WebApplicationContext webApplicationContext;

	@BeforeEach
	void configureRequestHandlingAndClearCategories() {
		mockMvc = webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
		productRepository.deleteAll();
		categoryRepository.deleteAll();
		User admin = userRepository.findFirstByEmailIgnoreCase("user")
				.orElseGet(() -> new User("user", null, "test-password-hash"));
		admin.setRole(UserRole.ADMIN);
		userRepository.save(admin);
	}

	@Test
	void preventsDeletingCategoriesThatStillHaveProducts() throws Exception {
		Category category = categoryRepository.save(new Category("Lighting", "Lamps and fixtures"));
		productRepository.save(new Product(
				"Desk Lamp",
				"Adjustable LED lamp",
				new BigDecimal("29.99"),
				12,
				null,
				category));

		mockMvc.perform(delete("/api/categories/{id}", category.getId()).with(csrf()))
				.andExpect(status().isConflict());
	}

	@Test
	void supportsCategoryCrud() throws Exception {
		mockMvc.perform(post("/api/categories")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Lighting",
								  "description": "Lamps and fixtures"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/categories/\\d+")))
				.andExpect(jsonPath("$.name").value("Lighting"))
				.andExpect(jsonPath("$.slug").value("lighting"))
				.andExpect(jsonPath("$.imageUrl").value(org.hamcrest.Matchers.nullValue()));

		Long categoryId = categoryRepository.findAll().get(0).getId();
		mockMvc.perform(get("/api/categories"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(categoryId))
				.andExpect(jsonPath("$[0].name").value("Lighting"))
				.andExpect(jsonPath("$[0].slug").value("lighting"))
				.andExpect(jsonPath("$[0].imageUrl").value(org.hamcrest.Matchers.nullValue()));

		mockMvc.perform(put("/api/categories/{id}", categoryId)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Home Lighting",
								  "description": "Updated description"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Home Lighting"));

		mockMvc.perform(delete("/api/categories/{id}", categoryId).with(csrf()))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/categories/{id}", categoryId))
				.andExpect(status().isNotFound());
	}

	@Test
	void rejectsBlankCategoryNames() throws Exception {
		mockMvc.perform(post("/api/categories")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": " "
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists());
	}
}
