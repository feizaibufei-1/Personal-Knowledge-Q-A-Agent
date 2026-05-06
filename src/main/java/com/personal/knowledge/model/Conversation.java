package com.personal.knowledge.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversation {
    private String id;
    private List<ChatMessage> messages;
    private String title;

    public static Conversation create(String title) {
        return Conversation.builder()
                .id(UUID.randomUUID().toString())
                .title(title)
                .build();
    }
}
