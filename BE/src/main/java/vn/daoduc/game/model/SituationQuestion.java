package vn.daoduc.game.model;

import java.util.List;

/** Câu tình huống đọc từ situations.json. grade: BEST, MINOR, MEDIUM, SEVERE (client không được thấy). */
public record SituationQuestion(String id, int chapter, String text, List<Option> options,
                                String explanation, boolean verify) {

    public record Option(String key, String text, Grade grade) {
    }

    public enum Grade {
        BEST, MINOR, MEDIUM, SEVERE
    }
}
