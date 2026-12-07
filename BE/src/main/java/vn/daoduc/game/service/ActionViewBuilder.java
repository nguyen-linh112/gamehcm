package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.dto.ActionViews;
import vn.daoduc.game.dto.PlayView;
import vn.daoduc.game.model.LuckNpc;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.PlayerProgress;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.SituationQuestion;
import vn.daoduc.game.model.Step;

import java.util.ArrayList;
import java.util.List;

/** Dựng dữ liệu cho màn đặc biệt. Chỉ đưa đúng những gì người chơi được phép biết. */
@Component
public class ActionViewBuilder {

    private static final String[] DISPLAY_KEYS = {"A", "B", "C", "D"};

    private final GameConfig config;
    private final ContentBank content;

    public ActionViewBuilder(GameConfig config, ContentBank content) {
        this.config = config;
        this.content = content;
    }

    /** Trả về null nếu màn này không cần dữ liệu riêng. */
    public Object build(Room room, Player player, Step step) {
        PlayerProgress progress = player.getProgress();
        if (progress.loanPending) {
            GameConfig.Loan loan = config.loan();
            return new ActionViews.Loan(loan.min(), loan.max(), loan.step(), loan.interestPercent(),
                    progress.wallet.loan());
        }
        return switch (step.type()) {
            case PLEDGE -> new ActionViews.Pledge(MoralActions.allowedPledges(step.chapter()).stream()
                    .map(p -> new ActionViews.PledgeOption(p.name(), p.label())).toList());
            case SITUATION -> situation(progress, step.chapter());
            case LUCK -> luck(progress.npc);
            case FUND -> fund(progress, step.chapter());
            case SHOP -> new ActionViews.Shop(config.shop().stream()
                    .map(i -> new ActionViews.ShopItem(i.id(), i.name(), i.price())).toList());
            case RELIEF -> relief(room, progress);
            case ACCUSE -> new ActionViews.Accuse(Players.accuseTargets(room, player).stream()
                    .map(p -> new ActionViews.Person(p.getId(), p.getName(), p.getColor())).toList());
            case STEAL -> new ActionViews.Steal(config.steal().maxAmount(), Players.stealTargets(room, player).stream()
                    .map(p -> new ActionViews.StealTarget(p.getId(), p.getName(), p.getColor(),
                            p.getProgress().wallet.total(), Players.teammates(player, p)))
                    .toList());
            case REPENT -> new ActionViews.Repent(MoralActions.withdrawnTotal(progress.moral),
                    MoralActions.stolenTotal(progress.moral));
            default -> null;
        };
    }

    private ActionViews.Situation situation(PlayerProgress progress, int chapter) {
        SituationQuestion situation = content.situation(chapter);
        List<PlayView.Option> options = new ArrayList<>();
        for (int i = 0; i < progress.situationOrder.size(); i++) {
            String originalKey = progress.situationOrder.get(i);
            String text = situation.options().stream()
                    .filter(o -> o.key().equals(originalKey)).findFirst().orElseThrow().text();
            options.add(new PlayView.Option(DISPLAY_KEYS[i], text));
        }
        return new ActionViews.Situation(situation.text(), options);
    }

    private ActionViews.Luck luck(LuckNpc npc) {
        return new ActionViews.Luck(npc.name(), npc.story(), npc.choices().stream()
                .map(c -> new ActionViews.LuckChoice(c.key(), c.label(), c.minAmount(), c.maxAmount()))
                .toList());
    }

    private ActionViews.Fund fund(PlayerProgress progress, int chapter) {
        GameConfig.Fund.Round round = config.fund().rounds().get(chapter);
        // Thanh trượt chỉ tới Xu công khai, để không lộ tổng của chính mình
        return new ActionViews.Fund(round.perPerson(), round.reward(), Math.max(0, progress.wallet.open()),
                config.fund().withdrawMax(), config.fund().step());
    }

    private ActionViews.Relief relief(Room room, PlayerProgress progress) {
        Player target = room.getPlayers().get(progress.reliefTargetId);
        return new ActionViews.Relief(target == null ? null : target.getName(),
                config.relief().stream().map(GameConfig.ReliefLevel::amount).toList());
    }
}
