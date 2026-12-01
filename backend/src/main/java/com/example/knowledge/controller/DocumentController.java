package com.example.knowledge.controller;

import com.example.knowledge.pojo.DocumentSummary;
import com.example.knowledge.service.DocumentService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final DocumentService documents;

    public DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @GetMapping
    public List<DocumentSummary> list() {
        return documents.list();
    }

    @PostMapping
    public DocumentSummary upload(@RequestParam("file") MultipartFile file) throws IOException {
        return documents.upload(file.getOriginalFilename(), file.getSize(), file.getBytes());
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> delete(@PathVariable long id) {
        documents.delete(id);
        return Map.of("deleted", true);
    }
}
