package vn.daoduc.game.dto;

import java.util.List;

/** Chỉ gửi cho màn chiếu: tiến độ, Xu công khai của từng người và dòng thông báo. Không có Đức, không có sổ ẩn. */
public record HostStateDto(long elapsedMs, boolean running, List<Row> rows, List<News> news) {

    public record Row(String playerId, int chapter, String step, int correct, int needed,
                      int xu, boolean finished, boolean ejected, List<String> items) {
    }

    public record News(int seq, String text) {
    }
}
