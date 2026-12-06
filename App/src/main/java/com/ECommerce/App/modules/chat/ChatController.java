package com.ECommerce.App.modules.chat;

import com.ECommerce.App.modules.chat.dto.ChatHistoryResponse;
import com.ECommerce.App.modules.chat.dto.ChatRequest;
import com.ECommerce.App.modules.chat.dto.ChatResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

	private final ChatService chatService;

	public ChatController(ChatService chatService) {
		this.chatService = chatService;
	}

	@PostMapping
	public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request, HttpSession session) {
		return ResponseEntity.ok(chatService.chat(request, session));
	}

	@PostMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter streamChat(@Valid @RequestBody ChatRequest request, HttpSession session) {
		return chatService.streamChat(request, session);
	}

	@GetMapping("/history")
	public ResponseEntity<ChatHistoryResponse> getHistory(HttpSession session) {
		return ResponseEntity.ok(chatService.getHistory(session));
	}

	@DeleteMapping("/history")
	public ResponseEntity<Void> clearHistory(HttpSession session) {
		chatService.clearHistory(session);
		return ResponseEntity.noContent().build();
	}
}
