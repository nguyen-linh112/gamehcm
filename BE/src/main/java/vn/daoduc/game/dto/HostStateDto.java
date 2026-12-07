package vn.daoduc.game.dto;

import java.util.List;

/** Chỉ gửi cho màn chiếu: tiến độ, Xu công khai của từng người và dòng thông báo. Đức và sổ ẩn chỉ nằm trong finale, và chỉ sau khi lật tới. */
public record HostStateDto(long elapsedMs, boolean running, List<Row> rows, List<News> news,
                           FinalViews.Host finale) {

    public record Row(String playerId, int chapter, String step, int correct, int needed,
                      int xu, boolean finished, boolean ejected, List<String> items) {
    }

    public record News(int seq, String text) {
    }
}
