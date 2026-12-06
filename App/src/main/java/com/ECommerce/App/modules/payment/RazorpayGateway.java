package com.ECommerce.App.modules.payment;

public interface RazorpayGateway {

	String getKeyId();

	RazorpayOrder createOrder(long amountPaise, String currency);

	boolean verifyPaymentSignature(String orderId, String paymentId, String signature);

	RazorpayPayment fetchPayment(String paymentId);

	String fetchOrderStatus(String orderId);

	RazorpayRefund createRefund(String paymentId, long amountPaise, String idempotencyKey);

	RazorpayRefund fetchRefund(String refundId);

	record RazorpayOrder(String id, long amount, String currency) {
	}

	record RazorpayPayment(String id, String orderId, long amount, String currency, String status) {
	}

	record RazorpayRefund(String id, String paymentId, long amount, String status) {
	}
}
