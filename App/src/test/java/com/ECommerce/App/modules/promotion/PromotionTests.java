package com.ECommerce.App.modules.promotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ECommerce.App.common.exception.ResourceConflictException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PromotionTests {

	@Test
	void reservesUsageAndOnlyConsumesItAfterPayment() {
		Instant now = Instant.now();
		Promotion promotion = new Promotion(
				"save20", 20, 0, 1, null,
				now.minusSeconds(60), now.plusSeconds(600), true);

		assertEquals(2_000, promotion.reserve("buyer@example.test", 10_000, now));
		assertEquals(1, promotion.getReservedUses());
		assertEquals(0, promotion.getUsedCount());

		promotion.consumeReservation();
		assertEquals(0, promotion.getReservedUses());
		assertEquals(1, promotion.getUsedCount());
		assertThrows(ResourceConflictException.class,
				() -> promotion.reserve("buyer@example.test", 10_000, now));
	}

	@Test
	void releasesAReservationAfterCheckoutCancellation() {
		Instant now = Instant.now();
		Promotion promotion = new Promotion(
				"save20", 20, 0, 1, "buyer@example.test",
				now.minusSeconds(60), now.plusSeconds(600), true);

		promotion.reserve("buyer@example.test", 10_000, now);
		promotion.releaseReservation();

		assertEquals(0, promotion.getReservedUses());
		assertEquals(0, promotion.getUsedCount());
		assertThrows(ResourceConflictException.class,
				() -> promotion.reserve("other@example.test", 10_000, now));
	}
}
