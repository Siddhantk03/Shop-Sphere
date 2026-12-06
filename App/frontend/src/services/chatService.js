import { ApiError, requestJson } from "./apiClient.js";
import { getCsrfToken } from "./authService.js";

async function resolveCsrfToken(csrfToken, ensureCsrfToken) {
  if (csrfToken) return csrfToken;
  if (typeof ensureCsrfToken === "function") {
    const token = await ensureCsrfToken();
    if (token) return token;
  }
  return getCsrfToken();
}

export async function getChatHistory() {
  return requestJson("/api/chat/history");
}

export async function clearChatHistory(csrfToken, ensureCsrfToken) {
  const token = await resolveCsrfToken(csrfToken, ensureCsrfToken);
  return requestJson("/api/chat/history", {
    method: "DELETE",
    csrfToken: token,
  });
}

export async function sendChatMessage(messages, csrfToken, ensureCsrfToken) {
  const token = await resolveCsrfToken(csrfToken, ensureCsrfToken);
  return requestJson("/api/chat", {
    method: "POST",
    body: { messages },
    csrfToken: token,
  });
}

export async function streamChatMessage(
  messages,
  { csrfToken, ensureCsrfToken, onDelta, signal } = {},
) {
  const token = await resolveCsrfToken(csrfToken, ensureCsrfToken);
  const headers = {
    Accept: "text/event-stream, application/json",
    "Content-Type": "application/json",
  };
  if (token) headers["X-CSRF-TOKEN"] = token;

  let response;
  try {
    response = await fetch("/api/chat/stream", {
      method: "POST",
      headers,
      body: JSON.stringify({ messages }),
      credentials: "include",
      signal,
    });
  } catch (error) {
    if (error?.name === "AbortError") throw error;
    return sendChatMessage(messages, token, ensureCsrfToken);
  }

  if (!response.ok) {
    if (response.status === 404 || response.status === 405) {
      return sendChatMessage(messages, token, ensureCsrfToken);
    }
    const text = await response.text();
    let message = `AI request failed (${response.status}).`;
    if (text) {
      try {
        const problem = JSON.parse(text);
        message = problem.detail || problem.message || message;
      } catch {
        message = text.slice(0, 200);
      }
    }
    throw new ApiError(message, response.status);
  }

  const contentType = response.headers.get("content-type") || "";
  if (!contentType.includes("text/event-stream") || !response.body) {
    const data = await response.json();
    if (data?.reply && typeof onDelta === "function") onDelta(data.reply);
    return data;
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";
  let fullReply = "";
  let eventName = "message";

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });
    const lines = buffer.split(/\r?\n/);
    buffer = lines.pop() || "";

    for (const rawLine of lines) {
      const line = rawLine.trimEnd();
      if (!line) {
        eventName = "message";
        continue;
      }
      if (line.startsWith("event:")) {
        eventName = line.slice(6).trim();
        continue;
      }
      if (!line.startsWith("data:")) continue;
      const payloadText = line.slice(5).trim();
      if (!payloadText) continue;

      const parsed = JSON.parse(payloadText);
      if (eventName === "error") {
        throw new ApiError(parsed.message || "AI streaming failed.", 502);
      }
      if (eventName === "delta" && parsed.delta) {
        fullReply += parsed.delta;
        if (typeof onDelta === "function") onDelta(parsed.delta);
      } else if (eventName === "done" && parsed.reply) {
        fullReply = parsed.reply;
      }
    }
  }

  return { reply: fullReply };
}
