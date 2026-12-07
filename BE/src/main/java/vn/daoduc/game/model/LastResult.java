package vn.daoduc.game.model;

/** Kết quả câu vừa trả lời, để máy người chơi báo Đúng / Chưa đúng. */
public record LastResult(int seq, boolean correct, boolean timedOut, int gained) {
}
