package com.personal.knowledge.controller;

import com.personal.knowledge.dto.ChatRequest;
import com.personal.knowledge.dto.ChatResponse;
import com.personal.knowledge.model.ChatMessage;
import com.personal.knowledge.model.Conversation;
import com.personal.knowledge.model.SearchResult;
import com.personal.knowledge.service.ConversationService;
import com.personal.knowledge.service.RagService;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final RagService ragService;
    private final ConversationService conversationService;

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        try {
            String conversationId = request.getConversationId();
            Conversation conversation;

            if (conversationId == null || conversationId.isEmpty()) {
                String title = request.getQuestion().substring(0, Math.min(50, request.getQuestion().length()));
                conversation = conversationService.createConversation(title);
                conversationId = conversation.getId();
            } else {
                conversation = conversationService.getConversation(conversationId);
                if (conversation == null) {
                    return ResponseEntity.badRequest().build();
                }
            }

            conversationService.addMessage(conversationId, ChatMessage.user(request.getQuestion()));

            List<SearchResult> searchResults;
            if (request.getDocumentId() != null && !request.getDocumentId().isEmpty()) {
                searchResults = ragService.searchByDocument(request.getQuestion(), request.getDocumentId(), 5);
            } else {
                searchResults = ragService.searchRelevantDocuments(request.getQuestion(), 5);
            }

            List<ChatMessage> history = conversationService.getRecentMessages(conversationId, 10);

            String answer;
            try {
                answer = ragService.generateAnswer(request.getQuestion(), searchResults, history);
            } catch (Exception aiError) {
                log.error("AI API调用失败", aiError);
                answer = "抱歉，AI服务暂时不可用。已找到以下相关资料供参考：\n\n";
                if (searchResults.isEmpty()) {
                    answer += "（未找到相关资料）";
                } else {
                    for (SearchResult r : searchResults) {
                        answer += "📄 " + r.getDocumentName() + "\n" + r.getContent().substring(0, Math.min(100, r.getContent().length())) + "...\n\n";
                    }
                }
            }

            conversationService.addMessage(conversationId, ChatMessage.assistant(answer));

            return ResponseEntity.ok(ChatResponse.builder()
                    .answer(answer)
                    .conversationId(conversationId)
                    .sources(searchResults)
                    .build());
        } catch (Exception e) {
            log.error("问答处理失败", e);
            String errorMsg = "抱歉，处理您的问题时出错了：" + e.getMessage();
            return ResponseEntity.ok(ChatResponse.builder()
                    .answer(errorMsg)
                    .conversationId(request.getConversationId())
                    .sources(new ArrayList<>())
                    .build());
        }
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<Conversation>> listConversations() {
        return ResponseEntity.ok(conversationService.listConversations());
    }

    @GetMapping("/conversations/{id}")
    public ResponseEntity<Conversation> getConversation(@PathVariable String id) {
        Conversation conversation = conversationService.getConversation(id);
        if (conversation == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(conversation);
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> deleteConversation(@PathVariable String id) {
        conversationService.deleteConversation(id);
        return ResponseEntity.ok().build();
    }
}
