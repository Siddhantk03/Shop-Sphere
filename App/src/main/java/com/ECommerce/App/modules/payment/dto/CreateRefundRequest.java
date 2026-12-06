package com.ECommerce.App.modules.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;

public record CreateRefundRequest(
		@Positive long amountPaise,
		@NotBlank @Pattern(regexp = "^[0-9a-fA-F-]{36}$") String idempotencyKey) {
}
