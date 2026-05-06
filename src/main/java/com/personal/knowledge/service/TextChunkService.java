package com.personal.knowledge.service;

import com.personal.knowledge.config.DocumentConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TextChunkService {

    private final DocumentConfig documentConfig;

    public List<String> chunkText(String text) {
        if (text == null || text.isEmpty()) {
            return new ArrayList<>();
        }

        int chunkSize = documentConfig.getChunkSize();
        int overlap = documentConfig.getChunkOverlap();

        List<String> chunks = new ArrayList<>();
        String[] sentences = text.split("(?<=[。！？.!?\\n])");
        StringBuilder currentChunk = new StringBuilder();

        for (String sentence : sentences) {
            if (currentChunk.length() + sentence.length() > chunkSize && currentChunk.length() > 0) {
                chunks.add(currentChunk.toString().trim());
                String currentText = currentChunk.toString();
                int overlapStart = Math.max(0, currentText.length() - overlap);
                currentChunk = new StringBuilder(currentText.substring(overlapStart));
            }
            currentChunk.append(sentence);
        }

        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString().trim());
        }

        log.info("文本分块完成: 总长度={}, 分块数={}", text.length(), chunks.size());
        return chunks;
    }
}
