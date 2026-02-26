package com.mycompany.sentry.dto;

public class AIContentRequest {
    private String text;
    private String type; // "grammar", "kanji", "vocabulary"
    private String level; // "N1", "N2", "N3", "N4", "N5", "all"
    private String textbookLesson; // e.g., "Minna no Nihongo bài 1"
    private String inputMode; // "text" or "textbook"
    private String language; // "en" or "vi"

    public AIContentRequest() {}

    public AIContentRequest(String text, String type, String level) {
        this.text = text;
        this.type = type;
        this.level = level;
    }

    public AIContentRequest(String text, String type, String level, String textbookLesson) {
        this.text = text;
        this.type = type;
        this.level = level;
        this.textbookLesson = textbookLesson;
    }

    // Getters and setters
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getTextbookLesson() { return textbookLesson; }
    public void setTextbookLesson(String textbookLesson) { this.textbookLesson = textbookLesson; }

    public String getInputMode() { return inputMode; }
    public void setInputMode(String inputMode) { this.inputMode = inputMode; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
}
