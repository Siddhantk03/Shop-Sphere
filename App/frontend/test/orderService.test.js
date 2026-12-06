import assert from "node:assert/strict";
import test from "node:test";
import { getMyOrder, getMyOrders } from "../src/services/orderService.js";

test("getMyOrders fetches paged customer orders with credentials", async () => {
  const previousFetch = globalThis.fetch;
  let requestPath;
  let requestOptions;
  globalThis.fetch = async (path, options) => {
    requestPath = path;
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ({
        items: [{ id: 10, amountPaise: 235500, paymentStatus: "PAID" }],
        page: 1,
        size: 10,
        totalElements: 11,
        totalPages: 2,
      }),
    };
  };

  try {
    const result = await getMyOrders(1, 10);

    assert.equal(requestPath, "/api/orders?page=1&size=10");
    assert.equal(requestOptions.method, "GET");
    assert.equal(requestOptions.credentials, "include");
    assert.equal(result.items[0].id, 10);
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("getMyOrder encodes order ID and fetches order details", async () => {
  const previousFetch = globalThis.fetch;
  let requestPath;
  globalThis.fetch = async (path) => {
    requestPath = path;
    return {
      ok: true,
      status: 200,
      json: async () => ({
        id: 42,
        items: [{ productId: 1, productName: "Glowave Light", quantity: 1 }],
      }),
    };
  };

  try {
    const detail = await getMyOrder(42);

    assert.equal(requestPath, "/api/orders/42");
    assert.equal(detail.items[0].productName, "Glowave Light");
  } finally {
    globalThis.fetch = previousFetch;
  }
});
