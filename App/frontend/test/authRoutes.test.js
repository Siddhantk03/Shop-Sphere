import assert from "node:assert/strict";
import test from "node:test";
import { requestJson } from "../src/services/apiClient.js";
import { getAuthPageUrl, getReturnTo } from "../src/utils/authRoutes.js";

test("authentication links preserve a same-origin return path", () => {
  const url = getAuthPageUrl("register", "/?category=4#products");

  assert.equal(url, "/register?returnTo=%2F%3Fcategory%3D4%23products");
  assert.equal(
    getReturnTo("?returnTo=%2F%3Fcategory%3D4%23products", "http://localhost:5173"),
    "/?category=4#products",
  );
});

test("authentication return paths reject external and auth-page redirects", () => {
  assert.equal(
    getReturnTo("?returnTo=https%3A%2F%2Fattacker.example", "http://localhost:5173"),
    "/",
  );
  assert.equal(
    getReturnTo("?returnTo=%2Flogin%3FreturnTo%3D%252F", "http://localhost:5173"),
    "/",
  );
});

test("API calls use session cookies and include the CSRF request header", async () => {
  const previousFetch = globalThis.fetch;
  let requestOptions;
  globalThis.fetch = async (_path, options) => {
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ({ itemCount: 0 }),
    };
  };

  try {
    const result = await requestJson("/api/cart", {
      method: "POST",
      body: { productId: 7, quantity: 1 },
      csrfToken: "csrf-value",
    });

    assert.deepEqual(result, { itemCount: 0 });
    assert.equal(requestOptions.credentials, "include");
    assert.equal(requestOptions.headers["X-CSRF-TOKEN"], "csrf-value");
    assert.equal(requestOptions.headers.Authorization, undefined);
  } finally {
    globalThis.fetch = previousFetch;
  }
});
