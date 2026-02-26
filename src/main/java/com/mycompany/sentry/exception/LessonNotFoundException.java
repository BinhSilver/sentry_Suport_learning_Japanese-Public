package com.mycompany.sentry.exception;

import static com.mycompany.sentry.constant.AppConstants.MSG_LESSON_NOT_FOUND;

public class LessonNotFoundException extends RuntimeException {
    private final Integer lessonId;
    
    public LessonNotFoundException(Integer lessonId) {
        super(String.format(MSG_LESSON_NOT_FOUND, lessonId));
        this.lessonId = lessonId;
    }
    
    public Integer getLessonId() {
        return lessonId;
    }
}

