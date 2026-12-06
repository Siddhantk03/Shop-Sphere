import assert from "node:assert/strict";
import test from "node:test";
import { registerAccount, sendRegistrationOtp } from "../src/services/authService.js";
import { ApiError, requestJson } from "../src/services/apiClient.js";

test("registration submits phone and CAPTCHA answer with the password", async () => {
  const previousFetch = globalThis.fetch;
  let requestOptions;
  globalThis.fetch = async (_path, options) => {
    requestOptions = options;
    return {
      ok: true,
      status: 201,
      json: async () => ({ id: 1 }),
    };
  };

  try {
    await registerAccount(
      "buyer@example.test",
      "+1 555 123 4567",
      "correct-horse-42",
      "12",
      "csrf-token",
    );

    assert.deepEqual(JSON.parse(requestOptions.body), {
      email: "buyer@example.test",
      phoneNumber: "+1 555 123 4567",
      password: "correct-horse-42",
      captchaAnswer: "12",
    });
    assert.equal(requestOptions.headers["X-CSRF-TOKEN"], "csrf-token");
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("sendRegistrationOtp posts email, phone, and CAPTCHA answer to /api/auth/send-otp", async () => {
  const previousFetch = globalThis.fetch;
  let requestPath;
  let requestOptions;
  globalThis.fetch = async (path, options) => {
    requestPath = path;
    requestOptions = options;
    return {
      ok: true,
      status: 200,
      json: async () => ({ message: "OTP sent", expiresInSeconds: 300 }),
    };
  };

  try {
    const result = await sendRegistrationOtp("buyer@example.test", "+91 9876543210", "14", "csrf-token");

    assert.equal(requestPath, "/api/auth/send-otp");
    assert.deepEqual(JSON.parse(requestOptions.body), {
      email: "buyer@example.test",
      phone: "+91 9876543210",
      captchaAnswer: "14",
    });
    assert.equal(requestOptions.headers["X-CSRF-TOKEN"], "csrf-token");
    assert.equal(result.expiresInSeconds, 300);
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("registration includes otp when provided", async () => {
  const previousFetch = globalThis.fetch;
  let requestOptions;
  globalThis.fetch = async (_path, options) => {
    requestOptions = options;
    return {
      ok: true,
      status: 201,
      json: async () => ({ id: 1 }),
    };
  };

  try {
    await registerAccount(
      "buyer@example.test",
      "+91 9876543210",
      "correct-horse-42",
      "14",
      "csrf-token",
      "123456",
    );

    assert.deepEqual(JSON.parse(requestOptions.body), {
      email: "buyer@example.test",
      phoneNumber: "+91 9876543210",
      password: "correct-horse-42",
      captchaAnswer: "14",
      otp: "123456",
    });
  } finally {
    globalThis.fetch = previousFetch;
  }
});

test("API validation errors identify which registration fields need correction", async () => {
  const previousFetch = globalThis.fetch;
  globalThis.fetch = async () => ({
    ok: false,
    status: 400,
    text: async () => JSON.stringify({
      detail: "One or more request fields are invalid",
      errors: { phoneNumber: "Enter a valid phone number" },
    }),
  });

  try {
    await assert.rejects(
      requestJson("/api/auth/register"),
      (error) => error instanceof ApiError
        && error.message.includes("phoneNumber: Enter a valid phone number"),
    );
  } finally {
    globalThis.fetch = previousFetch;
  }
});
