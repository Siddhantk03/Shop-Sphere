package com.ECommerce.App.modules.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequest(
		@NotBlank @Size(max = 150) String name,
		@Size(max = 2000) String description,
		@NotNull @DecimalMin("0.01") BigDecimal price,
		@PositiveOrZero int stockQuantity,
		@Size(max = 2048) String imageUrl,
		@Size(max = 2048) @Pattern(regexp = "https://\\S+") String externalUrl,
		@Positive Long categoryId) {
}
