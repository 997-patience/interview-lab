package com.example.knowledge;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:modelmock;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "app.redis-enabled=false",
        "spring.ai.model.chat=none",
        "app.model-settings-path=${java.io.tmpdir}/interview-tests/${random.uuid}.json"
})
@AutoConfigureMockMvc
class ModelFlowTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    ChatModel model;

    @Test
    void usesRetrievedMaterialWhenModelAvailable() throws Exception {
        when(model.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("模拟点评：HashMap 非线程安全。[1]")))));
        var file = new MockMultipartFile("file", "java.md", "text/markdown",
                "HashMap 非线程安全。".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/documents").file(file)).andExpect(status().isOk());
        var firstTurn = mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"HashMap 是否线程安全\",\"searchQuery\":\"HashMap\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("ai"))
                .andExpect(jsonPath("$.answer").value("模拟点评：HashMap 非线程安全。[1]"))
                .andExpect(jsonPath("$.sources[0].documentName").value("java.md"))
                .andReturn();
        long conversationId = JsonPath.parse(firstTurn.getResponse().getContentAsString())
                .read("$.conversationId", Long.class);

        mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"conversationId":%d,"question":"如何保护 HashMap？","searchQuery":"HashMap"}
                                """.formatted(conversationId)))
                .andExpect(status().isOk());

        var prompts = ArgumentCaptor.forClass(Prompt.class);
        verify(model, times(2)).call(prompts.capture());
        assertThat(prompts.getValue().getUserMessage().getText())
                .contains("[1] HashMap 非线程安全。", "user: HashMap 是否线程安全",
                        "assistant: 模拟点评：HashMap 非线程安全。[1]", "本次练习：如何保护 HashMap？");
    }
}
