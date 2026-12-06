package com.ECommerce.App.modules.chat;

import com.ECommerce.App.modules.chat.dto.ChatHistoryResponse;
import com.ECommerce.App.modules.chat.dto.ChatMessageDto;
import com.ECommerce.App.modules.chat.dto.ChatRequest;
import com.ECommerce.App.modules.chat.dto.ChatResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class ChatService {

	private static final Logger log = LoggerFactory.getLogger(ChatService.class);
	private static final String SESSION_HISTORY_KEY = "SHOPSPHERE_AI_CHAT_HISTORY";

	private final AiChatGateway aiChatGateway;
	private final int maxHistoryMessages;
	private final ExecutorService streamExecutor = Executors.newVirtualThreadPerTaskExecutor();

	public ChatService(
			AiChatGateway aiChatGateway,
			@Value("${app.ai.chat.max-history-messages:20}") int maxHistoryMessages) {
		this.aiChatGateway = aiChatGateway;
		this.maxHistoryMessages = Math.max(2, maxHistoryMessages);
	}

	public ChatResponse chat(ChatRequest request, HttpSession session) {
		List<ChatMessageDto> sanitized = sanitizeMessages(request.messages());
		List<ChatMessageDto> context = mergeWithSessionHistory(session, sanitized);
		log.info("Processing AI chat request (messages={}, session={})", context.size(), session.getId());
		String reply = aiChatGateway.generateReply(context);
		appendAssistantReply(session, context, reply);
		return new ChatResponse(reply);
	}

	public SseEmitter streamChat(ChatRequest request, HttpSession session) {
		List<ChatMessageDto> sanitized = sanitizeMessages(request.messages());
		List<ChatMessageDto> context = mergeWithSessionHistory(session, sanitized);
		log.info("Processing streaming AI chat request (messages={}, session={})", context.size(), session.getId());

		SseEmitter emitter = new SseEmitter(60_000L);
		streamExecutor.submit(() -> aiChatGateway.streamReply(
				context,
				delta -> {
					try {
						emitter.send(SseEmitter.event().name("delta").data(Map.of("delta", delta)));
					} catch (IOException ex) {
						emitter.completeWithError(ex);
					}
				},
				fullReply -> {
					appendAssistantReply(session, context, fullReply);
					try {
						emitter.send(SseEmitter.event().name("done").data(Map.of("reply", fullReply)));
						emitter.complete();
					} catch (IOException ex) {
						emitter.completeWithError(ex);
					}
				},
				error -> {
					try {
						emitter.send(SseEmitter.event().name("error").data(Map.of("message", error.getMessage())));
					} catch (IOException ignored) {
						// Client already disconnected.
					}
					emitter.completeWithError(error);
				}));
		return emitter;
	}

	public ChatHistoryResponse getHistory(HttpSession session) {
		return new ChatHistoryResponse(readSessionHistory(session));
	}

	public void clearHistory(HttpSession session) {
		session.removeAttribute(SESSION_HISTORY_KEY);
		log.info("Cleared AI chat history for session {}", session.getId());
	}

	private List<ChatMessageDto> sanitizeMessages(List<ChatMessageDto> incoming) {
		List<ChatMessageDto> sanitized = new ArrayList<>(incoming.size());
		for (ChatMessageDto message : incoming) {
			String role = message.role().trim().toLowerCase(Locale.ROOT);
			if (!"user".equals(role) && !"assistant".equals(role)) {
				throw new IllegalArgumentException("Unsupported chat message role: " + message.role());
			}
			sanitized.add(new ChatMessageDto(role, message.content().trim()));
		}
		return sanitized;
	}

	private List<ChatMessageDto> mergeWithSessionHistory(HttpSession session, List<ChatMessageDto> incoming) {
		List<ChatMessageDto> merged = new ArrayList<>();
		if (incoming.size() == 1) {
			merged.addAll(readSessionHistory(session));
			merged.addAll(incoming);
		} else {
			merged.addAll(incoming);
		}
		if (merged.size() > maxHistoryMessages) {
			return new ArrayList<>(merged.subList(merged.size() - maxHistoryMessages, merged.size()));
		}
		return merged;
	}

	private void appendAssistantReply(HttpSession session, List<ChatMessageDto> context, String reply) {
		List<ChatMessageDto> updated = new ArrayList<>(context);
		updated.add(new ChatMessageDto("assistant", reply));
		if (updated.size() > maxHistoryMessages) {
			updated = new ArrayList<>(updated.subList(updated.size() - maxHistoryMessages, updated.size()));
		}
		session.setAttribute(SESSION_HISTORY_KEY, updated);
	}

	@SuppressWarnings("unchecked")
	private List<ChatMessageDto> readSessionHistory(HttpSession session) {
		Object stored = session.getAttribute(SESSION_HISTORY_KEY);
		if (stored instanceof List<?> list) {
			List<ChatMessageDto> history = new ArrayList<>(list.size());
			for (Object item : list) {
				if (item instanceof ChatMessageDto dto) {
					history.add(dto);
				}
			}
			return history;
		}
		return List.of();
	}
}
