package com.ECommerce.App.modules.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CheckoutOrderRequest(
		@NotNull(message = "Please select a delivery address before proceeding to payment.")
		Long addressId,
		@Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]*$")
		String promotionCode) {
}
