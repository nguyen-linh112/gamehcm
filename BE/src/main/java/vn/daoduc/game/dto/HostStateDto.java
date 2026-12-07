package vn.daoduc.game.dto;

import java.util.List;

/** Chỉ gửi cho màn chiếu: tiến độ và Xu công khai của từng người. */
public record HostStateDto(long elapsedMs, boolean running, List<Row> rows) {

    public record Row(String playerId, int chapter, String step, int correct, int needed,
                      int xu, boolean finished) {
    }
}
