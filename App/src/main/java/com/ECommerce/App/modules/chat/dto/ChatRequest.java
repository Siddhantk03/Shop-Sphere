package com.ECommerce.App.modules.chat.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ChatRequest(
		@NotEmpty(message = "At least one message is required")
		@Size(max = 40, message = "Conversation batch cannot exceed 40 messages")
		List<@Valid ChatMessageDto> messages) {
}
