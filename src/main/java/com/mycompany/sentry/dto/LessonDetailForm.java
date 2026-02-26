package com.mycompany.sentry.dto;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

/**
 * Form để tạo lesson với đầy đủ thông tin: Grammar, Kanji, Vocabulary, Video
 */
@Data
public class LessonDetailForm {
    // Thông tin lesson cơ bản
    private String title;
    private String description;
    private Boolean isHidden = false;
    
    // Video bài giảng
    private String videoUrl;
    
    // Danh sách Grammar
    private List<GrammarForm> grammars = new ArrayList<>();
    
    // Danh sách Kanji
    private List<KanjiForm> kanjis = new ArrayList<>();
    
    // Danh sách Vocabulary
    private List<VocabularyForm> vocabularies = new ArrayList<>();
}

