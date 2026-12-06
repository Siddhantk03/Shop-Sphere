package com.ECommerce.App.config;

import com.ECommerce.App.modules.category.Category;
import com.ECommerce.App.modules.category.CategoryRepository;
import com.ECommerce.App.modules.product.Product;
import com.ECommerce.App.modules.product.ProductRepository;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
@Profile("dev")
public class DevelopmentCatalogSeeder implements ApplicationRunner {

	private static final List<SampleProduct> SAMPLE_PRODUCTS = List.of(
			new SampleProduct(
					"Arc Table Lamp",
					"A warm, dimmable table lamp with a linen shade and a compact oak base.",
					new BigDecimal("4299.00"),
					18,
					"/images/products/arc-table-lamp.svg",
					null,
					"Lighting",
					"Soft lighting for reading corners and bedside tables."),
			new SampleProduct(
					"Studio Wireless Headphones",
					"Comfort-fit over-ear headphones with balanced sound and a fold-flat design.",
					new BigDecimal("6499.00"),
					12,
					"/images/products/wireless-headphones.svg",
					null,
					"Electronics",
					"Everyday audio and personal electronics."),
			new SampleProduct(
					"Indoor Planter Set",
					"A set of two ceramic planters with drainage trays for herbs and small houseplants.",
					new BigDecimal("1599.00"),
					16,
					"/images/products/indoor-planters.svg",
					null,
					"Garden",
					"Greenery and small-space gardening essentials."),
			new SampleProduct(
					"Daily Hydration Serum",
					"A lightweight, fragrance-free facial serum made for a simple morning routine.",
					new BigDecimal("1199.00"),
					10,
					"/images/products/hydration-serum.svg",
					null,
					"Beauty",
					"Skincare and everyday personal care."));

	private final ProductRepository productRepository;
	private final CategoryRepository categoryRepository;
	private final ObjectMapper objectMapper;

	public DevelopmentCatalogSeeder(
			ProductRepository productRepository,
			CategoryRepository categoryRepository,
			ObjectMapper objectMapper) {
		this.productRepository = productRepository;
		this.categoryRepository = categoryRepository;
		this.objectMapper = objectMapper;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) throws IOException {
		List<SampleProduct> sampleProducts = new ArrayList<>(SAMPLE_PRODUCTS);
		try (InputStream input = new ClassPathResource("development-products.json").getInputStream()) {
			sampleProducts.addAll(List.of(objectMapper.readValue(input, SampleProduct[].class)));
		}
		try (InputStream input = new ClassPathResource("home-decor-products.json").getInputStream()) {
			sampleProducts.addAll(List.of(objectMapper.readValue(input, SampleProduct[].class)));
		}
		try (InputStream input = new ClassPathResource("home-garden-products.json").getInputStream()) {
			sampleProducts.addAll(List.of(objectMapper.readValue(input, SampleProduct[].class)));
		}
		try (InputStream input = new ClassPathResource("personal-style-products.json").getInputStream()) {
			sampleProducts.addAll(List.of(objectMapper.readValue(input, SampleProduct[].class)));
		}
		List<SampleProduct> categoryImageProducts;
		try (InputStream input = new ClassPathResource("category-image-products.json").getInputStream()) {
			categoryImageProducts = List.of(objectMapper.readValue(input, SampleProduct[].class));
		}

		Map<String, Product> existingProducts = productRepository.findAll().stream()
				.collect(Collectors.toMap(Product::getName, product -> product, (first, ignored) -> first));
		Map<String, Category> categories = new HashMap<>();
		List<Product> products = new ArrayList<>();
		for (SampleProduct sample : sampleProducts) {
			if (!existingProducts.containsKey(sample.name())) {
				Product product = newProduct(sample, categories);
				existingProducts.put(sample.name(), product);
				products.add(product);
			}
		}
		for (SampleProduct sample : categoryImageProducts) {
			Product existingProduct = existingProducts.get(sample.name());
			if (existingProduct == null) {
				Product product = newProduct(sample, categories);
				existingProducts.put(sample.name(), product);
				products.add(product);
			} else if (Objects.equals(existingProduct.getImageUrl(), sample.imageUrl())
					&& (existingProduct.getCategory() == null
							|| !sample.categoryName().equals(existingProduct.getCategory().getName()))) {
				existingProduct.assignCategory(categories.computeIfAbsent(
						sample.categoryName(),
						name -> findOrCreateCategory(name, sample.categoryDescription())));
				products.add(existingProduct);
			}
		}
		List<CategoryMetadata> categoryMetadata;
		try (InputStream input = new ClassPathResource("fashion-category-metadata.json").getInputStream()) {
			categoryMetadata = List.of(objectMapper.readValue(input, CategoryMetadata[].class));
		}
		for (CategoryMetadata metadata : categoryMetadata) {
			Category category = categories.computeIfAbsent(
					metadata.name(),
					name -> findOrCreateCategory(name, ""));
			category.updateMetadata(metadata.slug(), metadata.imageUrl());
			categoryRepository.save(category);
		}
		if (!products.isEmpty()) {
			productRepository.saveAll(products);
		}
	}

	private Product newProduct(SampleProduct sample, Map<String, Category> categories) {
		return new Product(
				sample.name(),
				sample.description(),
				sample.price(),
				sample.stockQuantity(),
				sample.imageUrl(),
				sample.externalUrl(),
				categories.computeIfAbsent(
						sample.categoryName(),
						name -> findOrCreateCategory(name, sample.categoryDescription())));
	}

	private Category findOrCreateCategory(String name, String description) {
		return categoryRepository.findFirstByName(name)
				.orElseGet(() -> categoryRepository.save(new Category(name, description)));
	}

	private record SampleProduct(
			String name,
			String description,
			BigDecimal price,
			int stockQuantity,
			String imageUrl,
			String externalUrl,
			String categoryName,
			String categoryDescription) {
	}

	private record CategoryMetadata(String name, String slug, String imageUrl) {
	}
}
