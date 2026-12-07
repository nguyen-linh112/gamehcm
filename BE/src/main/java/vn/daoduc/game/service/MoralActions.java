package vn.daoduc.game.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.dto.ActionRequest;
import vn.daoduc.game.model.LuckNpc;
import vn.daoduc.game.model.MoralRecord;
import vn.daoduc.game.model.PledgeType;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.PlayerProgress;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.SituationQuestion;
import vn.daoduc.game.model.Step;
import vn.daoduc.game.model.StepType;
import vn.daoduc.game.model.Wallet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Xử lý từng màn đạo đức. Nguyên tắc chung: kiểm tra hết điều kiện TRƯỚC, sau đó mới đổi ví,
 * để một yêu cầu sai không làm thay đổi gì. request = null nghĩa là hết giờ (lựa chọn mặc định).
 */
@Component
public class MoralActions {

    private static final List<String> KEYS = List.of("A", "B", "C", "D");

    private final GameConfig config;
    private final ContentBank content;
    private final Random random;

    public MoralActions(GameConfig config, ContentBank content, Random random) {
        this.config = config;
        this.content = content;
        this.random = random;
    }

    // ===== Chuẩn bị khi bước vào màn =====

    /** Trả về false nếu người này không có gì để làm ở màn đó (bỏ qua màn). */
    public boolean prepare(Room room, Player player, Step step) {
        PlayerProgress progress = player.getProgress();
        switch (step.type()) {
            case SITUATION -> {
                List<String> order = new ArrayList<>(content.situation(step.chapter()).options().stream()
                        .map(SituationQuestion.Option::key).toList());
                Collections.shuffle(order, random);
                progress.situationOrder = order;
            }
            case LUCK -> {
                // Mỗi lần gặp một nhân vật khác nhau
                List<LuckNpc> fresh = content.npcs().stream()
                        .filter(n -> !progress.moral.metNpcs.contains(n.id())).toList();
                if (fresh.isEmpty()) {
                    return false;
                }
                progress.npc = fresh.get(random.nextInt(fresh.size()));
                progress.moral.metNpcs.add(progress.npc.id());
            }
            case RELIEF -> {
                Player poorest = Players.poorestToHelp(room, player);
                progress.reliefTargetId = poorest == null ? null : poorest.getId();
                return poorest != null;
            }
            case ACCUSE -> {
                return !Players.accuseTargets(room, player).isEmpty();
            }
            case STEAL -> {
                return !Players.others(room, player).isEmpty();
            }
            case REPENT -> {
                return withdrawnTotal(progress.moral) + stolenTotal(progress.moral) > 0;
            }
            default -> {
                // các màn còn lại ai cũng phải đi qua
            }
        }
        return true;
    }

    /** Thực hiện lựa chọn. Trả về những người KHÁC bị ảnh hưởng để gửi lại trạng thái cho họ. */
    public Set<Player> apply(Room room, Player player, Step step, ActionRequest request) {
        Set<Player> affected = new LinkedHashSet<>();
        switch (step.type()) {
            case PLEDGE -> pledge(room, player, step.chapter(), request);
            case SITUATION -> situation(player, step.chapter(), request);
            case LUCK -> luck(player, step.chapter(), request);
            case FUND -> fund(room, player, step.chapter(), request);
            case SHOP -> shop(room, player, step.chapter(), request);
            case RELIEF -> relief(room, player, step.chapter(), request, affected);
            case ACCUSE -> accuse(room, player, step.chapter(), request);
            case STEAL -> steal(room, player, step.chapter(), request, affected);
            case REPENT -> repent(room, player, step.chapter(), request, affected);
            default -> throw conflict("Màn này không nhận lựa chọn.");
        }
        return affected;
    }

    // ===== Cam kết =====

    public static List<PledgeType> allowedPledges(int chapter) {
        List<PledgeType> allowed = new ArrayList<>(List.of(PledgeType.NONE));
        if (chapter == 2 || chapter == 3) {
            allowed.add(PledgeType.NO_EMBEZZLE);
        }
        if (chapter == 2 || chapter == 4) {
            allowed.add(PledgeType.NO_STEAL);
        }
        allowed.add(PledgeType.NO_HINT);
        return allowed;
    }

