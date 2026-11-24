package com.example.knowledge;

import org.junit.jupiter.api.Test;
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
        mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"HashMap 是否线程安全\",\"searchQuery\":\"HashMap\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("ai"))
                .andExpect(jsonPath("$.answer").value("模拟点评：HashMap 非线程安全。[1]"))
                .andExpect(jsonPath("$.sources[0].documentName").value("java.md"));
        verify(model).call(any(Prompt.class));
    }
}
