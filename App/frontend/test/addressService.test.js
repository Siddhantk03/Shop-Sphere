import assert from "node:assert/strict";
import test from "node:test";
import { createAddress, getAddresses } from "../src/services/addressService.js";
import { checkoutOrder } from "../src/services/paymentService.js";

test("getAddresses fetches saved user addresses with credentials", async () => {
  const previousFetch = globalThis.fetch;
  let requestPath;
  let requestOptions;
  globalThis.fetch = async (path, options) => {
    requestPath = path;
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ([{ id: 1, fullName: "Asha Rao", pincode: "560001" }]),
    };
  };

  try {
    const result = await getAddresses();

    assert.equal(requestPath, "/api/addresses");
    assert.equal(requestOptions.method, "GET");
    assert.equal(requestOptions.credentials, "include");
    assert.equal(result[0].pincode, "560001");
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("createAddress posts validated address payload with CSRF header", async () => {
  const previousFetch = globalThis.fetch;
  let requestPath;
  let requestOptions;
  globalThis.fetch = async (path, options) => {
    requestPath = path;
    requestOptions = options;
    return {
      ok: true,
      status: 201,
      json: async () => ({ id: 5, fullName: "Asha Rao", addressType: "HOME" }),
    };
  };

  try {
    const saved = await createAddress({
      fullName: " Asha Rao ",
      phoneNumber: "9876543210",
      pincode: "560001",
      addressLine1: "12 MG Road",
      addressLine2: "",
      city: "Bengaluru",
      state: "Karnataka",
      addressType: "HOME",
      isDefault: true,
    }, "csrf-token");

    assert.equal(requestPath, "/api/addresses");
    assert.equal(requestOptions.method, "POST");
    assert.equal(requestOptions.headers["X-CSRF-TOKEN"], "csrf-token");
    assert.deepEqual(JSON.parse(requestOptions.body), {
      fullName: "Asha Rao",
      phoneNumber: "9876543210",
      pincode: "560001",
      addressLine1: "12 MG Road",
      addressLine2: null,
      city: "Bengaluru",
      state: "Karnataka",
      addressType: "HOME",
      isDefault: true,
    });
    assert.equal(saved.id, 5);
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("checkoutOrder attaches addressId before creating payment order", async () => {
  const previousFetch = globalThis.fetch;
  let requestPath;
  let requestOptions;
  globalThis.fetch = async (path, options) => {
    requestPath = path;
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ({ orderId: "order_123", amount: 150000 }),
    };
  };

  try {
    const order = await checkoutOrder(5, "csrf-token", " SAVE10 ");

    assert.equal(requestPath, "/api/orders/checkout");
    assert.equal(requestOptions.headers["X-CSRF-TOKEN"], "csrf-token");
    assert.deepEqual(JSON.parse(requestOptions.body), {
      addressId: 5,
      promotionCode: "SAVE10",
    });
    assert.equal(order.orderId, "order_123");
  } finally {
    globalThis.fetch = previousFetch;
  }
});
