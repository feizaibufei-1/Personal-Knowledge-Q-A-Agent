package com.personal.knowledge.service;

import com.personal.knowledge.model.SearchResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
public class VectorStoreService {

    private final Map<String, List<Float>> embeddings = new ConcurrentHashMap<>();
    private final Map<String, String> documents = new ConcurrentHashMap<>();
    private final Map<String, Map<String, String>> metadatas = new ConcurrentHashMap<>();

    public void addDocument(String id, List<Float> embedding, String content, Map<String, String> metadata) {
        if (embedding != null) {
            embeddings.put(id, embedding);
        }
        documents.put(id, content);
        metadatas.put(id, metadata);
        log.info("添加文档: {}", id);
    }

    public void addDocuments(List<String> ids, List<List<Float>> embeddingsList,
                             List<String> contents, List<Map<String, String>> metadataList) {
        for (int i = 0; i < ids.size(); i++) {
            addDocument(ids.get(i), embeddingsList.get(i), contents.get(i), metadataList.get(i));
        }
    }

    public List<SearchResult> search(List<Float> queryEmbedding, int topK) {
        if (queryEmbedding != null && !embeddings.isEmpty()) {
            return vectorSearch(queryEmbedding, topK);
        }
        return new ArrayList<>();
    }

    public List<SearchResult> searchByKeywords(String query, int topK) {
        return searchByKeywords(query, null, topK);
    }

    public List<SearchResult> searchByKeywords(String query, String documentId, int topK) {
        String queryLower = query.toLowerCase();
        List<String> keywords = new ArrayList<>();
        
        keywords.add(queryLower);
        
        String[] words = queryLower.split("[\\s，。、！？,.!?]+");
        for (String word : words) {
            if (word.length() >= 2) {
                keywords.add(word);
            }
        }
        
        for (int i = 0; i < queryLower.length() - 1; i++) {
            String bigram = queryLower.substring(i, i + 2);
            if (!bigram.matches("[\\s，。、！？,.!?]+")) {
                keywords.add(bigram);
            }
        }
        
        log.info("搜索关键词: {}, 文档总数: {}", keywords, documents.size());
        if (documents.isEmpty()) {
            return new ArrayList<>();
        }

        return documents.entrySet().stream()
                .filter(entry -> {
                    if (documentId == null || documentId.isEmpty()) return true;
                    Map<String, String> meta = metadatas.get(entry.getKey());
                    return documentId.equals(meta.get("document_id"));
                })
                .map(entry -> {
                    String content = entry.getValue().toLowerCase();
                    double score = 0;
                    for (String keyword : keywords) {
                        if (content.contains(keyword)) {
                            score += 1.0;
                            int firstIndex = content.indexOf(keyword);
                            if (firstIndex < 100) {
                                score += 0.5;
                            }
                        }
                    }
                    if (score > 0) {
                        score = score / keywords.size();
                    }
                    Map<String, String> meta = metadatas.get(entry.getKey());
                    String fullContent = entry.getValue();
                    String truncatedContent = fullContent.length() > 300 ? fullContent.substring(0, 300) + "..." : fullContent;
                    return SearchResult.builder()
                            .content(truncatedContent)
                            .documentId(meta.getOrDefault("document_id", ""))
                            .documentName(meta.getOrDefault("document_name", ""))
                            .score(score)
                            .chunkIndex(Integer.parseInt(meta.getOrDefault("chunk_index", "0")))
                            .build();
                })
                .filter(r -> r.getScore() > 0)
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(topK)
                .collect(Collectors.toList());
    }

    private List<SearchResult> vectorSearch(List<Float> queryEmbedding, int topK) {
        return embeddings.entrySet().stream()
                .map(entry -> {
                    double similarity = cosineSimilarity(queryEmbedding, entry.getValue());
                    Map<String, String> meta = metadatas.get(entry.getKey());
                    return SearchResult.builder()
                            .content(documents.get(entry.getKey()))
                            .documentId(meta.getOrDefault("document_id", ""))
                            .documentName(meta.getOrDefault("document_name", ""))
                            .score(similarity)
                            .chunkIndex(Integer.parseInt(meta.getOrDefault("chunk_index", "0")))
                            .build();
                })
                .sorted((a, b) -> Double.compare(b.getScore(), a.getScore()))
                .limit(topK)
                .collect(Collectors.toList());
    }

    public void deleteByDocumentId(String documentId) {
        List<String> toRemove = metadatas.entrySet().stream()
                .filter(entry -> documentId.equals(entry.getValue().get("document_id")))
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        toRemove.forEach(id -> {
            embeddings.remove(id);
            documents.remove(id);
            metadatas.remove(id);
        });

        log.info("删除文档{}的{}个分块", documentId, toRemove.size());
    }

    public boolean hasEmbeddings() {
        return !embeddings.isEmpty();
    }

    public int size() {
        return documents.size();
    }

    private double cosineSimilarity(List<Float> a, List<Float> b) {
        if (a.size() != b.size()) return 0;
        double dotProduct = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.size(); i++) {
            dotProduct += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