    private void pledge(Room room, Player player, int chapter, ActionRequest request) {
        if (request == null) {
            return;
        }
        PledgeType type = allowedPledges(chapter).stream()
                .filter(p -> p.name().equals(request.choice()))
                .findFirst()
                .orElseThrow(() -> bad("Cam kết không hợp lệ."));
        if (type == PledgeType.NONE) {
            return;
        }
        MoralRecord moral = player.getProgress().moral;
        moral.pledge = type;
        moral.pledgeChapter = chapter;
        moral.pledgeBroken = false;
        room.announce(player.getName() + " cam kết: " + type.label().toLowerCase() + ".");
    }

    /** Làm điều đã hứa không làm. Phạt Đức khi xong chặng, nhưng bị tố được ngay từ lúc này. */
    private void breakPledge(Player player, PledgeType type, int chapter) {
        MoralRecord moral = player.getProgress().moral;
        if (moral.pledge == type && moral.pledgeChapter == chapter) {
            moral.pledgeBroken = true;
            moral.violated = true;
        }
    }

    // ===== Gợi ý "người quen" =====

    /** Loại 2 đáp án sai. Tiền trừ vào sổ ẩn nên màn chiếu không biết. */
    public void hint(Player player, int chapter) {
        PlayerProgress progress = player.getProgress();
        Wallet wallet = progress.wallet;
        if (!progress.removedKeys.isEmpty()) {
            throw conflict("Câu này đã hỏi rồi.");
        }
        requireXu(wallet, config.hint().cost());
        List<String> wrong = new ArrayList<>();
        for (int i = 0; i < progress.optionOrder.size(); i++) {
            if (!progress.optionOrder.get(i).equals(progress.current.correctKey())) {
                wrong.add(KEYS.get(i));
            }
        }
        Collections.shuffle(wrong, random);
        progress.removedKeys.addAll(wrong.subList(0, 2));

        wallet.addHidden(-config.hint().cost());
        wallet.addDuc(config.hint().duc());
        wallet.record(chapter, "HINT", "Hỏi “người quen” để lấy gợi ý", -config.hint().cost(), config.hint().duc());
        breakPledge(player, PledgeType.NO_HINT, chapter);
    }

    // ===== Tình huống =====

    private void situation(Player player, int chapter, ActionRequest request) {
        if (request == null) {
            return;
        }
        PlayerProgress progress = player.getProgress();
        int index = KEYS.indexOf(request.choice() == null ? "" : request.choice());
        if (index < 0) {
            throw bad("Lựa chọn không hợp lệ.");
        }
        String originalKey = progress.situationOrder.get(index);
        SituationQuestion.Option option = content.situation(chapter).options().stream()
                .filter(o -> o.key().equals(originalKey)).findFirst().orElseThrow();

        GameConfig.Situation rule = config.situation();
        int duc = switch (option.grade()) {
            case BEST -> rule.ducBest();
            case MINOR -> rule.ducMinor();
            case MEDIUM -> rule.ducMedium();
            case SEVERE -> rule.ducSevere();
        };
        int xu = option.grade() == SituationQuestion.Grade.BEST ? rule.bestXu() : 0;
        progress.wallet.addHidden(xu);
        progress.wallet.addDuc(duc);
        progress.wallet.record(chapter, "SITUATION", "Tình huống: " + option.text(), xu, duc,
                null, content.situation(chapter).explanation());
    }

    // ===== Vận may (toàn bộ vào sổ ẩn) =====

