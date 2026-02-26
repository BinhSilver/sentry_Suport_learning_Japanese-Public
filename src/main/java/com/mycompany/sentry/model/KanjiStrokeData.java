package com.mycompany.sentry.model;

import java.util.List;

/**
 * Simple holder for stroke data parsed from KanjiVG.
 */
public class KanjiStrokeData {
    private final String codepoint;
    private final List<String> strokes;
    private final Integer strokeCount;
    private final String radical;

    public KanjiStrokeData(String codepoint, List<String> strokes, Integer strokeCount, String radical) {
        this.codepoint = codepoint;
        this.strokes = strokes;
        this.strokeCount = strokeCount;
        this.radical = radical;
    }

    public String getCodepoint() {
        return codepoint;
    }

    public List<String> getStrokes() {
        return strokes;
    }

    public Integer getStrokeCount() {
        return strokeCount;
    }

    public String getRadical() {
        return radical;
    }
}

