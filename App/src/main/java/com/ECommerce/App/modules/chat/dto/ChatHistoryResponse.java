package com.ECommerce.App.modules.chat.dto;

import java.util.List;

public record ChatHistoryResponse(List<ChatMessageDto> messages) {
}
