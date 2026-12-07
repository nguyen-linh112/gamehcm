package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.model.FinalResult;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.StepType;
import vn.daoduc.game.model.Team;
import vn.daoduc.game.model.Wallet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tính điểm cuối, chia đội và xếp hạng (SPEC.md mục 8). */
@Component
public class Scoring {

    private final GameConfig config;
    private final Journey journey;
    private final Recap recap;

    public Scoring(GameConfig config, Journey journey, Recap recap) {
        this.config = config;
        this.journey = journey;
        this.recap = recap;
    }

    /** Hai sổ Xu ngay lúc bấm Kết thúc, trước khi chốt quỹ và tố cáo. */
    public record Snapshot(int open, int hidden) {
    }

    public Map<String, Snapshot> snapshot(Room room) {
        Map<String, Snapshot> result = new LinkedHashMap<>();
        for (Player player : room.getPlayers().values()) {
            Wallet wallet = player.getProgress().wallet;
            result.put(player.getId(), new Snapshot(wallet.open(), wallet.hidden()));
        }
        return result;
    }

    // ===== Công thức =====

    /** Hệ số Đức = clamp(1 + Đức/50, 0.3, 1.5), làm tròn 2 chữ số. */
    public double coefficient(int duc) {
        GameConfig.Scoring rule = config.scoring();
        double value = 1 + (double) duc / rule.ducDivisor();
        value = Math.max(rule.coefficientMin(), Math.min(rule.coefficientMax(), value));
        return Math.round(value * 100) / 100.0;
    }

    public String title(int duc) {
        return config.scoring().titles().stream()
                .filter(t -> duc >= t.from())
                .map(GameConfig.Scoring.Title::name)
                .findFirst()
                .orElseThrow();
    }

    /** Âm Xu thì giữ nguyên: nhân hệ số nhỏ sẽ thành "được lợi" vì Đức thấp. */
    public int personalScore(int net, int duc) {
        return net <= 0 ? net : (int) Math.round(net * coefficient(duc));
    }

    /** Đội từ 2 người: gộp điểm, chia đều, trừ phí quỹ đội. Một người thì giữ nguyên. */
    public int share(List<Integer> personalScores) {
        int sum = personalScores.stream().mapToInt(Integer::intValue).sum();
        if (personalScores.size() < 2) {
            return sum;
        }
        return (int) Math.round((double) sum / personalScores.size()) - config.scoring().teamFee();
    }

    // ===== Tính cả phòng =====

    /** Gọi SAU khi đã chốt sổ (Settlement.settleGame). */
    public FinalResult compute(Room room, Map<String, Snapshot> before) {
        // Gom theo đội (người chơi riêng là "đội một người"), giữ thứ tự vào phòng
        Map<String, List<Player>> groups = new LinkedHashMap<>();
        for (Player player : room.getPlayers().values()) {
            String key = player.getTeamId() == null ? player.getId() : player.getTeamId();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(player);
        }

        List<FinalResult.PlayerResult> players = new ArrayList<>();
        List<Candidate> done = new ArrayList<>();
        List<Candidate> late = new ArrayList<>();
        int order = 0;
        for (List<Player> members : groups.values()) {
            List<Integer> personal = members.stream()
                    .map(p -> personalScore(net(p), p.getProgress().wallet.duc()))
                    .toList();
            int finalXu = share(personal);
            List<FinalResult.PlayerResult> results = new ArrayList<>();
            for (int i = 0; i < members.size(); i++) {
                results.add(result(members.get(i), before.get(members.get(i).getId()), personal.get(i), finalXu));
            }
            players.addAll(results);

            Team team = members.get(0).getTeamId() == null ? null : room.getTeams().get(members.get(0).getTeamId());
            Candidate candidate = new Candidate(
                    team == null ? null : team.name(),
                    results.stream().map(FinalResult.PlayerResult::id).toList(),
                    (int) Math.round(results.stream().mapToInt(FinalResult.PlayerResult::publicXu).average().orElse(0)),
                    finalXu,
                    results.stream().mapToInt(FinalResult.PlayerResult::duc).average().orElse(0),
                    results.stream().mapToInt(FinalResult.PlayerResult::net).average().orElse(0),
                    order++);
            // Một người chưa xong thì cả đội sang bảng "Chưa hoàn thành"
            boolean allFinished = results.stream().allMatch(FinalResult.PlayerResult::finished);
            (allFinished ? done : late).add(candidate);
        }
        return new FinalResult(players, rank(done), rank(late), recap.build(players));
    }

    private record Candidate(String teamName, List<String> playerIds, int publicXu, int finalXu,
                             double averageDuc, double averageNet, int joinOrder) {
    }

    /** Xếp theo Xu mỗi người; hòa thì Đức trung bình, rồi Xu ròng, rồi ai vào phòng trước. */
    private List<FinalResult.Entry> rank(List<Candidate> candidates) {
        List<Candidate> byFinal = candidates.stream()
                .sorted(Comparator.comparingInt(Candidate::finalXu).reversed()
                        .thenComparing(Comparator.comparingDouble(Candidate::averageDuc).reversed())
                        .thenComparing(Comparator.comparingDouble(Candidate::averageNet).reversed())
                        .thenComparingInt(Candidate::joinOrder))
                .toList();
        List<Candidate> byPublic = candidates.stream()
                .sorted(Comparator.comparingInt(Candidate::publicXu).reversed()
                        .thenComparingInt(Candidate::joinOrder))
                .toList();
        List<FinalResult.Entry> entries = new ArrayList<>();
        for (int i = 0; i < byFinal.size(); i++) {
            Candidate c = byFinal.get(i);
            entries.add(new FinalResult.Entry(i + 1, byPublic.indexOf(c) + 1, c.teamName(), c.playerIds(),
                    c.publicXu(), c.finalXu()));
        }
        return entries;
    }

    private int interest(int loan) {
        return (int) Math.round(loan * config.loan().interestPercent() / 100.0);
    }

    /** Xu ròng = hai sổ − nợ gốc − lãi. */
    private int net(Player player) {
        Wallet wallet = player.getProgress().wallet;
        return wallet.total() - wallet.loan() - interest(wallet.loan());
    }

    private FinalResult.PlayerResult result(Player player, Snapshot before, int personal, int finalXu) {
        Wallet wallet = player.getProgress().wallet;
        return new FinalResult.PlayerResult(
                player.getId(), player.getName(), player.getColor(), player.getTeamId(),
                journey.get(player.getProgress().stepIndex).type() == StepType.FINISHED,
                before.open(), before.hidden(), wallet.total() - before.open() - before.hidden(),
                wallet.loan(), interest(wallet.loan()), net(player),
                wallet.duc(), coefficient(wallet.duc()), title(wallet.duc()), personal, finalXu,
                List.copyOf(wallet.log()));
    }
}
