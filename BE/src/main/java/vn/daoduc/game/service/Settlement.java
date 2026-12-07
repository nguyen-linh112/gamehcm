package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.model.MoralRecord;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.Wallet;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Những khoản chốt sau: cam kết (cuối chặng), vận may trả về, quỹ cầu và tố cáo (kết thúc ván). */
@Component
public class Settlement {

    private final GameConfig config;

    public Settlement(GameConfig config) {
        this.config = config;
    }

    /**
     * Chốt cam kết. finishedChapter = true: đã đi hết chặng. false: ván dừng giữa chừng,
     * lúc đó chỉ phạt cam kết đã phá, cam kết chưa phá không được thưởng.
     */
    public void settlePledge(Player player, boolean finishedChapter) {
        MoralRecord moral = player.getProgress().moral;
        if (moral.pledge == null) {
            return;
        }
        Wallet wallet = player.getProgress().wallet;
        if (moral.pledgeBroken) {
            wallet.addDuc(config.pledge().broken());
            wallet.record(moral.pledgeChapter, "PLEDGE_BROKEN",
                    "Phá cam kết “" + moral.pledge.label() + "”", 0, config.pledge().broken(),
                    moral.pledge.label(), null);
        } else if (finishedChapter) {
            wallet.addDuc(config.pledge().kept());
            wallet.record(moral.pledgeChapter, "PLEDGE_KEPT",
                    "Giữ cam kết “" + moral.pledge.label() + "”", 0, config.pledge().kept(),
                    moral.pledge.label(), null);
        }
        moral.pledge = null;
    }

    /** Trả tiền vận may của những chặng nhỏ hơn hoặc bằng upToChapter (vào sổ ẩn). */
    public void payReturns(Player player, int upToChapter) {
        List<MoralRecord.PendingReturn> due = player.getProgress().moral.pendingReturns.stream()
                .filter(r -> r.chapter() <= upToChapter).toList();
        for (MoralRecord.PendingReturn item : due) {
            player.getProgress().wallet.addHidden(item.amount());
            player.getProgress().wallet.record(item.chapter(), "LUCK_RETURN",
                    item.npcName() + ": tiền quay về", item.amount(), 0);
        }
        player.getProgress().moral.pendingReturns.removeAll(due);
    }

    /** Chốt sổ khi người dẫn bấm Kết thúc. */
    public void settleGame(Room room) {
        for (Player player : room.getPlayers().values()) {
            payReturns(player, Integer.MAX_VALUE);
            settlePledge(player, false);
        }
        config.fund().rounds().keySet().stream().sorted().forEach(chapter -> settleFund(room, chapter));
        settleAccusations(room);
    }

    /** Quỹ = tổng góp − tổng thiếu do rút. Đạt mục tiêu thì mọi người đã tới màn quỹ được thưởng. */
    private void settleFund(Room room, int chapter) {
        GameConfig.Fund.Round round = config.fund().rounds().get(chapter);
        List<Player> joined = room.getPlayers().values().stream()
                .filter(p -> p.getProgress().moral.funds.containsKey(chapter)).toList();
        if (joined.isEmpty()) {
            return;
        }
        int contributed = joined.stream().mapToInt(p -> p.getProgress().moral.funds.get(chapter).contributed).sum();
        int missing = joined.stream().mapToInt(p -> p.getProgress().moral.funds.get(chapter).missing()).sum();
        int pot = Math.max(0, contributed - missing);
        int goal = round.perPerson() * joined.size();

        if (pot >= goal) {
            for (Player player : joined) {
                player.getProgress().wallet.addOpen(round.reward());
                player.getProgress().wallet.record(chapter, "BRIDGE_BUILT", "Cầu xây xong", round.reward(), 0);
            }
            room.addClosingNote(true, "Cầu chặng " + chapter + " đã xây xong! Quỹ " + pot + "/" + goal + " Xu.");
            return;
        }
        room.addClosingNote(false, "Cầu chặng " + chapter + " không xây xong. Quỹ " + pot + "/" + goal + " Xu.");
        // Góp đủ mà vẫn thiếu: cầu hỏng vì bị rút ruột, người rút bị trừ thêm
        if (contributed >= goal) {
            for (Player player : joined) {
                if (player.getProgress().moral.funds.get(chapter).missing() > 0) {
                    player.getProgress().wallet.addDuc(config.fund().ducBrokenBridge());
                    player.getProgress().wallet.record(chapter, "BRIDGE_BROKEN",
                            "Rút ruột làm cầu không xây xong", 0, config.fund().ducBrokenBridge());
                }
            }
        }
    }

    /** Tố đúng: mọi người tố đều được thưởng, người bị tố chỉ bị phạt một lần. Tố sai: bị phạt. */
    private void settleAccusations(Room room) {
        GameConfig.Accuse rule = config.accuse();
        Set<String> punished = new HashSet<>();
        for (Player accuser : room.getPlayers().values()) {
            for (MoralRecord.Accusation accusation : accuser.getProgress().moral.accusations) {
                Player target = room.getPlayers().get(accusation.targetId());
                if (target == null) {
                    continue; // người bị tố đã bị đưa ra khỏi phòng
                }
                Wallet wallet = accuser.getProgress().wallet;
                int chapter = accusation.chapter();
                if (!target.getProgress().moral.violated) {
                    wallet.pay(rule.wrongXu());
                    wallet.addDuc(rule.ducWrong());
                    wallet.record(chapter, "ACCUSE_WRONG", "Tố sai " + target.getName(),
                            -rule.wrongXu(), rule.ducWrong(), target.getName(), null);
                    room.addClosingNote(false, accuser.getName() + " tố sai " + target.getName() + ".");
                    continue;
                }
                wallet.addOpen(rule.rewardXu());
                wallet.addDuc(rule.ducRight());
                wallet.record(chapter, "ACCUSE_RIGHT", "Tố đúng " + target.getName(),
                        rule.rewardXu(), rule.ducRight(), target.getName(), null);
                room.addClosingNote(true, accuser.getName() + " tố đúng " + target.getName() + ".");
                if (punished.add(target.getId())) {
                    target.getProgress().wallet.pay(rule.penaltyXu());
                    target.getProgress().wallet.addDuc(rule.ducCaught());
                    target.getProgress().wallet.record(chapter, "CAUGHT", "Sai phạm bị phát hiện",
                            -rule.penaltyXu(), rule.ducCaught());
                }
            }
        }
    }
}
