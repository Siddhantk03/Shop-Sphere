import assert from "node:assert/strict";
import test from "node:test";
import { clearChatHistory, getChatHistory, sendChatMessage } from "../src/services/chatService.js";

test("sendChatMessage posts messages with credentials and CSRF token", async () => {
  const originalFetch = globalThis.fetch;
  let capturedUrl = "";
  let capturedOptions = null;

  globalThis.fetch = async (url, options) => {
    capturedUrl = url;
    capturedOptions = options;
    return new Response(JSON.stringify({ reply: "Hello from ShopSphere AI!" }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    const result = await sendChatMessage([{ role: "user", content: "Hello" }], "csrf-token-123");
    assert.equal(capturedUrl, "/api/chat");
    assert.equal(capturedOptions.method, "POST");
    assert.equal(capturedOptions.credentials, "include");
    assert.equal(capturedOptions.headers["X-CSRF-TOKEN"], "csrf-token-123");
    assert.deepEqual(JSON.parse(capturedOptions.body), {
      messages: [{ role: "user", content: "Hello" }],
    });
    assert.deepEqual(result, { reply: "Hello from ShopSphere AI!" });
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("getChatHistory and clearChatHistory call session history endpoints", async () => {
  const originalFetch = globalThis.fetch;
  const calls = [];

  globalThis.fetch = async (url, options) => {
    calls.push({ url, method: options.method });
    if (options.method === "DELETE") {
      return new Response(null, { status: 204 });
    }
    return new Response(JSON.stringify({ messages: [{ role: "user", content: "Hi" }] }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  };

  try {
    const history = await getChatHistory();
    assert.equal(history.messages.length, 1);
    await clearChatHistory("csrf-123");
    assert.deepEqual(calls, [
      { url: "/api/chat/history", method: "GET" },
      { url: "/api/chat/history", method: "DELETE" },
    ]);
  } finally {
    globalThis.fetch = originalFetch;
  }
});
