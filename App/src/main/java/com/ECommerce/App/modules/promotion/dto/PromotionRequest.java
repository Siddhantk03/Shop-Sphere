package com.ECommerce.App.modules.promotion.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record PromotionRequest(
		@NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
		@Min(1) @Max(90) int percentOff,
		@PositiveOrZero long minimumOrderPaise,
		@Positive Integer maxUses,
		@Email @Size(max = 254) String eligibleEmail,
		@NotNull Instant validFrom,
		@NotNull Instant validUntil,
		boolean active) {
}
