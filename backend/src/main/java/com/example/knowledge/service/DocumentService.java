package com.example.knowledge.service;

import com.example.knowledge.pojo.DocumentSummary;

import java.util.List;

public interface DocumentService {
    List<DocumentSummary> list();

    /** 校验上传的文本，并将资料和片段一起保存。 */
    DocumentSummary upload(String originalName, long size, byte[] bytes);

    void delete(long id);
}
