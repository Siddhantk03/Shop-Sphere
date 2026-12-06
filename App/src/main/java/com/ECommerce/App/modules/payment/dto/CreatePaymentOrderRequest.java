package com.ECommerce.App.modules.payment.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreatePaymentOrderRequest(
		Long addressId,
		@Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]*$") String promotionCode) {
}
