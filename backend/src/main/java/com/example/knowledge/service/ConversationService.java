package com.example.knowledge.service;

import com.example.knowledge.pojo.ConversationMessage;
import com.example.knowledge.pojo.ConversationSummary;
import com.example.knowledge.pojo.KnowledgeSource;
import com.fasterxml.jackson.core.JsonProcessingException;

import java.util.List;

public interface ConversationService {
    List<ConversationSummary> list();

    ConversationSummary create(String requestedTitle);

    /** 确认会话存在，否则返回 404。 */
    void requireConversation(long id);

    List<ConversationMessage> messages(long id);

    /** 返回供模型参考的近期消息。 */
    List<String> recentMessages(long id);

    /** 一次保存用户的问题、助手回复和引用资料。 */
    void saveTurn(long id, String question, String answer, List<KnowledgeSource> sources)
            throws JsonProcessingException;
}
