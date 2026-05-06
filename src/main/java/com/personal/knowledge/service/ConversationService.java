package com.personal.knowledge.service;

import com.personal.knowledge.model.ChatMessage;
import com.personal.knowledge.model.Conversation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class ConversationService {

    private final Map<String, Conversation> conversations = new ConcurrentHashMap<>();

    public Conversation createConversation(String title) {
        Conversation conversation = Conversation.create(title);
        conversation.setMessages(new ArrayList<>());
        conversations.put(conversation.getId(), conversation);
        log.info("创建新对话: {}", conversation.getId());
        return conversation;
    }

    public Conversation getConversation(String conversationId) {
        return conversations.get(conversationId);
    }

    public List<Conversation> listConversations() {
        return new ArrayList<>(conversations.values());
    }

    public void addMessage(String conversationId, ChatMessage message) {
        Conversation conversation = conversations.get(conversationId);
        if (conversation != null) {
            conversation.getMessages().add(message);
        }
    }

    public List<ChatMessage> getRecentMessages(String conversationId, int limit) {
        Conversation conversation = conversations.get(conversationId);
        if (conversation == null) {
            return new ArrayList<>();
        }

        List<ChatMessage> messages = conversation.getMessages();
        int start = Math.max(0, messages.size() - limit);
        return new ArrayList<>(messages.subList(start, messages.size()));
    }

    public void deleteConversation(String conversationId) {
        conversations.remove(conversationId);
        log.info("删除对话: {}", conversationId);
    }
}
