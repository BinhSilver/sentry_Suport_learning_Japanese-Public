package com.mycompany.sentry.dto;

public class AIRequest {
    private String message;
    private String jlptLevel; // N1, N2, N3, N4, N5
    private String language; // vi, en, ja

    public AIRequest() {}

    public AIRequest(String message, String jlptLevel) {
        this.message = message;
        this.jlptLevel = jlptLevel;
    }

    public AIRequest(String message, String jlptLevel, String language) {
        this.message = message;
        this.jlptLevel = jlptLevel;
        this.language = language;
    }

    // Getters and setters
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getJlptLevel() { return jlptLevel; }
    public void setJlptLevel(String jlptLevel) { this.jlptLevel = jlptLevel; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
}
