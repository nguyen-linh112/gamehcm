package vn.daoduc.game.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Dữ liệu màn kết. Trường nào chưa tới lượt lật thì để null và KHÔNG xuất hiện trong gói tin.
 * Đây là nơi duy nhất điểm Đức được phép đi xuống client.
 */
public final class FinalViews {

    private FinalViews() {
    }

    /** Cho màn chiếu. stage là màn đã lật xa nhất. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Host(String stage, int startingXu, int teamFee, List<Player> players, List<Note> notes,
                       List<Entry> finished, List<Entry> unfinished, List<Recap> recap) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Player(String id, boolean finished, int publicXu,
                         Integer hiddenXu, Integer closingXu, Integer loan, Integer interest, Integer net,
                         Integer duc, Double coefficient, String title, Integer personalScore,
                         Integer finalXu, List<History> history) {
    }

    /** Cho máy người chơi: chỉ kết quả của chính mình (và điểm cá nhân của đồng đội để hiểu phép chia). */
    public record Mine(boolean finished, int rank, int boardSize, int startingXu,
                       int publicXu, int hiddenXu, int closingXu, int loan, int interest, int net,
                       int duc, double coefficient, String title, int personalScore, int finalXu,
                       int teamFee, List<Member> members, List<History> history) {
    }

    public record Member(String name, int personalScore) {
    }

    public record History(int chapter, String text, int xu, int duc, String note) {
    }

    public record Note(boolean good, String text) {
    }

    public record Entry(int rank, int publicRank, String teamName, List<String> playerIds,
                        int publicXu, int finalXu) {
    }

    public record Recap(int chapter, boolean good, String text, String a, String b) {
    }
}
