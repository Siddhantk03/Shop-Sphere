package com.ECommerce.App.modules.chat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ECommerce.App.common.exception.AiConfigurationException;
import com.ECommerce.App.common.exception.AiProviderException;
import com.ECommerce.App.modules.chat.dto.ChatMessageDto;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class GeminiService implements AiChatGateway {

	private static final Logger log = LoggerFactory.getLogger(GeminiService.class);

	private final ObjectMapper objectMapper;
	private final HttpClient httpClient;
	private final String apiKey;
	private final String model;
	private final String baseUrl;
	private final String systemPrompt;
	private final Duration requestTimeout;

	public GeminiService(
			ObjectMapper objectMapper,
			@Value("${app.ai.gemini.api-key:}") String apiKey,
			@Value("${app.ai.gemini.model:gemini-2.5-flash}") String model,
			@Value("${app.ai.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
			@Value("${app.ai.gemini.timeout-seconds:30}") long timeoutSeconds,
			@Value("${app.ai.chat.system-prompt:You are ShopSphere AI, a helpful shopping and technical assistant for ShopSphere.}") String systemPrompt) {
		this.objectMapper = objectMapper;
		this.apiKey = apiKey == null ? "" : apiKey.trim();
		this.model = model == null || model.isBlank() ? "gemini-2.5-flash" : model.trim();
		this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
		this.systemPrompt = systemPrompt;
		this.requestTimeout = Duration.ofSeconds(Math.max(5L, timeoutSeconds));
		this.httpClient = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(10))
				.build();
	}

	@Override
	public String generateReply(List<ChatMessageDto> conversationMessages) {
		if (apiKey.isBlank()) {
			throw new AiConfigurationException(
					"Google Gemini API key is not configured. Set the GEMINI_API_KEY environment variable and restart the backend.");
		}
		try {
			String payload = objectMapper.writeValueAsString(buildGenerateContentPayload(conversationMessages));
			HttpResponse<String> response = sendGenerateContent(model, payload);

			if (response.statusCode() == 404 && !"gemini-3.5-flash-lite".equalsIgnoreCase(model)) {
				log.warn("Gemini model {} returned HTTP 404; falling back to gemini-3.5-flash-lite", model);
				response = sendGenerateContent("gemini-3.5-flash-lite", payload);
			}

			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				String errorDetail = extractErrorMessage(response.body());
				log.error("Gemini API failed with HTTP {}: {}", response.statusCode(), response.body());
				if (response.statusCode() == 400 || response.statusCode() == 401 || response.statusCode() == 403) {
					throw new AiProviderException(errorDetail.isBlank()
							? "Gemini API rejected the request (HTTP " + response.statusCode() + "). Check your API key."
							: "Gemini API error (" + response.statusCode() + "): " + errorDetail);
				}
				throw new AiProviderException(errorDetail.isBlank()
						? "Gemini AI returned HTTP " + response.statusCode() + ". Please try again."
						: "Gemini AI error (" + response.statusCode() + "): " + errorDetail);
			}

			String text = extractCandidateText(response.body());
			if (text.isBlank()) {
				throw new AiProviderException("Gemini AI returned an empty response.");
			}
			return text;
		} catch (AiConfigurationException | AiProviderException ex) {
			throw ex;
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new AiProviderException("Gemini AI request was interrupted.", ex);
		} catch (Exception ex) {
			log.error("Failed to call Google Gemini API: {}", ex.getMessage(), ex);
			throw new AiProviderException("Unable to reach Gemini AI right now.", ex);
		}
	}

	@Override
	public void streamReply(
			List<ChatMessageDto> conversationMessages,
			Consumer<String> onDelta,
			Consumer<String> onComplete,
			Consumer<Throwable> onError) {
		try {
			String reply = generateReply(conversationMessages);
			onDelta.accept(reply);
			onComplete.accept(reply);
		} catch (Throwable ex) {
			onError.accept(ex);
		}
	}

	private HttpResponse<String> sendGenerateContent(String targetModel, String payload) throws Exception {
		String endpoint = String.format("%s/models/%s:generateContent", baseUrl, targetModel);
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(endpoint))
				.timeout(requestTimeout)
				.header("x-goog-api-key", apiKey)
				.header("Content-Type", "application/json")
				.header("Accept", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
				.build();
		return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	private Map<String, Object> buildGenerateContentPayload(List<ChatMessageDto> conversationMessages) {
		List<Map<String, Object>> contents = new ArrayList<>();
		for (ChatMessageDto message : conversationMessages) {
			String geminiRole = "assistant".equalsIgnoreCase(message.role()) ? "model" : "user";
			contents.add(Map.of(
					"role", geminiRole,
					"parts", List.of(Map.of("text", message.content()))));
		}

		Map<String, Object> payload = new LinkedHashMap<>();
		if (systemPrompt != null && !systemPrompt.isBlank()) {
			payload.put("system_instruction", Map.of(
					"parts", List.of(Map.of("text", systemPrompt))));
		}
		payload.put("contents", contents);
		payload.put("generationConfig", Map.of(
				"temperature", 0.7,
				"maxOutputTokens", 1024));
		return payload;
	}

	private String extractCandidateText(String body) throws Exception {
		JsonNode root = objectMapper.readTree(body);
		JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
		if (!parts.isArray() || parts.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		for (JsonNode part : parts) {
			String partText = part.path("text").asText("");
			if (!partText.isEmpty()) {
				sb.append(partText);
			}
		}
		return sb.toString().trim();
	}

	private String extractErrorMessage(String body) {
		if (body == null || body.isBlank()) {
			return "";
		}
		try {
			JsonNode root = objectMapper.readTree(body);
			return root.path("error").path("message").asText("");
		} catch (Exception ignored) {
			return "";
		}
	}
}
