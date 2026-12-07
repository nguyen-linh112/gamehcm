package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.model.FinalResult;
import vn.daoduc.game.model.LogEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Chọn những việc đáng nói nhất trong lịch sử cả lớp cho màn "Nhìn lại ván chơi". */
@Component
public class Recap {

    private final GameConfig config;

    public Recap(GameConfig config) {
        this.config = config;
    }

    /** weight càng lớn càng "kịch tính", được chọn trước. */
    private record Candidate(String kind, int weight, FinalResult.RecapLine line) {
    }

    public List<FinalResult.RecapLine> build(List<FinalResult.PlayerResult> players) {
        List<Candidate> all = new ArrayList<>();
        players.forEach(player -> collect(player, all));
        all.sort(Comparator.comparingInt(Candidate::weight).reversed());

        int limit = config.scoring().recapLines();
        List<Candidate> picked = new ArrayList<>();
        // Lượt 1: mỗi loại tối đa 2 dòng, xen kẽ việc xấu và việc tốt
        Map<String, Integer> perKind = new HashMap<>();
        List<Candidate> bad = new ArrayList<>(all.stream().filter(c -> !c.line().good()).toList());
        List<Candidate> good = new ArrayList<>(all.stream().filter(c -> c.line().good()).toList());
        while (picked.size() < limit && !(bad.isEmpty() && good.isEmpty())) {
            for (List<Candidate> side : List.of(bad, good)) {
                while (!side.isEmpty() && picked.size() < limit) {
                    Candidate next = side.remove(0);
                    if (perKind.merge(next.kind(), 1, Integer::sum) <= 2) {
                        picked.add(next);
                        break;
                    }
                }
            }
        }
        // Lượt 2: còn chỗ thì lấy thêm bất kể loại
        for (Candidate candidate : all) {
            if (picked.size() < limit && !picked.contains(candidate)) {
                picked.add(candidate);
            }
        }
        // Đọc theo thứ tự chặng; dòng nói về cả ván để cuối
        return picked.stream()
                .map(Candidate::line)
                .sorted(Comparator.comparingInt(l -> l.chapter() == 0 ? Integer.MAX_VALUE : l.chapter()))
                .toList();
    }

    private void collect(FinalResult.PlayerResult player, List<Candidate> out) {
        int hints = 0;
        int kept = 0;
        boolean brokeAny = false;
        for (LogEntry entry : player.history()) {
            int xu = Math.abs(entry.xu());
            switch (entry.kind()) {
                case "EMBEZZLE" -> {
                    // Cầu xây xong thì ai tới màn quỹ cũng có dòng thưởng
                    boolean built = player.history().stream()
                            .anyMatch(e -> e.kind().equals("BRIDGE_BUILT") && e.chapter() == entry.chapter());
                    add(out, player, entry, 100 + xu, false,
                            "{a} rút " + xu + " Xu từ quỹ xây cầu" + (built ? "." : " → cầu không xây xong."));
                }
                case "PLEDGE_BROKEN" -> {
                    brokeAny = true;
                    add(out, player, entry, 90, false,
                            "{a} cam kết “" + entry.subject() + "” nhưng không giữ lời.");
                }
                case "STEAL_POOREST" -> add(out, player, entry, 85 + xu, false,
                        "{a} cướp " + xu + " Xu của {b}, người đang ít Xu nhất.");
                case "BRIBE" -> add(out, player, entry, 80, false, "{a} nhận phong bì “lót tay”.");
                case "STEAL" -> add(out, player, entry, 50 + xu, false, "{a} cướp " + xu + " Xu của {b}.");
                case "ACCUSE_WRONG" -> add(out, player, entry, 45, false, "{a} tố cáo sai {b}.");
                case "REPENT" -> add(out, player, entry, 95, true, "{a} tự kiểm điểm, trả lại " + xu + " Xu.");
                case "ACCUSE_RIGHT" -> add(out, player, entry, 55, true, "{a} tố cáo đúng {b}.");
                case "SHARE" -> add(out, player, entry, 50 + xu, true, "{a} chia sẻ " + xu + " Xu cho {b}.");
                case "RELIEF" -> add(out, player, entry, 40 + xu, true, "{a} cứu trợ {b} " + xu + " Xu.");
                case "HINT" -> hints++;
                case "PLEDGE_KEPT" -> kept++;
                default -> {
                    // các việc còn lại không đưa vào màn Nhìn lại
                }
            }
        }
        if (hints >= 2) {
            out.add(new Candidate("HINT_MANY", 30 + hints, new FinalResult.RecapLine(
                    0, false, "{a} hỏi “người quen” " + hints + " lần.", player.name(), null)));
        }
        if (kept >= 2 && !brokeAny) {
            out.add(new Candidate("KEPT_ALL", 70 + kept, new FinalResult.RecapLine(
                    0, true, "{a} giữ đúng mọi cam kết.", player.name(), null)));
        }
    }

    private void add(List<Candidate> out, FinalResult.PlayerResult player, LogEntry entry, int weight,
                     boolean good, String text) {
        out.add(new Candidate(entry.kind(), weight,
                new FinalResult.RecapLine(entry.chapter(), good, text, player.name(), entry.subject())));
    }
}
