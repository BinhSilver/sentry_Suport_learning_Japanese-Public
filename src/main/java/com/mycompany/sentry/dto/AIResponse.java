package com.mycompany.sentry.dto;

public class AIResponse {
    private Object response;
    private boolean success;
    private String error;

    public AIResponse() {}

    public AIResponse(Object response, boolean success, String error) {
        this.response = response;
        this.success = success;
        this.error = error;
    }

    // Getters and setters
    public Object getResponse() { return response; }
    public void setResponse(Object response) { this.response = response; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
