package com.personal.knowledge.service;

import com.personal.knowledge.config.DocumentConfig;
import com.personal.knowledge.dto.DocumentResponse;
import com.personal.knowledge.model.Document;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentParserService parserService;
    private final TextChunkService chunkService;
    private final VectorizationService vectorizationService;
    private final VectorStoreService vectorStoreService;
    private final DocumentConfig documentConfig;

    private final Map<String, Document> documentStore = new ConcurrentHashMap<>();

    public DocumentResponse uploadDocument(MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename();
        String fileType = parserService.getFileExtension(fileName);

        Path uploadDir = Paths.get(documentConfig.getUploadDir());
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        File tempFile = uploadDir.resolve(UUID.randomUUID() + "." + fileType).toFile();
        file.transferTo(tempFile);

        try {
            String content = parserService.parseFile(tempFile, fileType);
            Document document = Document.create(fileName, fileType, content, file.getSize());

            List<String> chunks = chunkService.chunkText(content);
            document.setChunks(chunks);

            List<String> ids = new ArrayList<>();
            List<List<Float>> embeddings = new ArrayList<>();
            List<String> documents = new ArrayList<>();
            List<Map<String, String>> metadatas = new ArrayList<>();

            boolean embeddingEnabled = true;
            for (int i = 0; i < chunks.size(); i++) {
                String chunkId = document.getId() + "_chunk_" + i;
                ids.add(chunkId);
                documents.add(chunks.get(i));

                Map<String, String> metadata = new HashMap<>();
                metadata.put("document_id", document.getId());
                metadata.put("document_name", fileName);
                metadata.put("chunk_index", String.valueOf(i));
                metadata.put("file_type", fileType);
                metadatas.add(metadata);

                if (embeddingEnabled) {
                    try {
                        List<Float> embedding = vectorizationService.getEmbedding(chunks.get(i));
                        embeddings.add(embedding);
                    } catch (Exception e) {
                        log.warn("Embedding API调用失败，切换到关键词搜索模式: {}", e.getMessage());
                        embeddingEnabled = false;
                        embeddings.add(null);
                    }
                } else {
                    embeddings.add(null);
                }
            }

            vectorStoreService.addDocuments(ids, embeddings, documents, metadatas);
            documentStore.put(document.getId(), document);

            log.info("文档上传成功: {}, 分块数: {}, 向量化: {}", fileName, chunks.size(), embeddingEnabled ? "是" : "否");

            return DocumentResponse.builder()
                    .id(document.getId())
                    .fileName(document.getFileName())
                    .fileType(document.getFileType())
                    .fileSize(document.getFileSize())
                    .uploadTime(document.getUploadTime())
                    .chunkCount(chunks.size())
                    .build();
        } finally {
            Files.deleteIfExists(tempFile.toPath());
        }
    }

    public List<DocumentResponse> listDocuments() {
        return documentStore.values().stream()
                .map(doc -> DocumentResponse.builder()
                        .id(doc.getId())
                        .fileName(doc.getFileName())
                        .fileType(doc.getFileType())
                        .fileSize(doc.getFileSize())
                        .uploadTime(doc.getUploadTime())
                        .chunkCount(doc.getChunks() != null ? doc.getChunks().size() : 0)
                        .build())
                .collect(Collectors.toList());
    }

    public void deleteDocument(String documentId) throws IOException {
        Document document = documentStore.get(documentId);
        if (document == null) {
            throw new IllegalArgumentException("文档不存在: " + documentId);
        }

        vectorStoreService.deleteByDocumentId(documentId);
        documentStore.remove(documentId);

        log.info("文档删除成功: {}", document.getFileName());
    }

    public Document getDocument(String documentId) {
        return documentStore.get(documentId);
    }
}
