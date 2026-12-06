package com.ECommerce.App.modules.chat;

import com.ECommerce.App.modules.chat.dto.ChatMessageDto;
import java.util.List;
import java.util.function.Consumer;

public interface AiChatGateway {

	String generateReply(List<ChatMessageDto> conversationMessages);

	void streamReply(
			List<ChatMessageDto> conversationMessages,
			Consumer<String> onDelta,
			Consumer<String> onComplete,
			Consumer<Throwable> onError);
}
