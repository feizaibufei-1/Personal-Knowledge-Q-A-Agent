package com.personal.knowledge.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.text.TextContentRenderer;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.stream.Collectors;

@Service
public class DocumentParserService {

    private final Parser markdownParser;
    private final TextContentRenderer markdownRenderer;

    public DocumentParserService() {
        this.markdownParser = Parser.builder().build();
        this.markdownRenderer = TextContentRenderer.builder().build();
    }

    public String parseFile(File file, String fileType) throws IOException {
        switch (fileType.toLowerCase()) {
            case "md":
            case "markdown":
                return parseMarkdown(file);
            case "pdf":
                return parsePdf(file);
            case "docx":
            case "doc":
                return parseWord(file);
            case "txt":
                return parseText(file);
            default:
                throw new UnsupportedOperationException("不支持的文件类型: " + fileType);
        }
    }

    private String parseMarkdown(File file) throws IOException {
        String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        org.commonmark.node.Document document = (org.commonmark.node.Document) markdownParser.parse(content);
        return markdownRenderer.render(document);
    }

    private String parsePdf(File file) throws IOException {
        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String parseWord(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(fis)) {
            return document.getParagraphs().stream()
                    .map(XWPFParagraph::getText)
                    .filter(text -> !text.isEmpty())
                    .collect(Collectors.joining("\n"));
        }
    }

    private String parseText(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    public String getFileExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }
        return fileName.substring(lastDotIndex + 1).toLowerCase();
    }
}
