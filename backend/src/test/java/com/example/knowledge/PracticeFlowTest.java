package com.example.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:practice;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "app.redis-enabled=false",
        "spring.ai.model.chat=none",
        "app.model-settings-path=${java.io.tmpdir}/interview-tests/${random.uuid}.json"
})
@AutoConfigureMockMvc
class PracticeFlowTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void uploadAskReviewDelete() throws Exception {
        var file = new MockMultipartFile("file", "java.md", "text/markdown",
                "HashMap 通过数组和链表组织数据。HashMap 不是线程安全的。".getBytes(StandardCharsets.UTF_8));
        JsonNode document = json.readTree(mvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chunks").value(1))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        JsonNode conversation = json.readTree(mvc.perform(post("/api/conversations")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        long id = conversation.get("id").asLong();
        assertThat(document.path("createdAt").asText()).endsWith("Z");
        assertThat(conversation.path("createdAt").asText()).endsWith("Z");
        mvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(document.get("id").asInt()))
                .andExpect(jsonPath("$[0].createdAt").value(document.get("createdAt").asText()));
        mvc.perform(get("/api/conversations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(conversation.get("id").asInt()))
                .andExpect(jsonPath("$[0].createdAt").value(conversation.get("createdAt").asText()));
        mvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents").value(1))
                .andExpect(jsonPath("$.chunks").value(1))
                .andExpect(jsonPath("$.conversations").value(1))
                .andExpect(jsonPath("$.messages").value(0));
        String question = json.writeValueAsString(java.util.Map.of(
                "conversationId", id, "question", "HashMap 是否线程安全？我的回答是安全的，请点评"));
        JsonNode answer = json.readTree(mvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON).content(question))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("demo"))
                .andExpect(jsonPath("$.sources[0].documentName").value("java.md"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(answer.get("answer").asText()).contains("不是对你回答的智能评价");
        mvc.perform(get("/api/conversations/{id}/messages", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].role").value("user"))
                .andExpect(jsonPath("$[1].role").value("assistant"))
                .andExpect(jsonPath("$[1].sources[0].documentId").value(document.get("id").asInt()))
                .andExpect(jsonPath("$[1].sources[0].chunk").value(1));
        mvc.perform(delete("/api/documents/{id}", document.get("id").asLong()))
                .andExpect(status().isOk());
        mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content(question))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources.length()").value(0));
        mvc.perform(multipart("/api/documents")
                        .file(new MockMultipartFile("file", "bad.pdf", "application/pdf", new byte[]{1})))
                .andExpect(status().isBadRequest());
    }
}
