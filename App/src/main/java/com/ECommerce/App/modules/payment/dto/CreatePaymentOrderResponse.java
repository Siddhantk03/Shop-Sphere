package com.ECommerce.App.modules.payment.dto;

public record CreatePaymentOrderResponse(
		String orderId,
		long amount,
		String currency,
		String keyId) {
}
