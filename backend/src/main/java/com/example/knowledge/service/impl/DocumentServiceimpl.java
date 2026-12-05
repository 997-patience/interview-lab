package com.example.knowledge.service.impl;

import com.example.knowledge.cache.KnowledgeSearchCache;
import com.example.knowledge.mapper.DocumentMapper;
import com.example.knowledge.pojo.DocumentEntry;
import com.example.knowledge.pojo.DocumentSummary;
import com.example.knowledge.service.DocumentService;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import org.springframework.beans.factory.annotation.Autowired;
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
public class DocumentServiceimpl implements DocumentService {
    @Autowired
    private DocumentMapper documentMapper;

    @Autowired
    private KnowledgeSearchCache knowledgeSearchCache;

    @Override
    public List<DocumentSummary> list() {
        return documentMapper.findAll();
    }

    @Override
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
        DocumentEntry document = new DocumentEntry(name, size);
        documentMapper.insert(document);
        long id = Objects.requireNonNull(document.getId());
        for (int i = 0; i < segments.size(); i++) {
            documentMapper.insertChunk(id, i + 1, segments.get(i).text());
        }
        knowledgeSearchCache.invalidateAfterCommit();
        return documentMapper.findById(id);
    }

    @Override
    @Transactional
    public void delete(long id) {
        if (!documentMapper.delete(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "资料不存在");
        }
        knowledgeSearchCache.invalidateAfterCommit();
    }
}
