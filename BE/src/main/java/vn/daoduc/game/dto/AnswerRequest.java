package vn.daoduc.game.dto;

/** seq là số thứ tự câu đang hiện, để bấm trễ không bị tính nhầm sang câu sau. */
public record AnswerRequest(int seq, String key) {
}
