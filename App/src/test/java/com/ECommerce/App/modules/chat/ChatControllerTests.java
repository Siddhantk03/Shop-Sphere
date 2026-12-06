package com.ECommerce.App.modules.chat;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AiChatGateway aiChatGateway;

	@Test
	void chatReturnsReplyAndPersistsSessionHistory() throws Exception {
		when(aiChatGateway.generateReply(anyList())).thenReturn("Hello from ShopSphere AI!");

		MockHttpSession session = new MockHttpSession();

		mockMvc.perform(post("/api/chat")
				.session(session)
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"messages":[{"role":"user","content":"Hello"}]}
					"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reply").value("Hello from ShopSphere AI!"));

		mockMvc.perform(get("/api/chat/history").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.messages.length()").value(2))
				.andExpect(jsonPath("$.messages[0].role").value("user"))
				.andExpect(jsonPath("$.messages[0].content").value("Hello"))
				.andExpect(jsonPath("$.messages[1].role").value("assistant"))
				.andExpect(jsonPath("$.messages[1].content").value("Hello from ShopSphere AI!"));

		mockMvc.perform(delete("/api/chat/history").session(session).with(csrf()))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/chat/history").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.messages.length()").value(0));
	}

	@Test
	void chatRejectsEmptyMessages() throws Exception {
		mockMvc.perform(post("/api/chat")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"messages":[]}
					"""))
				.andExpect(status().isBadRequest());
	}
}
