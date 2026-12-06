package com.ECommerce.App.modules.category;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;

@Entity
@Table(name = "categories")
public class Category {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 2000)
	private String description;

	@Column(length = 120)
	private String slug;

	@Column(length = 2048)
	private String imageUrl;

	protected Category() {
	}

	public Category(String name, String description) {
		this.name = name;
		this.description = description;
		this.slug = slugify(name);
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getSlug() {
		return slug == null || slug.isBlank() ? slugify(name) : slug;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void update(String name, String description) {
		this.name = name;
		this.description = description;
		this.slug = slugify(name);
	}

	public void updateMetadata(String slug, String imageUrl) {
		this.slug = slug;
		this.imageUrl = imageUrl;
	}

	private static String slugify(String value) {
		return value.trim().toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", "-")
				.replaceAll("(^-|-$)", "");
	}
}
