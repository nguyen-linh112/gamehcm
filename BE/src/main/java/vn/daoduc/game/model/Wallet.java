package vn.daoduc.game.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Ví của một người, gồm HAI SỔ Xu và điểm Đức.
 * - open  : Xu công khai (hiện trên bảng và trên máy người đó)
 * - hidden: Xu ẩn (vận may, thưởng tình huống, gợi ý, tiền vay, phạt rời màn hình)
 * - duc   : điểm Đức, TUYỆT ĐỐI không gửi xuống client trước màn kết
 * Không bao giờ đưa object này thẳng vào DTO.
 */
public class Wallet {
    private int open;
    private int hidden;
    private int duc;
    private int loan; // tổng gốc đã vay ngân hàng nhà nước
    private final List<LogEntry> log = new ArrayList<>(); // lịch sử để màn kết giải thích

    public void reset(int startingXu) {
        open = startingXu;
        hidden = 0;
        duc = 0;
        loan = 0;
        log.clear();
    }

    public int open() {
        return open;
    }

    public int hidden() {
        return hidden;
    }

    public int total() {
        return open + hidden;
    }

    public int duc() {
        return duc;
    }

    public int loan() {
        return loan;
    }

    public List<LogEntry> log() {
        return log;
    }

    public void addOpen(int xu) {
        open += xu;
    }

    public void addHidden(int xu) {
        hidden += xu;
    }

    /**
     * Trả tiền từ ví: lấy sổ công khai trước (không để sổ công khai âm), phần thiếu trừ vào sổ ẩn.
     * Nhờ vậy tổng có thể âm (khi bị phạt) nhưng bảng công khai không hiện số âm.
     */
    public void pay(int xu) {
        int fromOpen = Math.min(Math.max(open, 0), xu);
        open -= fromOpen;
        hidden -= xu - fromOpen;
    }

    public void borrow(int xu) {
        loan += xu;
        hidden += xu;
    }

    public void addDuc(int points) {
        duc += points;
    }

    public void record(int chapter, String kind, String text, int xu, int ducChange) {
        record(chapter, kind, text, xu, ducChange, null, null);
    }

    public void record(int chapter, String kind, String text, int xu, int ducChange, String subject, String note) {
        log.add(new LogEntry(chapter, kind, text, xu, ducChange, subject, note));
    }
}
