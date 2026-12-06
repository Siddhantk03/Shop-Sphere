import assert from "node:assert/strict";
import test from "node:test";
import {
  closePaymentOrder,
  createPaymentOrder,
  verifyPayment,
} from "../src/services/paymentService.js";

test("order creation sends no browser-calculated amount and includes session CSRF", async () => {
  const previousFetch = globalThis.fetch;
  let requestOptions;
  globalThis.fetch = async (_path, options) => {
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ({
        orderId: "order_test_1",
        amount: 1250,
        currency: "INR",
        keyId: "rzp_test_public",
      }),
    };
  };

  try {
    const result = await createPaymentOrder("csrf-token");

    assert.equal(result.amount, 1250);
    assert.equal(requestOptions.method, "POST");
    assert.equal(requestOptions.body, undefined);
    assert.equal(requestOptions.credentials, "include");
    assert.equal(requestOptions.headers["X-CSRF-TOKEN"], "csrf-token");
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("verification sends only Razorpay identifiers and signature", async () => {
  const previousFetch = globalThis.fetch;
  let requestOptions;
  globalThis.fetch = async (_path, options) => {
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ({ verified: true }),
    };
  };

  try {
    await verifyPayment({
      razorpay_order_id: "order_test_1",
      razorpay_payment_id: "pay_test_1",
      razorpay_signature: "signature",
      amount: 999999,
    }, "csrf-token");

    assert.deepEqual(JSON.parse(requestOptions.body), {
      razorpayOrderId: "order_test_1",
      razorpayPaymentId: "pay_test_1",
      razorpaySignature: "signature",
    });
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("promotion codes are sent to the server for checkout validation", async () => {
  const previousFetch = globalThis.fetch;
  let requestOptions;
  globalThis.fetch = async (_path, options) => {
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ({ amount: 1000 }),
    };
  };

  try {
    await createPaymentOrder("csrf-token", "  SAVE20  ");

    assert.deepEqual(JSON.parse(requestOptions.body), { promotionCode: "SAVE20" });
    assert.equal(requestOptions.headers["X-CSRF-TOKEN"], "csrf-token");
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("cancellation is owner-scoped by order ID and sends an explicit outcome", async () => {
  const previousFetch = globalThis.fetch;
  let requestPath;
  let requestOptions;
  globalThis.fetch = async (path, options) => {
    requestPath = path;
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ({ status: "CANCELLED" }),
    };
  };

  try {
    await closePaymentOrder("order_test/1", "CANCELLED", "csrf-token");

    assert.equal(requestPath, "/api/payments/orders/order_test%2F1/cancel");
    assert.deepEqual(JSON.parse(requestOptions.body), { reason: "CANCELLED" });
  } finally {
    globalThis.fetch = previousFetch;
  }
});
