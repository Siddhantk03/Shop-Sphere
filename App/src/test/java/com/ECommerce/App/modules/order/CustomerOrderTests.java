package com.ECommerce.App.modules.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ECommerce.App.common.exception.ResourceConflictException;
import com.ECommerce.App.modules.user.User;
import org.junit.jupiter.api.Test;

class CustomerOrderTests {

	@Test
	void fulfillmentMustBePaidAndAdvanceOneValidStepAtATime() {
		CustomerOrder order = new CustomerOrder(
				org.mockito.Mockito.mock(User.class), "order_test_fulfillment", 1000L, "INR");
		assertThrows(
				ResourceConflictException.class,
				() -> order.updateFulfillmentStatus(FulfillmentStatus.PROCESSING));

		order.markPaid();
		order.updateFulfillmentStatus(FulfillmentStatus.PROCESSING);
		assertNotNull(order.getFulfillmentUpdatedAt());
		order.updateFulfillmentStatus(FulfillmentStatus.SHIPPED);
		order.updateFulfillmentStatus(FulfillmentStatus.DELIVERED);
		assertEquals(FulfillmentStatus.DELIVERED, order.getFulfillmentStatus());
		assertThrows(
				ResourceConflictException.class,
				() -> order.updateFulfillmentStatus(FulfillmentStatus.SHIPPED));
	}
}
