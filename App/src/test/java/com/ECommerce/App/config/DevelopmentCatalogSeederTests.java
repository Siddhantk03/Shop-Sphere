package com.ECommerce.App.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ECommerce.App.modules.category.Category;
import com.ECommerce.App.modules.category.CategoryRepository;
import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.product.ProductRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class DevelopmentCatalogSeederTests {

	@Mock
	private ProductRepository productRepository;

	@Mock
	private CategoryRepository categoryRepository;

	private final List<Product> storedProducts = new ArrayList<>();
	private final Map<String, Category> storedCategories = new HashMap<>();

	@Test
	void seedsImageProductsWithDescriptionsAndPricesWithoutDuplicatesOnRestart() throws Exception {
		when(productRepository.findAll()).thenAnswer(invocation -> List.copyOf(storedProducts));
		when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
			List<Product> products = invocation.getArgument(0);
			replaceOrAdd(products);
			return products;
		});
		stubCategoryRepository();
		DevelopmentCatalogSeeder seeder = new DevelopmentCatalogSeeder(
				productRepository,
				categoryRepository,
				JsonMapper.builder().build());
		ApplicationArguments arguments = mock(ApplicationArguments.class);

		seeder.run(arguments);
		seeder.run(arguments);

		List<Product> imageProducts = storedProducts.stream()
				.filter(product -> product.getImageUrl() != null
						&& product.getImageUrl().startsWith("https://cdn.dummyjson.com/product-images/"))
				.toList();
		assertEquals(209, storedProducts.size());
		assertEquals(129, imageProducts.size());
		assertEquals(16, storedProducts.stream()
				.filter(product -> product.getCategory() != null
						&& "Home Decor".equals(product.getCategory().getName()))
				.count());
		assertEquals(48, storedProducts.stream()
				.filter(product -> product.getCategory() != null
						&& "Home & Garden".equals(product.getCategory().getName()))
				.count());
		assertEquals(16, storedProducts.stream()
				.filter(product -> product.getCategory() != null
						&& "Personal Style".equals(product.getCategory().getName()))
				.count());
		assertTrue(storedProducts.stream().anyMatch(product ->
				"Glowave Modern Gold Finish Luxury Crystal Flower LED Bedside Pendant Hanging Light"
						.equals(product.getName())));
		Map<String, String> expectedExternalLinks = Map.of(
				"Light Blue Regular Fit Oxford Shirt", "https://www2.hm.com/en_in/productpage.1257417002.html",
				"Black Slim Fit Easy-Iron Shirt", "https://www2.hm.com/en_in/productpage.1242812003.html",
				"Dark Brown Relaxed Fit Linen-Blend Resort Shirt", "https://www2.hm.com/en_in/productpage.1358449001.html",
				"Light Green Checked Relaxed Fit Cotton Shirt", "https://www2.hm.com/en_in/productpage.1310198005.html",
				"Light Denim Brown Cotton Twill Overshirt", "https://www2.hm.com/en_in/productpage.1355734001.html",
				"Beige Slim Fit Tailored Trousers", "https://www2.hm.com/en_in/productpage.1293156004.html",
				"Black Loose Fit Tailored Barrel Trousers", "https://www2.hm.com/en_in/productpage.1367793001.html",
				"Dark Beige Checked Slim Fit Suit Trousers", "https://www2.hm.com/en_in/productpage.1262070006.html",
				"Dark Blue Relaxed Fit Tailored Linen-Blend Trousers", "https://www2.hm.com/en_in/productpage.1283074002.html",
				"Black Loose Fit Cargo Trousers", "https://www2.hm.com/en_in/productpage.1346605001.html");
		Map<String, BigDecimal> expectedPrices = Map.of(
				"Light Blue Regular Fit Oxford Shirt", new BigDecimal("1999"),
				"Black Slim Fit Easy-Iron Shirt", new BigDecimal("1699"),
				"Dark Brown Relaxed Fit Linen-Blend Resort Shirt", new BigDecimal("999"),
				"Light Green Checked Relaxed Fit Cotton Shirt", new BigDecimal("899"),
				"Light Denim Brown Cotton Twill Overshirt", new BigDecimal("1399"),
				"Beige Slim Fit Tailored Trousers", new BigDecimal("1299"),
				"Black Loose Fit Tailored Barrel Trousers", new BigDecimal("1499"),
				"Dark Beige Checked Slim Fit Suit Trousers", new BigDecimal("999"),
				"Dark Blue Relaxed Fit Tailored Linen-Blend Trousers", new BigDecimal("1000"),
				"Black Loose Fit Cargo Trousers", new BigDecimal("1399"));
		expectedExternalLinks.forEach((name, url) -> {
			Product product = storedProducts.stream()
					.filter(candidate -> candidate.getName().equals(name))
					.findFirst()
					.orElseThrow();
			assertEquals(url, product.getExternalUrl());
			assertEquals(expectedPrices.get(name), product.getPrice());
			assertEquals(0, product.getStockQuantity());
		});
		Map<String, Long> suppliedCategoryCounts = storedProducts.stream()
				.filter(product -> product.getCategory() != null)
				.filter(product -> List.of("shirt", "pant", "shoes", "sunglass", "watch")
						.contains(product.getCategory().getName()))
				.collect(Collectors.groupingBy(
						product -> product.getCategory().getName(),
						Collectors.counting()));
		assertEquals(Map.of("shirt", 5L, "pant", 3L, "shoes", 9L, "sunglass", 5L, "watch", 11L),
				suppliedCategoryCounts);
		Product existingMappedProduct = storedProducts.stream()
				.filter(product -> product.getName().equals("Blue & Black Check Shirt"))
				.findFirst()
				.orElseThrow();
		assertEquals(
				"https://image.hm.com/assets/hm/f1/b8/f1b8308f0756851db110ccfcb198c0f6a34cc9d7.jpg?imwidth=396",
				existingMappedProduct.getImageUrl());
		assertEquals("shirt", existingMappedProduct.getCategory().getName());
		assertTrue(storedProducts.stream().anyMatch(product ->
				"Everyday Pants".equals(product.getName())
						&& "/images/product-placeholder.svg".equals(product.getImageUrl())));
		assertEquals("pants-bottomwear", storedCategories.get("pant").getSlug());
		assertEquals(
				"https://image.hm.com/assets/hm/3e/32/3e3212c5c7a12e54fbb7c16ac8c5b46592b8c6f7.jpg?imwidth=396",
				storedCategories.get("pant").getImageUrl());
		Map<String, String> expectedCategoryImages = Map.of(
				"shoes", "https://cdn.dummyjson.com/product-images/mens-shoes/nike-air-jordan-1-red-and-black/thumbnail.webp",
				"pant", "https://image.hm.com/assets/hm/3e/32/3e3212c5c7a12e54fbb7c16ac8c5b46592b8c6f7.jpg?imwidth=396",
				"shirt", "https://image.hm.com/assets/hm/f1/b8/f1b8308f0756851db110ccfcb198c0f6a34cc9d7.jpg?imwidth=396",
				"sunglass", "https://cdn.dummyjson.com/product-images/sunglasses/black-sun-glasses/thumbnail.webp",
				"watch", "https://cdn.dummyjson.com/product-images/mens-watches/rolex-submariner-watch/thumbnail.webp");
		expectedCategoryImages.forEach((name, imageUrl) ->
				assertEquals(imageUrl, storedCategories.get(name).getImageUrl()));
		assertTrue(imageProducts.stream().allMatch(product ->
				product.getDescription() != null
						&& !product.getDescription().isBlank()
						&& product.getPrice().compareTo(BigDecimal.ZERO) > 0
						&& product.getStockQuantity() > 0
						&& product.getCategory() != null));
		verify(productRepository, times(1)).saveAll(anyList());
	}

	@Test
	void addsMissingSamplesWithoutReplacingExistingCatalogData() throws Exception {
		Product existingProduct = new Product(
				"Essence Mascara Lash Princess",
				"Existing description",
				new BigDecimal("123.00"),
				2,
				"/existing-image.png",
				null);
		storedProducts.add(existingProduct);
		when(productRepository.findAll()).thenAnswer(invocation -> List.copyOf(storedProducts));
		when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
			List<Product> products = invocation.getArgument(0);
			replaceOrAdd(products);
			return products;
		});
		stubCategoryRepository();
		DevelopmentCatalogSeeder seeder = new DevelopmentCatalogSeeder(
				productRepository,
				categoryRepository,
				JsonMapper.builder().build());

		seeder.run(mock(ApplicationArguments.class));

		assertEquals(209, storedProducts.size());
		assertSame(existingProduct, storedProducts.stream()
				.filter(product -> product.getName().equals("Essence Mascara Lash Princess"))
				.findFirst()
				.orElse(null));
		assertEquals("Existing description", existingProduct.getDescription());
		assertEquals(new BigDecimal("123.00"), existingProduct.getPrice());
		verify(productRepository, times(1)).saveAll(anyList());
	}

	private void stubCategoryRepository() {
		when(categoryRepository.findFirstByName(anyString()))
				.thenAnswer(invocation -> {
					String name = invocation.getArgument(0);
					return Optional.ofNullable(storedCategories.get(name));
				});
		when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
			Category category = invocation.getArgument(0);
			storedCategories.put(category.getName(), category);
			return category;
		});
	}

	private void replaceOrAdd(List<Product> products) {
		for (Product product : products) {
			int existingIndex = -1;
			for (int index = 0; index < storedProducts.size(); index++) {
				if (storedProducts.get(index).getName().equals(product.getName())) {
					existingIndex = index;
					break;
				}
			}
			if (existingIndex < 0) storedProducts.add(product);
			else storedProducts.set(existingIndex, product);
		}
	}
}
