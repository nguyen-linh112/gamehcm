package vn.daoduc.game.model;

/**
 * Một dòng lịch sử của người chơi. Có Đức nên chỉ được gửi đi ở màn kết.
 * subject: người bị tác động hoặc tên cam kết (để viết câu "Nhìn lại"); note: lời giải thích thêm.
 */
public record LogEntry(int chapter, String kind, String text, int xu, int duc, String subject, String note) {
}
