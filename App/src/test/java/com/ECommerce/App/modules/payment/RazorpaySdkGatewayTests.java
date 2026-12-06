package com.ECommerce.App.modules.payment;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ECommerce.App.common.exception.PaymentConfigurationException;
import org.junit.jupiter.api.Test;

class RazorpaySdkGatewayTests {

	@Test
	void requiresBothProviderCredentialsBeforeReturningPublicConfiguration() {
		assertThrows(
				PaymentConfigurationException.class,
				() -> new RazorpaySdkGateway("rzp_test_public", "").getKeyId());
		assertThrows(
				PaymentConfigurationException.class,
				() -> new RazorpaySdkGateway("", "test-secret").getKeyId());
	}

	@Test
	void doesNotAttemptToCreateAProviderOrderWithoutCredentials() {
		RazorpaySdkGateway gateway = new RazorpaySdkGateway("", "");

		assertThrows(
				PaymentConfigurationException.class,
				() -> gateway.createOrder(1000L, "INR"));
	}

	@Test
	void doesNotAttemptToRequestARefundWithoutCredentials() {
		RazorpaySdkGateway gateway = new RazorpaySdkGateway("", "");

		assertThrows(
				PaymentConfigurationException.class,
				() -> gateway.createRefund("pay_test", 500L, "00000000-0000-0000-0000-000000000001"));
	}
}
