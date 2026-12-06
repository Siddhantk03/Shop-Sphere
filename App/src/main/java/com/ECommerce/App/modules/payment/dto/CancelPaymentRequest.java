package com.ECommerce.App.modules.payment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CancelPaymentRequest(
		@NotNull CancellationReason reason,
		@Size(max = 64) String paymentId) {

	public enum CancellationReason {
		CANCELLED,
		FAILED
	}
}
