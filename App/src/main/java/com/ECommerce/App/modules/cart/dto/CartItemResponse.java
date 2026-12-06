package com.ECommerce.App.modules.cart.dto;

import java.math.BigDecimal;

public record CartItemResponse(
		Long productId,
		String productName,
		String description,
		BigDecimal price,
		String imageUrl,
		int stockQuantity,
		int quantity,
		BigDecimal lineTotal) {
}