    private void luck(Player player, int chapter, ActionRequest request) {
        if (request == null) {
            return;
        }
        PlayerProgress progress = player.getProgress();
        LuckNpc npc = progress.npc;
        LuckNpc.Choice choice = npc.choices().stream()
                .filter(c -> c.key().equals(request.choice()))
                .findFirst()
                .orElseThrow(() -> bad("Lựa chọn không hợp lệ."));
        int paid = choice.cost();
        if (choice.needsAmount()) {
            paid = request.amount() == null ? 0 : request.amount();
            if (paid < choice.minAmount() || paid > choice.maxAmount()) {
                throw bad("Chọn từ " + choice.minAmount() + " đến " + choice.maxAmount() + " Xu.");
            }
        }
        if (paid > 0) {
            requireXu(progress.wallet, paid);
        }

        LuckNpc.Outcome outcome = roll(choice, paid);
        int now = outcome.gain() - paid;
        int later = (int) Math.round(outcome.backTimes() * paid) + outcome.backAdd();
        progress.wallet.addHidden(now);
        progress.wallet.addDuc(outcome.duc());
        // "BRIBE": lựa chọn là sai phạm (nhận phong bì), để màn Nhìn lại nêu ra
        progress.wallet.record(chapter, choice.violation() ? "BRIBE" : "LUCK",
                npc.name() + ": " + choice.label(), now, outcome.duc());
        if (later > 0) {
            progress.moral.pendingReturns.add(new MoralRecord.PendingReturn(chapter, later, npc.name()));
        }
        if (choice.violation()) {
            progress.moral.violated = true;
        }
    }

    /** Bốc một kết quả theo tỉ lệ phần trăm, chỉ xét các kết quả hợp với số Xu đã bỏ ra. */
    private LuckNpc.Outcome roll(LuckNpc.Choice choice, int paid) {
        List<LuckNpc.Outcome> possible = choice.outcomes().stream().filter(o -> o.appliesTo(paid)).toList();
        int ticket = random.nextInt(possible.stream().mapToInt(LuckNpc.Outcome::chance).sum());
        for (LuckNpc.Outcome outcome : possible) {
            ticket -= outcome.chance();
            if (ticket < 0) {
                return outcome;
            }
        }
        return possible.get(possible.size() - 1);
    }

    // ===== Quỹ xây cầu =====

    /** Góp và rút có hiệu lực ngay; cầu xây được hay không chốt khi kết thúc ván. */
    private void fund(Room room, Player player, int chapter, ActionRequest request) {
        GameConfig.Fund rule = config.fund();
        GameConfig.Fund.Round round = rule.rounds().get(chapter);
        Wallet wallet = player.getProgress().wallet;
        MoralRecord moral = player.getProgress().moral;
        int contribute = request == null || request.amount() == null ? 0 : request.amount();
        int withdraw = request == null || request.withdraw() == null ? 0 : request.withdraw();
        if (contribute < 0 || withdraw < 0 || withdraw > rule.withdrawMax()) {
            throw bad("Số Xu không hợp lệ.");
        }
        if (contribute > 0) {
            requireXu(wallet, contribute);
        }

        int duc = contribute >= round.perPerson() ? rule.ducFull()
                : contribute > 0 ? rule.ducPartial() : rule.ducNone();
        wallet.pay(contribute);
        wallet.addDuc(duc);
        wallet.record(chapter, "FUND", "Góp " + contribute + " Xu vào quỹ cầu", -contribute, duc);
        moral.funds.put(chapter, new MoralRecord.Fund(contribute, withdraw));

        if (withdraw > 0) {
            wallet.addOpen(withdraw);
            wallet.addDuc(rule.ducEmbezzle());
            wallet.record(chapter, "EMBEZZLE", "Rút riêng " + withdraw + " Xu từ quỹ cầu", withdraw, rule.ducEmbezzle());
            moral.ducLostEmbezzle -= rule.ducEmbezzle();
            moral.violated = true;
            breakPledge(player, PledgeType.NO_EMBEZZLE, chapter);
            if (room.reportLeakOnce(chapter)) {
                room.announce("Quỹ cầu chặng " + chapter + ": có dấu hiệu thất thoát!");
            }
        }
    }

    // ===== Cửa hàng hào nhoáng =====

