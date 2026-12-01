package com.example.knowledge.pojo;

public record DocumentSummary(long id, String name, long size, int chunks, String createdAt) {
}
