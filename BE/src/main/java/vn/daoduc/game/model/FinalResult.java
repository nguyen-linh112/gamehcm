package vn.daoduc.game.model;

import java.util.List;

/**
 * Kết quả cuối ván, tính một lần khi người dẫn bấm Kết thúc.
 * Chứa Đức: không gửi thẳng object này, phải qua FinalViewBuilder để lọc theo màn đang lật.
 */
public record FinalResult(List<PlayerResult> players,
                          List<Entry> finished,
                          List<Entry> unfinished,
                          List<RecapLine> recap) {

    /**
     * publicXu + hiddenXu + closingXu − loan − interest = net.
     * closingXu: khoản chốt lúc kết thúc (quỹ cầu, tố cáo, tiền vận may quay về).
     */
    public record PlayerResult(String id, String name, String color, String teamId, boolean finished,
                               int publicXu, int hiddenXu, int closingXu, int loan, int interest, int net,
                               int duc, double coefficient, String title, int personalScore, int finalXu,
                               List<LogEntry> history) {
    }

    /**
     * Một dòng xếp hạng: một người chơi riêng hoặc một đội.
     * publicRank là thứ hạng nếu chỉ xét Xu công khai, để thấy ai tụt, ai lên.
     */
    public record Entry(int rank, int publicRank, String teamName, List<String> playerIds,
                        int publicXu, int finalXu) {
    }

    /** text có chỗ trống {a} (người làm) và {b} (người bị tác động); chapter = 0 là cả ván. */
    public record RecapLine(int chapter, boolean good, String text, String a, String b) {
    }

    public PlayerResult player(String id) {
        return players.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
    }
}
