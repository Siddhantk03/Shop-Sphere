import { useState } from "react";
import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";
import { Prism as SyntaxHighlighter } from "react-syntax-highlighter";
import { oneDark, oneLight } from "react-syntax-highlighter/dist/esm/styles/prism";

function CodeBlock({ language, value, darkMode }) {
  const [copied, setCopied] = useState(false);

  async function handleCopy() {
    try {
      await navigator.clipboard.writeText(value);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  }

  return (
    <div className="chat-code-block">
      <div className="chat-code-block__header">
        <span>{language || "code"}</span>
        <button type="button" className="chat-code-block__copy" onClick={handleCopy}>
          {copied ? "Copied!" : "Copy code"}
        </button>
      </div>
      <SyntaxHighlighter
        language={language || "text"}
        style={darkMode ? oneDark : oneLight}
        PreTag="div"
        customStyle={{
          margin: 0,
          borderRadius: "0 0 10px 10px",
          fontSize: "12.5px",
          lineHeight: 1.5,
        }}
      >
        {value}
      </SyntaxHighlighter>
    </div>
  );
}

export default function ChatMessageBubble({
  message,
  darkMode,
  isStreaming = false,
  onRetry,
}) {
  const isUser = message.role === "user";
  const showTypingDots = !isUser && isStreaming && !message.content;

  return (
    <article
      className={`chat-message ${isUser ? "chat-message--user" : "chat-message--assistant"}`}
      aria-label={isUser ? "Your message" : "AI response"}
    >
      <div className="chat-message__avatar" aria-hidden="true">
        {isUser ? "You" : "AI"}
      </div>
      <div className={`chat-bubble ${message.isError ? "chat-bubble--error" : ""}`}>
        {showTypingDots ? (
          <div className="chat-typing-dots" role="status" aria-label="AI is typing">
            <span />
            <span />
            <span />
          </div>
        ) : isUser ? (
          <p className="chat-bubble__plain">{message.content}</p>
        ) : (
          <div className="chat-markdown">
            <ReactMarkdown
              remarkPlugins={[remarkGfm]}
              components={{
                code({ className, children, ...props }) {
                  const match = /language-(\w+)/.exec(className || "");
                  const codeText = String(children).replace(/\n$/, "");
                  if (match || codeText.includes("\n")) {
                    return (
                      <CodeBlock
                        language={match ? match[1] : "text"}
                        value={codeText}
                        darkMode={darkMode}
                      />
                    );
                  }
                  return (
                    <code className="chat-inline-code" {...props}>
                      {children}
                    </code>
                  );
                },
              }}
            >
              {message.content}
            </ReactMarkdown>
            {isStreaming && <span className="chat-stream-caret" aria-hidden="true" />}
          </div>
        )}

        {message.isError && typeof onRetry === "function" && (
          <div className="chat-bubble__actions">
            <button type="button" className="chat-retry-button" onClick={onRetry}>
              Retry
            </button>
          </div>
        )}
      </div>
    </article>
  );
}
