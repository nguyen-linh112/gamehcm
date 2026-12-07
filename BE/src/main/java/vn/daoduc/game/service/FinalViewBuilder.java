package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.dto.FinalViews;
import vn.daoduc.game.model.FinalResult;
import vn.daoduc.game.model.FinalStage;
import vn.daoduc.game.model.LogEntry;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;

import java.util.ArrayList;
import java.util.List;

/** Lọc kết quả theo màn đã lật: chưa tới lượt thì không gửi. */
@Component
public class FinalViewBuilder {

    private final GameConfig config;

    public FinalViewBuilder(GameConfig config) {
        this.config = config;
    }

    public FinalViews.Host host(Room room) {
        FinalResult result = room.finalResult;
        FinalStage stage = room.revealStage;
        boolean ranking = reached(stage, FinalStage.RANKING);
        return new FinalViews.Host(
                stage.name(),
                config.startingXu(),
                config.scoring().teamFee(),
                result.players().stream().map(p -> player(p, stage)).toList(),
                reached(stage, FinalStage.LEDGER)
                        ? room.getClosingNotes().stream().map(n -> new FinalViews.Note(n.good(), n.text())).toList()
                        : null,
                ranking ? entries(result.finished()) : null,
                ranking ? entries(result.unfinished()) : null,
                reached(stage, FinalStage.RECAP)
                        ? result.recap().stream()
                                .map(r -> new FinalViews.Recap(r.chapter(), r.good(), r.text(), r.a(), r.b()))
                                .toList()
                        : null);
    }

    /** Máy người chơi chỉ nhận kết quả sau khi màn chiếu đã lật Đức và xếp hạng xong. */
    public FinalViews.Mine mine(Room room, Player player) {
        if (room.finalResult == null || !reached(room.revealStage, FinalStage.RANKING)) {
            return null;
        }
        FinalResult result = room.finalResult;
        FinalResult.PlayerResult mine = result.player(player.getId());
        if (mine == null) {
            return null;
        }
        List<FinalResult.Entry> board = result.finished().stream()
                .anyMatch(e -> e.playerIds().contains(mine.id())) ? result.finished() : result.unfinished();
        FinalResult.Entry entry = board.stream()
                .filter(e -> e.playerIds().contains(mine.id())).findFirst().orElseThrow();
        List<FinalViews.Member> members = entry.playerIds().size() < 2 ? List.of()
                : entry.playerIds().stream()
                        .map(result::player)
                        .map(p -> new FinalViews.Member(p.name(), p.personalScore()))
                        .toList();
        return new FinalViews.Mine(
                board == result.finished(), entry.rank(), board.size(), config.startingXu(),
                mine.publicXu(), mine.hiddenXu(), mine.closingXu(), mine.loan(), mine.interest(), mine.net(),
                mine.duc(), mine.coefficient(), mine.title(), mine.personalScore(), mine.finalXu(),
                config.scoring().teamFee(), members, history(mine.history()));
    }

    private FinalViews.Player player(FinalResult.PlayerResult p, FinalStage stage) {
        boolean ledger = reached(stage, FinalStage.LEDGER);
        boolean virtue = reached(stage, FinalStage.VIRTUE);
        boolean ranking = reached(stage, FinalStage.RANKING);
        return new FinalViews.Player(
                p.id(), p.finished(), p.publicXu(),
                ledger ? p.hiddenXu() : null,
                ledger ? p.closingXu() : null,
                ledger ? p.loan() : null,
                ledger ? p.interest() : null,
                ledger ? p.net() : null,
                virtue ? p.duc() : null,
                virtue ? p.coefficient() : null,
                virtue ? p.title() : null,
                virtue ? p.personalScore() : null,
                ranking ? p.finalXu() : null,
                ranking ? history(p.history()) : null);
    }

    /** Gộp các câu trả lời đúng của mỗi chặng thành một dòng cho gọn. */
    private List<FinalViews.History> history(List<LogEntry> log) {
        List<FinalViews.History> lines = new ArrayList<>();
        for (int i = 0; i < log.size(); i++) {
            LogEntry entry = log.get(i);
            if (!entry.kind().equals("CORRECT")) {
                lines.add(new FinalViews.History(entry.chapter(), entry.text(), entry.xu(), entry.duc(), entry.note()));
                continue;
            }
            boolean first = log.subList(0, i).stream()
                    .noneMatch(e -> e.kind().equals("CORRECT") && e.chapter() == entry.chapter());
            if (first) {
                List<LogEntry> same = log.stream()
                        .filter(e -> e.kind().equals("CORRECT") && e.chapter() == entry.chapter()).toList();
                lines.add(new FinalViews.History(entry.chapter(), "Trả lời đúng " + same.size() + " câu hỏi",
                        same.stream().mapToInt(LogEntry::xu).sum(), 0, null));
            }
        }
        return lines;
    }

    private List<FinalViews.Entry> entries(List<FinalResult.Entry> source) {
        return source.stream()
                .map(e -> new FinalViews.Entry(e.rank(), e.publicRank(), e.teamName(), e.playerIds(),
                        e.publicXu(), e.finalXu()))
                .toList();
    }

    private static boolean reached(FinalStage current, FinalStage needed) {
        return current.ordinal() >= needed.ordinal();
    }
}
