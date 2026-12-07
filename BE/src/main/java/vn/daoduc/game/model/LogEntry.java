package vn.daoduc.game.model;

/** Một dòng lịch sử của người chơi. Có Đức nên chỉ được gửi đi ở màn kết. */
public record LogEntry(int chapter, String kind, String text, int xu, int duc) {
}
