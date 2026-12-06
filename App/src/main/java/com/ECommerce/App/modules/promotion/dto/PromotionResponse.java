package com.ECommerce.App.modules.promotion.dto;

import com.ECommerce.App.modules.promotion.Promotion;
import java.time.Instant;

public record PromotionResponse(
		Long id,
		String code,
		int percentOff,
		long minimumOrderPaise,
		Integer maxUses,
		int usedCount,
		int reservedUses,
		String eligibleEmail,
		Instant validFrom,
		Instant validUntil,
		boolean active) {

	public static PromotionResponse from(Promotion promotion) {
		return new PromotionResponse(
				promotion.getId(),
				promotion.getCode(),
				promotion.getPercentOff(),
				promotion.getMinimumOrderPaise(),
				promotion.getMaxUses(),
				promotion.getUsedCount(),
				promotion.getReservedUses(),
				promotion.getEligibleEmail(),
				promotion.getValidFrom(),
				promotion.getValidUntil(),
				promotion.isActive());
	}
}
