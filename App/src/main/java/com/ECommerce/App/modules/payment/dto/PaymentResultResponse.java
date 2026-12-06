package com.ECommerce.App.modules.payment.dto;

import com.ECommerce.App.modules.order.OrderStatus;
import com.ECommerce.App.modules.order.dto.CustomerOrderResponse;

public record PaymentResultResponse(
		String orderId,
		OrderStatus status,
		boolean verified,
		String message,
		CustomerOrderResponse order) {

	public PaymentResultResponse(String orderId, OrderStatus status, boolean verified, String message) {
		this(orderId, status, verified, message, null);
	}
}
