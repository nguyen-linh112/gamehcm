package vn.daoduc.game.model;

import java.util.Map;

/** shuffle = false: giữ nguyên thứ tự A-D (vì lời giải thích nhắc tới chữ cái). */
public record Question(String id,
                       String text,
                       Map<String, String> options,
                       String correctKey,
                       String explanation,
                       String source,
                       boolean verify,
                       Boolean shuffle) {

    public boolean shufflable() {
        return shuffle == null || shuffle;
    }
}
