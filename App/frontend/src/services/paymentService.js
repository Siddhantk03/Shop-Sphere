import { requestJson } from "./apiClient.js";

export function createPaymentOrder(csrfToken, promotionCode = "") {
  return requestJson("/api/payments/orders", {
    method: "POST",
    ...(promotionCode.trim() ? { body: { promotionCode: promotionCode.trim() } } : {}),
    csrfToken,
  });
}

export function checkoutOrder(addressId, csrfToken, promotionCode = "") {
  return requestJson("/api/orders/checkout", {
    method: "POST",
    body: {
      addressId,
      ...(promotionCode.trim() ? { promotionCode: promotionCode.trim() } : {}),
    },
    csrfToken,
  });
}

export function verifyPayment(payment, csrfToken) {
  return requestJson("/api/payments/verify", {
    method: "POST",
    body: {
      razorpayOrderId: payment.razorpay_order_id,
      razorpayPaymentId: payment.razorpay_payment_id,
      razorpaySignature: payment.razorpay_signature,
    },
    csrfToken,
  });
}

export function closePaymentOrder(orderId, reason, csrfToken, paymentId) {
  return requestJson(`/api/payments/orders/${encodeURIComponent(orderId)}/cancel`, {
    method: "POST",
    body: {
      reason,
      ...(paymentId ? { paymentId } : {}),
    },
    csrfToken,
  });
}
