import { useEffect, useMemo, useRef, useState } from "react";
import ChatMessageBubble from "./ChatMessageBubble.jsx";
import {
  clearChatHistory,
  getChatHistory,
  streamChatMessage,
} from "../services/chatService.js";

const STORAGE_KEY = "shopsphere_ai_chats_v1";

const SUGGESTED_PROMPTS = [
  "Recommend a thoughtful gift under ₹5,000",
  "Compare analog vs quartz watches in ShopSphere",
  "Help me pick a casual outfit for weekend travel",
  "Show a JavaScript fetch example for POST /api/chat",
];

function createEmptyConversation(title = "New Chat") {
  return {
    id: `chat-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
    title,
    updatedAt: Date.now(),
    messages: [],
  };
}

function loadStoredConversations() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return [createEmptyConversation()];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) && parsed.length > 0 ? parsed : [createEmptyConversation()];
  } catch {
    return [createEmptyConversation()];
  }
}

export default function ChatbotWidget({ csrfToken, ensureCsrfToken, user }) {
  const [open, setOpen] = useState(false);
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [darkMode, setDarkMode] = useState(() =>
    typeof window !== "undefined"
      && window.matchMedia?.("(prefers-color-scheme: dark)").matches,
  );
  const [conversations, setConversations] = useState(loadStoredConversations);
  const [activeId, setActiveId] = useState(() => loadStoredConversations()[0].id);
  const [input, setInput] = useState("");
  const [sending, setSending] = useState(false);
  const [historySynced, setHistorySynced] = useState(false);

  const messagesEndRef = useRef(null);
  const textareaRef = useRef(null);
  const abortControllerRef = useRef(null);

  const activeConversation = useMemo(
    () => conversations.find((item) => item.id === activeId) || conversations[0],
    [activeId, conversations],
  );

  useEffect(() => {
    try {
      const sanitized = conversations.slice(0, 15).map((conv) => ({
        ...conv,
        messages: (conv.messages || []).filter((msg) => !msg.isError),
      }));
      localStorage.setItem(STORAGE_KEY, JSON.stringify(sanitized));
    } catch {
      // Ignore storage quota errors.
    }
  }, [conversations]);

  useEffect(() => {
    if (!open || historySynced) return;
    let active = true;
    getChatHistory()
      .then((data) => {
        if (!active) return;
        const serverMessages = Array.isArray(data?.messages) ? data.messages : [];
        if (serverMessages.length > 0) {
          setConversations((prev) => {
            const first = prev[0];
            if (first && first.messages.length === 0) {
              const title = serverMessages[0]?.content?.slice(0, 32) || "Restored Chat";
              return [{ ...first, title, messages: serverMessages }, ...prev.slice(1)];
            }
            return prev;
          });
        }
        setHistorySynced(true);
      })
      .catch(() => {
        if (active) setHistorySynced(true);
      });
    return () => {
      active = false;
    };
  }, [open, historySynced]);

  useEffect(() => {
    if (open) {
      messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
    }
  }, [open, activeConversation?.messages, sending]);

  useEffect(() => {
    if (open) {
      setTimeout(() => textareaRef.current?.focus(), 60);
    }
  }, [open]);

  function updateActiveMessages(updater) {
    setConversations((prev) =>
      prev.map((conv) => {
        if (conv.id !== activeConversation.id) return conv;
        const nextMessages = typeof updater === "function" ? updater(conv.messages) : updater;
        const firstUserMessage = nextMessages.find((m) => m.role === "user");
        return {
          ...conv,
          title: firstUserMessage
            ? firstUserMessage.content.slice(0, 34) + (firstUserMessage.content.length > 34 ? "…" : "")
            : "New Chat",
          updatedAt: Date.now(),
          messages: nextMessages,
        };
      }),
    );
  }

  async function handleNewChat() {
    abortControllerRef.current?.abort();
    setSending(false);
    const created = createEmptyConversation();
    setConversations((prev) => [created, ...prev]);
    setActiveId(created.id);
    setInput("");
    setSidebarOpen(false);
    await clearChatHistory(csrfToken, ensureCsrfToken).catch(() => {});
  }

  async function handleClearConversation() {
    abortControllerRef.current?.abort();
    setSending(false);
    updateActiveMessages([]);
    await clearChatHistory(csrfToken, ensureCsrfToken).catch(() => {});
  }

  async function submitPrompt(promptText, baseMessages = activeConversation.messages) {
    const trimmed = promptText.trim();
    if (!trimmed || sending) return;

    const userMsg = { id: `u-${Date.now()}`, role: "user", content: trimmed };
    const assistantId = `a-${Date.now()}`;
    const historyForApi = [...baseMessages, userMsg]
      .filter((m) => !m.isError && (m.role === "user" || m.role === "assistant"))
      .map(({ role, content }) => ({ role, content }));

    updateActiveMessages([
      ...baseMessages,
      userMsg,
      { id: assistantId, role: "assistant", content: "" },
    ]);
    setInput("");
    setSending(true);

    const controller = new AbortController();
    abortControllerRef.current = controller;

    try {
      const result = await streamChatMessage(historyForApi, {
        csrfToken,
        ensureCsrfToken,
        signal: controller.signal,
        onDelta: (delta) => {
          updateActiveMessages((msgs) =>
            msgs.map((msg) =>
              msg.id === assistantId ? { ...msg, content: `${msg.content}${delta}` } : msg,
            ),
          );
        },
      });
      if (result?.reply) {
        updateActiveMessages((msgs) =>
          msgs.map((msg) =>
            msg.id === assistantId ? { ...msg, content: result.reply } : msg,
          ),
        );
      }
    } catch (error) {
      if (error?.name === "AbortError") return;
      updateActiveMessages((msgs) =>
        msgs.map((msg) =>
          msg.id === assistantId
            ? {
                ...msg,
                content: error?.message || "Unable to get a response from ShopSphere AI.",
                isError: true,
                retryPrompt: trimmed,
                retryBaseMessages: baseMessages,
              }
            : msg,
        ),
      );
    } finally {
      setSending(false);
      abortControllerRef.current = null;
    }
  }

  function handleKeyDown(event) {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      submitPrompt(input);
    }
  }

  return (
    <>
      <button
        type="button"
        className="chat-launcher"
        onClick={() => setOpen((value) => !value)}
        aria-expanded={open}
        aria-label={open ? "Close AI assistant" : "Open ShopSphere AI assistant"}
      >
        <span className="chat-launcher__badge" aria-hidden="true">AI</span>
        <span>{open ? "Close AI" : "Ask ShopSphere AI"}</span>
      </button>

      {open && (
        <div
          className={`chat-overlay ${darkMode ? "chat-overlay--dark" : ""}`}
          role="dialog"
          aria-modal="true"
          aria-label="ShopSphere AI Assistant"
        >
          <div className="chat-panel">
            <aside className={`chat-sidebar ${sidebarOpen ? "chat-sidebar--open" : ""}`}>
              <div className="chat-sidebar__header">
                <button
                  type="button"
                  className="chat-sidebar__new"
                  onClick={handleNewChat}
                >
                  + New Chat
                </button>
              </div>
              <div className="chat-sidebar__list" role="list">
                {conversations.map((conv) => (
                  <button
                    key={conv.id}
                    type="button"
                    className={`chat-sidebar__item ${conv.id === activeConversation.id ? "chat-sidebar__item--active" : ""}`}
                    onClick={() => {
                      setActiveId(conv.id);
                      setSidebarOpen(false);
                    }}
                  >
                    <span>{conv.title}</span>
                  </button>
                ))}
              </div>
              <div className="chat-sidebar__footer">
                <span>{user ? user.email : "Guest session"}</span>
              </div>
            </aside>

            <div className="chat-main">
              <header className="chat-header">
                <div className="chat-header__left">
                  <button
                    type="button"
                    className="chat-icon-button"
                    onClick={() => setSidebarOpen((value) => !value)}
                    aria-label="Toggle chat history sidebar"
                    title="Chats"
                  >
                    ☰
                  </button>
                  <div>
                    <strong>ShopSphere AI</strong>
                    <span className="chat-header__subtitle">Shopping &amp; Code Assistant</span>
                  </div>
                </div>
                <div className="chat-header__actions">
                  <button
                    type="button"
                    className="chat-header__btn"
                    onClick={handleNewChat}
                  >
                    New Chat
                  </button>
                  <button
                    type="button"
                    className="chat-header__btn"
                    onClick={handleClearConversation}
                    disabled={activeConversation.messages.length === 0}
                  >
                    Clear
                  </button>
                  <button
                    type="button"
                    className="chat-icon-button"
                    onClick={() => setDarkMode((value) => !value)}
                    aria-label={darkMode ? "Switch to light mode" : "Switch to dark mode"}
                    title={darkMode ? "Light mode" : "Dark mode"}
                  >
                    {darkMode ? "☀" : "☾"}
                  </button>
                  <button
                    type="button"
                    className="chat-icon-button"
                    onClick={() => setOpen(false)}
                    aria-label="Close AI chat"
                  >
                    ✕
                  </button>
                </div>
              </header>

              <div className="chat-messages">
                {activeConversation.messages.length === 0 ? (
                  <div className="chat-empty">
                    <h3>How can I help you today?</h3>
                    <p>Ask about ShopSphere products, gift ideas, sizing, or technical questions.</p>
                    <div className="chat-suggestions">
                      {SUGGESTED_PROMPTS.map((prompt) => (
                        <button
                          key={prompt}
                          type="button"
                          className="chat-suggestion"
                          onClick={() => submitPrompt(prompt)}
                        >
                          {prompt}
                        </button>
                      ))}
                    </div>
                  </div>
                ) : (
                  activeConversation.messages.map((message, index) => {
                    const isLastAssistant =
                      sending
                      && index === activeConversation.messages.length - 1
                      && message.role === "assistant";
                    return (
                      <ChatMessageBubble
                        key={message.id || index}
                        message={message}
                        darkMode={darkMode}
                        isStreaming={isLastAssistant}
                        onRetry={
                          message.isError && message.retryPrompt
                            ? () => submitPrompt(message.retryPrompt, message.retryBaseMessages || [])
                            : undefined
                        }
                      />
                    );
                  })
                )}
                <div ref={messagesEndRef} />
              </div>

              <form
                className="chat-composer"
                onSubmit={(event) => {
                  event.preventDefault();
                  submitPrompt(input);
                }}
              >
                <textarea
                  ref={textareaRef}
                  rows={1}
                  placeholder="Message ShopSphere AI… (Enter to send, Shift+Enter for new line)"
                  value={input}
                  onChange={(event) => setInput(event.target.value)}
                  onKeyDown={handleKeyDown}
                  disabled={sending}
                />
                <button
                  type="submit"
                  className="chat-composer__send"
                  disabled={sending || !input.trim()}
                  aria-label="Send message"
                >
                  {sending ? <span className="chat-spinner" aria-hidden="true" /> : "Send"}
                </button>
              </form>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
