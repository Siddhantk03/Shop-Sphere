package com.ECommerce.App.modules.order.dto;

import com.ECommerce.App.modules.order.CustomerOrder;
import com.ECommerce.App.modules.order.FulfillmentStatus;
import com.ECommerce.App.modules.order.OrderStatus;
import java.time.Instant;

public record CustomerOrderSummaryResponse(
		Long id,
		long subtotalPaise,
		long discountPaise,
		long amountPaise,
		String currency,
		String promotionCode,
		OrderStatus paymentStatus,
		FulfillmentStatus fulfillmentStatus,
		Instant fulfillmentUpdatedAt,
		Instant createdAt) {

	public static CustomerOrderSummaryResponse from(CustomerOrder order) {
		return new CustomerOrderSummaryResponse(
				order.getId(),
				order.getSubtotalPaise(),
				order.getDiscountPaise(),
				order.getAmountPaise(),
				order.getCurrency(),
				order.getPromotionCode(),
				order.getStatus(),
				order.getFulfillmentStatus(),
				order.getFulfillmentUpdatedAt(),
				order.getCreatedAt());
	}
}