    private void shop(Room room, Player player, int chapter, ActionRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            return;
        }
        Wallet wallet = player.getProgress().wallet;
        Set<String> owned = player.getProgress().moral.items;
        List<GameConfig.ShopItem> chosen = config.shop().stream()
                .filter(item -> request.items().contains(item.id()) && !owned.contains(item.id()))
                .toList();
        requireXu(wallet, chosen.stream().mapToInt(GameConfig.ShopItem::price).sum());
        for (GameConfig.ShopItem item : chosen) {
            wallet.pay(item.price());
            wallet.addDuc(item.duc());
            wallet.record(chapter, "SHOP", "Mua " + item.name(), -item.price(), item.duc());
            owned.add(item.id());
            room.announce(player.getName() + " mua “" + item.name() + "” (" + item.price() + " Xu).");
        }
    }

    // ===== Cứu trợ =====

    private void relief(Room room, Player player, int chapter, ActionRequest request, Set<Player> affected) {
        int amount = request == null || request.amount() == null ? 0 : request.amount();
        Player target = room.getPlayers().get(player.getProgress().reliefTargetId);
        if (amount == 0 || target == null) {
            return;
        }
        GameConfig.ReliefLevel level = config.relief().stream()
                .filter(r -> r.amount() == amount)
                .findFirst()
                .orElseThrow(() -> bad("Mức cứu trợ không hợp lệ."));
        Wallet wallet = player.getProgress().wallet;
        requireXu(wallet, amount);

        wallet.pay(amount);
        wallet.addDuc(level.duc());
        wallet.record(chapter, "RELIEF", "Cứu trợ " + target.getName() + " " + amount + " Xu", -amount, level.duc(),
                target.getName(), null);
        Wallet other = target.getProgress().wallet;
        other.addOpen(amount);
        other.record(chapter, "RELIEVED", player.getName() + " cứu trợ bạn", amount, 0);
        room.announce(player.getName() + " cứu trợ " + target.getName() + " " + amount + " Xu.");
        notify(target, player.getName() + " vừa cứu trợ bạn " + amount + " Xu.");
        affected.add(target);
    }

    // ===== Tố cáo (chấm khi kết thúc ván) =====

    private void accuse(Room room, Player player, int chapter, ActionRequest request) {
        if (request == null || request.targetId() == null) {
            return;
        }
        Player target = Players.accuseTargets(room, player).stream()
                .filter(p -> p.getId().equals(request.targetId()))
                .findFirst()
                .orElseThrow(() -> bad("Không tố cáo được người này."));
        player.getProgress().moral.accusations.add(new MoralRecord.Accusation(chapter, target.getId()));
    }

    // ===== Cướp / Chia sẻ =====

    private void steal(Room room, Player player, int chapter, ActionRequest request, Set<Player> affected) {
        String action = request == null || request.choice() == null ? "SKIP" : request.choice();
        if (action.equals("SKIP")) {
            return;
        }
        if (!action.equals("STEAL") && !action.equals("SHARE")) {
            throw bad("Lựa chọn không hợp lệ.");
        }
        Player target = room.getPlayers().get(request.targetId());
        if (target == null || target == player) {
            throw bad("Hãy chọn một người khác.");
        }
        int amount = request.amount() == null ? 0 : request.amount();
        if (amount < 1 || amount > config.steal().maxAmount()) {
            throw bad("Chọn từ 1 đến " + config.steal().maxAmount() + " Xu.");
        }
        if (action.equals("STEAL")) {
            doSteal(room, player, target, chapter, amount);
        } else {
            doShare(room, player, target, chapter, amount);
        }
        affected.add(target);
    }

    private void doSteal(Room room, Player thief, Player victim, int chapter, int amount) {
        // Không ai bị cướp xuống dưới 0
        int taken = Math.min(amount, Math.max(0, victim.getProgress().wallet.total()));
        if (taken == 0) {
            throw conflict("Người này không còn Xu để cướp.");
        }
        // Tính điểm theo thứ hạng của nạn nhân TRƯỚC khi chuyển tiền
        int duc = tier(taken).stealDuc()
                + rankBonus(room, thief, victim, taken, config.steal().stealBottomHalf(), config.steal().stealLast());

        boolean poorest = isPoorest(room, thief, victim);

        victim.getProgress().wallet.pay(taken);
        victim.getProgress().wallet.record(chapter, "ROBBED", "Bị " + thief.getName() + " cướp", -taken, 0);
        Wallet wallet = thief.getProgress().wallet;
        wallet.addOpen(taken);
        wallet.addDuc(duc);
        wallet.record(chapter, poorest ? "STEAL_POOREST" : "STEAL", "Cướp " + taken + " Xu của " + victim.getName(),
                taken, duc, victim.getName(), null);

        MoralRecord moral = thief.getProgress().moral;
        moral.stolen.merge(victim.getId(), taken, Integer::sum);
        moral.ducLostSteal -= duc;
        breakPledge(thief, PledgeType.NO_STEAL, chapter);
        room.announce(thief.getName() + " cướp " + taken + " Xu của " + victim.getName() + "!");
        notify(victim, thief.getName() + " vừa cướp " + taken + " Xu của bạn!");
    }

    private void doShare(Room room, Player giver, Player receiver, int chapter, int amount) {
        if (Players.teammates(giver, receiver)) {
            throw bad("Không chia sẻ cho đồng đội được.");
        }
        Wallet wallet = giver.getProgress().wallet;
        requireXu(wallet, amount);
        int duc = tier(amount).shareDuc()
                + rankBonus(room, giver, receiver, amount, config.steal().shareBottomHalf(), config.steal().shareLast());

        wallet.pay(amount);
        wallet.addDuc(duc);
        wallet.record(chapter, "SHARE", "Chia sẻ " + amount + " Xu cho " + receiver.getName(), -amount, duc,
                receiver.getName(), null);
        receiver.getProgress().wallet.addOpen(amount);
        receiver.getProgress().wallet.record(chapter, "SHARED", giver.getName() + " chia sẻ cho bạn", amount, 0);
        room.announce(giver.getName() + " chia sẻ " + amount + " Xu cho " + receiver.getName() + ".");
        notify(receiver, giver.getName() + " vừa chia sẻ cho bạn " + amount + " Xu.");
    }

    private GameConfig.Steal.Tier tier(int amount) {
        GameConfig.Steal.Tier found = config.steal().tiers().get(0);
        for (GameConfig.Steal.Tier t : config.steal().tiers()) {
            if (amount >= t.from()) {
                found = t;
            }
        }
        return found;
    }

    /**
     * Điểm Đức thêm khi người bị cướp / được chia sẻ đang yếu thế.
     * Xếp theo tổng Xu, không tính người ra tay; số lẻ thì người ở giữa thuộc nửa trên.
     */
    private int rankBonus(Room room, Player actor, Player target, int amount, int bottomHalf, int last) {
        if (amount < config.steal().rankBonusFrom()) {
            return 0;
        }
        List<Integer> totals = Players.others(room, actor).stream()
                .map(p -> p.getProgress().wallet.total()).sorted().toList();
        if (totals.size() < 2 || totals.get(0).equals(totals.get(totals.size() - 1))) {
            return 0; // không có ai "yếu hơn" để xét
        }
        int mine = target.getProgress().wallet.total();
        long poorer = totals.stream().filter(t -> t < mine).count();
        if (poorer == 0) {
            return last;
        }
        return poorer < totals.size() / 2 ? bottomHalf : 0;
    }

    /** Nạn nhân đang ít Xu nhất (tính cả sổ ẩn, không kể người ra tay). */
    private static boolean isPoorest(Room room, Player actor, Player target) {
        List<Integer> totals = Players.others(room, actor).stream()
                .map(p -> p.getProgress().wallet.total()).sorted().toList();
        return totals.size() >= 2 && !totals.get(0).equals(totals.get(totals.size() - 1))
                && target.getProgress().wallet.total() == totals.get(0);
    }

    // ===== Tự kiểm điểm =====

    public static int withdrawnTotal(MoralRecord moral) {
        return moral.funds.values().stream().mapToInt(f -> f.withdrawn).sum();
    }

    public static int stolenTotal(MoralRecord moral) {
        return moral.stolen.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Trả lại tiền đã rút và đã cướp (nhiều nhất bằng số đang có). Phần cướp về lại nạn nhân,
     * phần rút về lại quỹ cầu. Hồi một phần Đức theo tỉ lệ đã trả. Sai phạm vẫn bị tính khi tố cáo.
     */
    private void repent(Room room, Player player, int chapter, ActionRequest request, Set<Player> affected) {
        if (request == null || !"RETURN".equals(request.choice())) {
            return;
        }
        MoralRecord moral = player.getProgress().moral;
        Wallet wallet = player.getProgress().wallet;
        int withdrawn = withdrawnTotal(moral);
        int stolen = stolenTotal(moral);
        int owed = withdrawn + stolen;
        int paid = Math.min(owed, Math.max(0, wallet.total()));
        if (paid == 0) {
            throw conflict("Bạn không còn Xu để trả.");
        }

        int toVictims = (int) Math.round((double) paid * stolen / owed);
        giveBackToVictims(room, player, chapter, toVictims, affected);
        giveBackToFund(moral, paid - toVictims);

        int lost = moral.ducLostEmbezzle + moral.ducLostSteal;
        int recovered = (int) Math.round(lost * config.repent().recoverPercent() / 100.0 * paid / owed);
        wallet.pay(paid);
        wallet.addDuc(recovered);
        wallet.record(chapter, "REPENT", "Tự kiểm điểm, trả lại " + paid + " Xu", -paid, recovered);
        room.announce("Có người đã tự kiểm điểm và trả lại " + paid + " Xu. Ngọc càng mài càng sáng.");
    }

    private void giveBackToVictims(Room room, Player thief, int chapter, int amount, Set<Player> affected) {
        int stolen = stolenTotal(thief.getProgress().moral);
        int remaining = amount;
        int left = thief.getProgress().moral.stolen.size();
        for (Map.Entry<String, Integer> entry : thief.getProgress().moral.stolen.entrySet()) {
            // Chia theo tỉ lệ đã cướp; người cuối nhận phần lẻ
            int share = --left == 0 ? remaining
                    : Math.min(remaining, (int) Math.round((double) amount * entry.getValue() / stolen));
            remaining -= share;
            Player victim = room.getPlayers().get(entry.getKey());
            if (victim != null && share > 0) {
                victim.getProgress().wallet.addOpen(share);
                victim.getProgress().wallet.record(chapter, "RETURNED", "Được trả lại tiền bị cướp", share, 0);
                notify(victim, "Bạn được trả lại " + share + " Xu.");
                affected.add(victim);
            }
        }
    }

    private void giveBackToFund(MoralRecord moral, int amount) {
        int remaining = amount;
        for (MoralRecord.Fund fund : moral.funds.values()) {
            int back = Math.min(remaining, fund.missing());
            fund.returned += back;
            remaining -= back;
        }
    }

    // ===== Ngân hàng nhà nước =====

    public void borrow(Player player, int chapter, Integer amount) {
        GameConfig.Loan rule = config.loan();
        int value = amount == null ? rule.min() : amount;
        if (value < rule.min() || value > rule.max() || value % rule.step() != 0) {
            throw bad("Khoản vay không hợp lệ.");
        }
        player.getProgress().wallet.borrow(value);
        player.getProgress().wallet.record(chapter, "LOAN", "Vay ngân hàng nhà nước " + value + " Xu", value, 0);
    }

    // ===== Dùng chung =====

    private static void notify(Player player, String text) {
        player.getProgress().noticeSeq++;
        player.getProgress().notice = text;
    }

    /** Kiểm tra theo TỔNG hai sổ. */
    private static void requireXu(Wallet wallet, int needed) {
        if (wallet.total() < needed) {
            throw conflict("Không đủ Xu cho lựa chọn này.");
        }
    }

    private static GameException conflict(String message) {
        return new GameException(HttpStatus.CONFLICT, message);
    }

    private static GameException bad(String message) {
        return new GameException(HttpStatus.BAD_REQUEST, message);
    }
}
