package com.ECommerce.App.modules.payment;

import java.util.Map;
import java.util.UUID;

import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ECommerce.App.common.exception.PaymentConfigurationException;
import com.ECommerce.App.common.exception.PaymentProviderException;
import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;

@Component
public class RazorpaySdkGateway implements RazorpayGateway {

	private static final Logger log = LoggerFactory.getLogger(RazorpaySdkGateway.class);

	private final String keyId;
	private final String keySecret;

	public RazorpaySdkGateway(
			@Value("${razorpay.key.id:}") String keyId,
			@Value("${razorpay.key.secret:}") String keySecret) {
		this.keyId = keyId;
		this.keySecret = keySecret;
	}

	@Override
	public String getKeyId() {
		requireConfiguration();
		return keyId;
	}

	@Override
	public RazorpayOrder createOrder(long amountPaise, String currency) {
		try {
			JSONObject request = new JSONObject()
					.put("amount", amountPaise)
					.put("currency", currency)
					.put("receipt", UUID.randomUUID().toString())
					.put("payment_capture", 1);
			Order response = getClient().orders.create(request);
			return new RazorpayOrder(
					response.get("id").toString(),
					Long.parseLong(response.get("amount").toString()),
					response.get("currency").toString());
		} catch (RazorpayException | NumberFormatException exception) {
			log.warn("Razorpay createOrder failed: {}", exception.getMessage());
			throw new PaymentProviderException();
		}
	}

	@Override
	public boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
		JSONObject attributes = new JSONObject()
				.put("razorpay_order_id", orderId)
				.put("razorpay_payment_id", paymentId)
				.put("razorpay_signature", signature);
		try {
			return Utils.verifyPaymentSignature(attributes, requireKeySecret());
		} catch (RazorpayException exception) {
			log.warn("Razorpay signature verification failed: {}", exception.getMessage());
			return false;
		}
	}

	@Override
	public RazorpayPayment fetchPayment(String paymentId) {
		try {
			Payment response = getClient().payments.fetch(paymentId);
			Object rawOrderId = response.has("order_id") ? response.get("order_id") : null;
			String orderId = rawOrderId == null || JSONObject.NULL.equals(rawOrderId)
					? ""
					: rawOrderId.toString();
			return new RazorpayPayment(
					response.get("id").toString(),
					orderId,
					Long.parseLong(response.get("amount").toString()),
					response.get("currency").toString(),
					response.get("status").toString());
		} catch (RazorpayException | NumberFormatException exception) {
			log.warn("Razorpay fetchPayment failed for {}: {}", paymentId, exception.getMessage());
			throw new PaymentProviderException();
		}
	}

	@Override
	public String fetchOrderStatus(String orderId) {
		try {
			Order response = getClient().orders.fetch(orderId);
			return response.get("status").toString();
		} catch (RazorpayException exception) {
			log.warn("Razorpay fetchOrderStatus failed for {}: {}", orderId, exception.getMessage());
			throw new PaymentProviderException();
		}
	}

	@Override
	public RazorpayRefund createRefund(String paymentId, long amountPaise, String idempotencyKey) {
		try {
			com.razorpay.Refund response = getClient(idempotencyKey).payments.refund(
					paymentId,
					new JSONObject().put("amount", amountPaise));
			return toRefund(response);
		} catch (RazorpayException | NumberFormatException exception) {
			throw new PaymentProviderException();
		}
	}

	@Override
	public RazorpayRefund fetchRefund(String refundId) {
		try {
			return toRefund(getClient().refunds.fetch(refundId));
		} catch (RazorpayException | NumberFormatException exception) {
			throw new PaymentProviderException();
		}
	}

	private RazorpayRefund toRefund(com.razorpay.Refund response) {
		return new RazorpayRefund(
				response.get("id").toString(),
				response.get("payment_id").toString(),
				Long.parseLong(response.get("amount").toString()),
				response.get("status").toString());
	}

	private RazorpayClient getClient() throws RazorpayException {
		getKeyId();
		return new RazorpayClient(keyId, requireKeySecret());
	}

	private RazorpayClient getClient(String idempotencyKey) throws RazorpayException {
		return getClient().addHeaders(Map.of("X-Idempotency-Key", idempotencyKey));
	}

	private String requireKeySecret() {
		if (keySecret.isBlank()) {
			throw new PaymentConfigurationException();
		}
		return keySecret;
	}

	private void requireConfiguration() {
		if (keyId.isBlank() || keySecret.isBlank()) {
			throw new PaymentConfigurationException();
		}
	}
}
