package com.personal.knowledge.controller;

import com.personal.knowledge.dto.DocumentResponse;
import com.personal.knowledge.service.DocumentService;
import com.personal.knowledge.service.VectorStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final VectorStoreService vectorStoreService;

    @GetMapping("/status")
    public ResponseEntity<?> getStatus() {
        java.util.Map<String, Object> status = new java.util.HashMap<>();
        status.put("documentCount", documentService.listDocuments().size());
        status.put("chunkCount", vectorStoreService.size());
        status.put("hasEmbeddings", vectorStoreService.hasEmbeddings());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/upload")
    public ResponseEntity<DocumentResponse> uploadDocument(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            String fileName = file.getOriginalFilename();
            String fileType = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();

            if (!java.util.Arrays.asList("md", "markdown", "pdf", "docx", "doc", "txt").contains(fileType)) {
                return ResponseEntity.badRequest().build();
            }

            DocumentResponse response = documentService.uploadDocument(file);
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            log.error("文档上传失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping
    public ResponseEntity<List<DocumentResponse>> listDocuments() {
        return ResponseEntity.ok(documentService.listDocuments());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String id) {
        try {
            documentService.deleteDocument(id);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (IOException e) {
            log.error("文档删除失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
