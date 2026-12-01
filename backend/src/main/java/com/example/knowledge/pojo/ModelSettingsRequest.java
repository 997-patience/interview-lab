package com.example.knowledge.pojo;

public record ModelSettingsRequest(String baseUrl, String model, String apiKey, boolean enabled) {
    @Override
    public String toString() {
        return "ModelSettingsRequest[enabled=" + enabled + "]";
    }
}
