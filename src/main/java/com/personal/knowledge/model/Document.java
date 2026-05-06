package com.personal.knowledge.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Document {
    private String id;
    private String fileName;
    private String fileType;
    private String content;
    private List<String> chunks;
    private LocalDateTime uploadTime;
    private long fileSize;

    public static Document create(String fileName, String fileType, String content, long fileSize) {
        return Document.builder()
                .id(UUID.randomUUID().toString())
                .fileName(fileName)
                .fileType(fileType)
                .content(content)
                .uploadTime(LocalDateTime.now())
                .fileSize(fileSize)
                .build();
    }
}
