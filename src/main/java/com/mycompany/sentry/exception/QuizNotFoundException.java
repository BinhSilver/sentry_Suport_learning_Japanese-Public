package com.mycompany.sentry.exception;

import static com.mycompany.sentry.constant.AppConstants.MSG_QUIZ_NOT_FOUND;

public class QuizNotFoundException extends RuntimeException {
    private final Integer quizId;
    
    public QuizNotFoundException(Integer quizId) {
        super(String.format(MSG_QUIZ_NOT_FOUND, quizId));
        this.quizId = quizId;
    }
    
    public Integer getQuizId() {
        return quizId;
    }
}

