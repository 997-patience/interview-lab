package com.example.knowledge.service;

import com.example.knowledge.pojo.ModelSettingsView;
import org.springframework.ai.chat.model.ChatModel;

public interface ModelSettingsService {
    /** 返回当前配置的聊天模型，摘录模式下可能为空。 */
    ChatModel currentModel();

    ModelSettingsView view();

    ModelSettingsView save(String baseUrl, String model, String apiKey, boolean enabled);

    ModelSettingsView clear();
}
