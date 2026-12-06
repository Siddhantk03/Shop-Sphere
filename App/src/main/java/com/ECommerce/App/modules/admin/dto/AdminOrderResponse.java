package com.ECommerce.App.modules.admin.dto;

import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.FulfillmentStatus;
import com.ECommerce.App.modules.order.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AdminOrderResponse(
		Long id,
		String customerEmail,
		String providerOrderId,
		long amountPaise,
		long subtotalPaise,
		long discountPaise,
		String promotionCode,
		String currency,
		OrderStatus paymentStatus,
		FulfillmentStatus fulfillmentStatus,
		Instant createdAt,
		List<Item> items) {

	public static AdminOrderResponse from(CustomerOrder order) {
		return new AdminOrderResponse(
				order.getId(),
				maskEmail(order.getUser().getEmail()),
				order.getRazorpayOrderId(),
				order.getAmountPaise(),
				order.getSubtotalPaise(),
				order.getDiscountPaise(),
				order.getPromotionCode(),
				order.getCurrency(),
				order.getStatus(),
				order.getFulfillmentStatus(),
				order.getCreatedAt(),
				order.getItems().stream()
						.map(item -> new Item(
								item.getProductName(),
								item.getQuantity(),
								item.getUnitPrice(),
								item.getLineTotal()))
						.toList());
	}

	private static String maskEmail(String email) {
		int separator = email.indexOf('@');
		if (separator <= 1) return "***" + email.substring(Math.max(separator, 0));
		return email.charAt(0) + "***" + email.substring(separator);
	}

	public record Item(String productName, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
	}
}
