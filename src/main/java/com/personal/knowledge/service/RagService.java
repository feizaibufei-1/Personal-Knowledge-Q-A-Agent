package com.personal.knowledge.service;

import com.personal.knowledge.model.ChatMessage;
import com.personal.knowledge.model.SearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private final VectorStoreService vectorStoreService;
    private final VectorizationService vectorizationService;
    private final AiService aiService;

    private static final String SYSTEM_PROMPT = "你是个人学习助手。基于参考资料回答问题，标注来源文档名称。无相关信息时告知用户。";

    private static final String RAG_PROMPT_TEMPLATE = "参考资料：\n%s\n\n问题：%s\n\n请基于资料回答并标注来源。";

    public List<SearchResult> searchRelevantDocuments(String question, int topK) {
        if (vectorizationService.isApiAvailable() && vectorStoreService.hasEmbeddings()) {
            try {
                List<Float> questionEmbedding = vectorizationService.getEmbedding(question);
                return vectorStoreService.search(questionEmbedding, topK);
            } catch (Exception e) {
                log.warn("向量搜索失败，使用关键词搜索: {}", e.getMessage());
            }
        }
        return vectorStoreService.searchByKeywords(question, topK);
    }

    public List<SearchResult> searchByDocument(String question, String documentId, int topK) {
        return vectorStoreService.searchByKeywords(question, documentId, topK);
    }

    public String generateAnswer(String question, List<SearchResult> searchResults,
                                  List<ChatMessage> conversationHistory) throws IOException {
        String references;
        if (searchResults.isEmpty()) {
            references = "（未找到相关资料）";
        } else {
            references = searchResults.stream()
                    .limit(3)
                    .map(r -> String.format("【%s】\n%s", r.getDocumentName(), r.getContent()))
                    .collect(Collectors.joining("\n\n"));
        }

        String ragPrompt = String.format(RAG_PROMPT_TEMPLATE, references, question);

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(SYSTEM_PROMPT));

        if (conversationHistory != null && !conversationHistory.isEmpty()) {
            int start = Math.max(0, conversationHistory.size() - 4);
            messages.addAll(conversationHistory.subList(start, conversationHistory.size()));
        }

        messages.add(ChatMessage.user(ragPrompt));

        return aiService.chat(messages);
    }
}
