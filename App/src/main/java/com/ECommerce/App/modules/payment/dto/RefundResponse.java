package com.ECommerce.App.modules.payment.dto;

import com.ECommerce.App.modules.payment.RefundStatus;
import java.time.Instant;

public record RefundResponse(
		Long id,
		Long orderId,
		String providerRefundId,
		long amountPaise,
		RefundStatus status,
		Instant requestedAt,
		Instant updatedAt) {
}
