package com.ECommerce.App.modules.product.dto;

import java.math.BigDecimal;

public record ProductResponse(
		Long id,
		String name,
		String description,
		BigDecimal price,
		int stockQuantity,
		String imageUrl,
		String externalUrl,
		Long categoryId,
		String categoryName) {
}
