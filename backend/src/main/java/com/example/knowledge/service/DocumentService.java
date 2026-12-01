package com.example.knowledge.service;

import com.example.knowledge.cache.KnowledgeSearchCache;
import com.example.knowledge.mapper.DocumentMapper;
import com.example.knowledge.pojo.DocumentSummary;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class DocumentService {
    private final DocumentMapper documents;
    private final KnowledgeSearchCache cache;

    public DocumentService(DocumentMapper documents, KnowledgeSearchCache cache) {
        this.documents = documents;
        this.cache = cache;
    }

    public List<DocumentSummary> list() {
        return documents.findAll();
    }

    @Transactional
    public DocumentSummary upload(String originalName, long size, byte[] bytes) {
        String name = Objects.toString(originalName, "document.txt").replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        String lowercaseName = name.toLowerCase(Locale.ROOT);
        if (name.length() > 255 || !(lowercaseName.endsWith(".txt") || lowercaseName.endsWith(".md"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅支持 UTF-8 编码的 .txt 和 .md 文件");
        }
        if (size == 0 || size > 2_000_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "文件为空或超过 2 MB");
        }

        String content;
        try {
            content = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString().trim();
        } catch (CharacterCodingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "文件不是有效的 UTF-8 文本");
        }
        if (content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "文件没有文本内容");
        }

        var segments = DocumentSplitters.recursive(500, 80).split(Document.from(content));
        long id = documents.insert(name, size);
        for (int i = 0; i < segments.size(); i++) {
            documents.insertChunk(id, i + 1, segments.get(i).text());
        }
        cache.invalidateAfterCommit();
        return documents.findById(id);
    }

    @Transactional
    public void delete(long id) {
        if (!documents.delete(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "资料不存在");
        }
        cache.invalidateAfterCommit();
    }
}
