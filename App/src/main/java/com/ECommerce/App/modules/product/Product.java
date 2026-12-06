package com.ECommerce.App.modules.product;

import com.ECommerce.App.modules.category.Category;
import com.ECommerce.App.common.exception.ResourceConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(length = 2000)
	private String description;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@Column(nullable = false)
	private int stockQuantity;

	@Column(nullable = false)
	private int reservedQuantity;

	@Column(nullable = false, columnDefinition = "boolean default false")
	private boolean archived;

	@Column(length = 2048)
	private String imageUrl;

	@Column(length = 2048)
	private String externalUrl;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "category_id")
	private Category category;

	protected Product() {
	}

	public Product(
			String name,
			String description,
			BigDecimal price,
			int stockQuantity,
			String imageUrl,
			Category category) {
		this(name, description, price, stockQuantity, imageUrl, null, category);
	}

	public Product(
			String name,
			String description,
			BigDecimal price,
			int stockQuantity,
			String imageUrl,
			String externalUrl,
			Category category) {
		this.name = name;
		this.description = description;
		this.price = price;
		this.stockQuantity = stockQuantity;
		this.imageUrl = imageUrl;
		this.externalUrl = externalUrl;
		this.category = category;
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

	public BigDecimal getPrice() {
		return price;
	}

	public int getStockQuantity() {
		return stockQuantity;
	}

	public int getAvailableStockQuantity() {
		return stockQuantity - reservedQuantity;
	}

	public int getReservedQuantity() {
		return reservedQuantity;
	}

	public boolean isArchived() {
		return archived;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public String getExternalUrl() {
		return externalUrl;
	}

	public Category getCategory() {
		return category;
	}

	public void assignCategory(Category category) {
		this.category = category;
	}

	public void setArchived(boolean archived) {
		if (archived && reservedQuantity > 0) {
			throw new ResourceConflictException("Product cannot be archived while checkout has reserved stock.");
		}
		this.archived = archived;
	}

	public void adjustStock(int adjustment) {
		long updatedStock = (long) stockQuantity + adjustment;
		if (adjustment == 0 || updatedStock < reservedQuantity || updatedStock > Integer.MAX_VALUE) {
			throw new ResourceConflictException(
					"Stock adjustment must leave at least the reserved quantity available.");
		}
		stockQuantity = (int) updatedStock;
	}

	public void update(
			String name,
			String description,
			BigDecimal price,
			int stockQuantity,
			String imageUrl,
			String externalUrl,
			Category category) {
		if (stockQuantity < reservedQuantity) {
			throw new ResourceConflictException("Product stock cannot be reduced below its reserved quantity.");
		}
		this.name = name;
		this.description = description;
		this.price = price;
		this.stockQuantity = stockQuantity;
		this.imageUrl = imageUrl;
		this.externalUrl = externalUrl;
		this.category = category;
	}

	public void reserveStock(int quantity) {
		if (archived) {
			throw new ResourceConflictException("This product is no longer available for checkout.");
		}
		if (quantity <= 0 || quantity > getAvailableStockQuantity()) {
			throw new ResourceConflictException(
					"Only " + getAvailableStockQuantity() + " unit(s) are available for " + name + ".");
		}
		reservedQuantity += quantity;
	}

	public void releaseReservedStock(int quantity) {
		if (quantity <= 0 || quantity > reservedQuantity) {
			throw new IllegalStateException("Cannot release more product stock than is reserved.");
		}
		reservedQuantity -= quantity;
	}

	public void consumeReservedStock(int quantity) {
		if (quantity <= 0 || quantity > reservedQuantity || quantity > stockQuantity) {
			throw new IllegalStateException("Cannot consume product stock that is not reserved.");
		}
		reservedQuantity -= quantity;
		stockQuantity -= quantity;
	}
}
