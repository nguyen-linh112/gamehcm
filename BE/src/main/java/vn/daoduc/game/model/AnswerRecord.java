package vn.daoduc.game.model;

/** chosenKey là khóa gốc trong questions.json; null nghĩa là hết giờ. */
public record AnswerRecord(Question question, String chosenKey, boolean correct) {
}
