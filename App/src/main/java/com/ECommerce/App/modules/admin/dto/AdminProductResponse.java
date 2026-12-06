package com.ECommerce.App.modules.admin.dto;

import com.ECommerce.App.modules.product.Product;
import java.math.BigDecimal;

public record AdminProductResponse(
		Long id,
		String name,
		String description,
		BigDecimal price,
		int stockQuantity,
		int availableStockQuantity,
		int reservedQuantity,
		String imageUrl,
		String externalUrl,
		Long categoryId,
		String categoryName,
		boolean archived) {

	public static AdminProductResponse from(Product product) {
		return new AdminProductResponse(
				product.getId(),
				product.getName(),
				product.getDescription(),
				product.getPrice(),
				product.getStockQuantity(),
				product.getAvailableStockQuantity(),
				product.getReservedQuantity(),
				product.getImageUrl(),
				product.getExternalUrl(),
				product.getCategory() == null ? null : product.getCategory().getId(),
				product.getCategory() == null ? null : product.getCategory().getName(),
				product.isArchived());
	}
}
