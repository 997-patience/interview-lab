package com.example.knowledge.service;

import com.example.knowledge.pojo.KnowledgeSource;

import java.util.List;

public interface KnowledgeSearchService {
    /** 按检索词匹配相关资料片段。 */
    List<KnowledgeSource> search(String question);
}
