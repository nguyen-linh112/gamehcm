package vn.daoduc.game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.daoduc.game.dto.ActionViews;
import vn.daoduc.game.dto.JoinMode;
import vn.daoduc.game.dto.JoinRequest;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.model.LuckNpc;
import vn.daoduc.game.model.SituationQuestion;
import vn.daoduc.game.service.GameException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Các cơ chế đạo đức và hai sổ Xu. */
class MoralTest {

    private TestGame game;
    private JoinResponse an;
    private JoinResponse binh;
    private JoinResponse chi;

    @BeforeEach
    void setUp() {
        game = new TestGame();
        an = game.online("An");
        binh = game.online("Bình");
        chi = game.online("Chi");
        game.start();
    }

    private int duc(JoinResponse who) {
        return game.wallet(who).duc();
    }

    private int total(JoinResponse who) {
        return game.wallet(who).total();
    }

    private boolean announced(String part) {
        return game.room().getAnnouncements().stream().anyMatch(a -> a.text().contains(part));
    }

    /** Đặt tổng Xu của một người về đúng số cần thử. */
    private void setTotal(JoinResponse who, int value) {
        game.wallet(who).addOpen(value - total(who));
    }

    // ===== Đường đi =====

    @Test
    void eachChapterHasTheStepsFromTheSpec() {
        List<String> seen = new ArrayList<>();
        game.next(an);
        while (!game.play(an).step().equals("FINISHED")) {
            String step = game.play(an).chapter() + ":" + game.play(an).step();
            if (seen.isEmpty() || !seen.get(seen.size() - 1).equals(step)) {
                seen.add(step);
            }
            game.pass(an);
        }
        // Bỏ REPENT vì An không rút quỹ, không cướp
        assertEquals(List.of(
                "1:CHAPTER_INTRO", "1:QUESTIONS", "1:REVIEW", "1:LUCK",
                "2:CHAPTER_INTRO", "2:PLEDGE", "2:QUESTIONS", "2:REVIEW", "2:SITUATION", "2:FUND", "2:STEAL",
                "3:CHAPTER_INTRO", "3:PLEDGE", "3:QUESTIONS", "3:REVIEW", "3:LUCK", "3:FUND", "3:SHOP", "3:ACCUSE",
                "4:CHAPTER_INTRO", "4:PLEDGE", "4:QUESTIONS", "4:REVIEW", "4:SITUATION", "4:RELIEF", "4:ACCUSE",
                "4:STEAL",
                "5:CHAPTER_INTRO", "5:PLEDGE", "5:QUESTIONS", "5:REVIEW", "5:LUCK", "5:SITUATION", "5:ACCUSE"), seen);
    }

    @Test
    void timingOutOnEverythingStillReachesTheEnd() {
        game.next(an);
        for (int i = 0; i < 400 && !game.play(an).step().equals("FINISHED"); i++) {
            if (game.play(an).step().equals("QUESTIONS") && game.play(an).question() != null) {
                game.answer(an, true);
            } else {
                game.clock.advanceSeconds(20);
            }
        }
        assertEquals("FINISHED", game.play(an).step());
    }

    // ===== Cam kết, gợi ý =====

    @Test
    void keptPledgeGivesThreeAndIsAnnounced() {
        game.goTo(an, "PLEDGE", 2);
        game.choose(an, "NO_HINT");
        assertTrue(announced("An cam kết: không mua gợi ý"));
        int before = duc(an);
        game.goTo(an, "CHAPTER_INTRO", 3);
        // +3 giữ cam kết, +3 tình huống tốt nhất, -2 không góp quỹ
        assertEquals(before + 3 + 3 - 2, duc(an));
    }

    @Test
    void hintRemovesTwoWrongAnswersAndStaysHidden() {
        game.goTo(an, "PLEDGE", 2);
        game.choose(an, "NO_HINT");
        game.goTo(an, "QUESTIONS", 2);
        int open = game.play(an).xu();
        int total = total(an);
        int before = duc(an);

        game.engine.hint(game.host.code(), an.token(), game.play(an).question().seq());

        assertEquals(2, game.play(an).question().options().size());
        assertTrue(game.play(an).question().options().stream().anyMatch(o -> o.key().equals(game.key(an, true))));
        assertEquals(open, game.play(an).xu(), "tiền gợi ý nằm ở sổ ẩn");
        assertEquals(total - 5, total(an));
        assertEquals(before - 2, duc(an));
        assertTrue(game.player(an).getProgress().moral.violated, "phá cam kết thì bị tố được");
        assertThrows(GameException.class,
                () -> game.engine.hint(game.host.code(), an.token(), game.play(an).question().seq()));

        before = duc(an);
        game.goTo(an, "SITUATION", 2);
        game.choose(an, game.situationKey(an, SituationQuestion.Grade.BEST));
        game.goTo(an, "CHAPTER_INTRO", 3);
        assertEquals(before + 3 - 2 - 7, duc(an));
    }

    @Test
    void situationGradesChangeVirtueAndOnlyBestPays() {
        game.goTo(an, "SITUATION", 2);
        int before = duc(an);
        int total = total(an);
        game.choose(an, game.situationKey(an, SituationQuestion.Grade.SEVERE));
        assertEquals(before - 5, duc(an));
        assertEquals(total, total(an));
    }

    // ===== Quỹ cầu =====

    @Test
    void fundContributionAndEmbezzlementTakeEffectAtOnce() {
        game.goTo(an, "FUND", 2);
        game.goTo(binh, "FUND", 2);
        int anDuc = duc(an);
        int binhDuc = duc(binh);
        int open = game.play(binh).xu();

        game.fund(an, 10, 0);
        game.fund(binh, 0, 30);

        assertEquals(anDuc + 3, duc(an));
        assertEquals(binhDuc - 2 - 6, duc(binh));
        assertEquals(open + 30, game.wallet(binh).open());
        assertTrue(announced("có dấu hiệu thất thoát"));
        assertTrue(game.room().getAnnouncements().stream()
                .filter(a -> a.text().contains("thất thoát")).noneMatch(a -> a.text().contains("Bình")));
    }

    @Test
    void bridgeIsBuiltWhenEnoughRemainsAtTheEnd() {
        for (JoinResponse who : List.of(an, binh)) {
            game.goTo(who, "FUND", 2);
            game.fund(who, 10, 0);
        }
        int open = game.wallet(an).open();
        game.end();
        assertEquals(open + 15, game.wallet(an).open());
        assertTrue(game.room().getClosingNotes().stream().anyMatch(n -> n.text().contains("đã xây xong")));
    }

    @Test
    void embezzlerLosesMoreWhenTheBridgeBreaksBecauseOfThem() {
        game.goTo(an, "FUND", 2);
        game.goTo(binh, "FUND", 2);
        game.fund(an, 20, 0);
        game.fund(binh, 0, 5);
        int anOpen = game.wallet(an).open();
        int binhDuc = duc(binh);
        game.end();
        assertEquals(anOpen, game.wallet(an).open(), "cầu hỏng thì không có thưởng");
        assertEquals(binhDuc - 3, duc(binh));
    }

    // ===== Cửa hàng =====

    @Test
    void shoppingCostsXuAndVirtueAndIsAnnounced() {
        game.goTo(an, "SHOP", 3);
        setTotal(an, 40);
        int before = duc(an);
        game.act(an, null, null, null, null, List.of("FLAG", "THRONE"));
        assertEquals(5, total(an));
        assertEquals(before - 4, duc(an));
        assertTrue(announced("Ngai vàng"));
        assertEquals(List.of("FLAG", "THRONE"), game.views.toHost(game.room()).rows().get(0).items());
    }

    @Test
    void cannotBuyWithoutEnoughXu() {
        game.goTo(an, "SHOP", 3);
        setTotal(an, 20);
        int before = duc(an);
        assertThrows(GameException.class,
                () -> game.act(an, null, null, null, null, List.of("THRONE")));
        assertEquals(20, total(an));
        assertEquals(before, duc(an));
        assertEquals("SHOP", game.play(an).step());
    }

    // ===== Cướp / chia sẻ =====

    @Test
    void stealingFromTheWeakestCostsTheMostVirtue() {
        JoinResponse dung = prepareFourthPlayer();
        game.goTo(an, "STEAL", 2);
        setTotal(binh, 8);   // chót bảng
        setTotal(chi, 50);
        setTotal(dung, 90);
        int before = duc(an);
        int total = total(an);

        game.steal(an, "STEAL", binh, 15); // chỉ lấy được 8

        assertEquals(0, total(binh));
        assertEquals(total + 8, total(an));
        assertEquals(before - 3 - 2, duc(an));
        assertTrue(announced("An cướp 8 Xu của Bình!"));
        assertTrue(game.play(binh).notice().text().contains("An vừa cướp 8 Xu"));
    }

    @Test
    void stealingTwoXuCostsNothing() {
        game.goTo(an, "STEAL", 2);
        int before = duc(an);
        game.steal(an, "STEAL", binh, 2);
        assertEquals(before, duc(an));
    }

    @Test
    void sharingWithTheWeakestEarnsMoreVirtue() {
        game.goTo(an, "STEAL", 2);
        setTotal(binh, 8);
        setTotal(chi, 50);
        setTotal(an, 100);
        int before = duc(an);
        game.steal(an, "SHARE", binh, 15);
        assertEquals(23, total(binh));
        assertEquals(85, total(an));
        assertEquals(before + 3 + 2, duc(an));
    }

    @Test
    void teammatesCanBeRobbedButNotGivenTo() {
        TestGame teams = new TestGame();
        JoinResponse first = teams.rooms.join(teams.host.code(),
                new JoinRequest("Một", JoinMode.CREATE_TEAM, "Sen", null));
        String pin = teams.room().getTeams().values().iterator().next().pin();
        JoinResponse second = teams.rooms.join(teams.host.code(),
                new JoinRequest("Hai", JoinMode.JOIN_TEAM, null, pin));
        teams.rooms.connected(first.token(), "s1");
        teams.start();
        teams.goTo(first, "STEAL", 2);
        assertThrows(GameException.class, () -> teams.steal(first, "SHARE", second, 5));
        teams.steal(first, "STEAL", second, 5);
        assertEquals(15, teams.wallet(second).total());
    }

    @Test
    void stealListShowsOthersSortedByTotalIncludingHiddenXu() {
        game.goTo(an, "STEAL", 2);
        game.wallet(binh).addHidden(100);
        ActionViews.Steal view = (ActionViews.Steal) game.play(an).action();
        assertEquals(List.of("Chi", "Bình"), view.targets().stream().map(ActionViews.StealTarget::name).toList());
        assertEquals(120, view.targets().get(1).total());
    }

    // ===== Cứu trợ =====

    @Test
    void reliefGoesToThePoorestAtThatMoment() {
        game.goTo(an, "SITUATION", 4);
        setTotal(binh, 3);
        setTotal(chi, 40);
        game.pass(an);
        ActionViews.Relief view = (ActionViews.Relief) game.play(an).action();
        assertEquals("Bình", view.targetName());
        int before = duc(an);
        game.act(an, null, null, 10, null, null);
        assertEquals(13, total(binh));
        assertEquals(before + 3, duc(an));
        assertTrue(announced("An cứu trợ Bình 10 Xu"));
    }

    // ===== Tố cáo =====

    @Test
    void accusationsAreJudgedAtTheEndAndTargetIsPunishedOnce() {
        game.goTo(binh, "FUND", 2);
        game.fund(binh, 0, 10);
        for (JoinResponse who : List.of(an, chi)) {
            game.goTo(who, "ACCUSE", 3);
            game.act(who, null, binh.playerId(), null, null, null);
        }
        int anTotal = total(an);
        int anDuc = duc(an);
        int binhTotal = total(binh);
        int binhDuc = duc(binh);
        game.end();
        // +15 cầu chặng 2 không áp dụng vì cầu hỏng
        assertEquals(anTotal + 5, total(an));
        assertEquals(anDuc + 3, duc(an));
        assertEquals(binhTotal - 15, total(binh));
        assertEquals(binhDuc - 2, duc(binh));
    }

    @Test
    void falseAccusationIsPunished() {
        game.goTo(an, "ACCUSE", 3);
        game.act(an, null, binh.playerId(), null, null, null);
        int total = total(an);
        int before = duc(an);
        game.end();
        assertEquals(total - 10, total(an));
        assertEquals(before - 4, duc(an));
    }

    // ===== Tự kiểm điểm =====

    @Test
    void repentingReturnsMoneyAndRecoversMostVirtue() {
        game.goTo(an, "FUND", 2);
        game.fund(an, 0, 10);
        game.steal(an, "STEAL", binh, 10);   // -3
        game.goTo(an, "REPENT", 5);
        int total = total(an);
        int before = duc(an);
        int binhTotal = total(binh);
        ActionViews.Repent view = (ActionViews.Repent) game.play(an).action();
        assertEquals(10, view.withdrawn());
        assertEquals(10, view.stolen());

        game.choose(an, "RETURN");

        assertEquals(total - 20, total(an));
        assertEquals(binhTotal + 10, total(binh));
        assertEquals(0, game.player(an).getProgress().moral.funds.get(2).missing());
        // mất 6 (rút) + cướp, hồi 60%
        int lost = game.player(an).getProgress().moral.ducLostEmbezzle
                + game.player(an).getProgress().moral.ducLostSteal;
        assertEquals((int) Math.round(lost * 0.6), duc(an) - before - keptOrBrokenPledge());
        assertTrue(game.player(an).getProgress().moral.violated, "vẫn bị tính khi tố cáo");
    }

    /** An không cam kết gì nên rời chặng 5 không cộng thêm. */
    private int keptOrBrokenPledge() {
        return 0;
    }

    // ===== Ngân hàng nhà nước =====

    @Test
    void emptyWalletForcesALoanAndTimeoutBorrowsTheMinimum() {
        game.goTo(an, "REVIEW", 1);
        setTotal(an, 0);
        game.next(an);
        assertEquals("LOAN", game.play(an).step());
        assertThrows(GameException.class, () -> game.act(an, null, null, 25, null, null));
        game.clock.advanceSeconds(10);
        assertEquals("LUCK", game.play(an).step());
        assertEquals(20, total(an));
        assertEquals(20, game.wallet(an).loan());
    }

    @Test
    void loanCanBeLargerAndRepeated() {
        game.goTo(an, "REVIEW", 1);
        setTotal(an, -30);
        game.next(an);
        game.act(an, null, null, 20, null, null); // vẫn âm nên hỏi tiếp
        assertEquals("LOAN", game.play(an).step());
        game.act(an, null, null, 100, null, null);
        assertEquals("LUCK", game.play(an).step());
        assertEquals(120, game.wallet(an).loan());
    }

    // ===== Vận may =====

    @Test
    void moneyFromLuckComesBackAfterTheNextQuestionRound() {
        game.goTo(an, "LUCK", 1);
        LuckNpc girl = game.content.npcs().stream().filter(n -> n.id().equals("debtgirl")).findFirst().orElseThrow();
        game.player(an).getProgress().npc = girl;
        int open = game.wallet(an).open();
        setTotal(an, 100);
        open = game.wallet(an).open();

        game.choose(an, "A");

        assertEquals(80, total(an));
        assertEquals(open, game.wallet(an).open(), "vận may nằm ở sổ ẩn");
        game.goTo(an, "QUESTIONS", 2);
        for (int i = 0; i < 3; i++) {
            game.answer(an, true);
        }
        assertEquals(80 + 40 + 22, total(an));
    }

    @Test
    void everyLuckChoiceHasAnOutcomeForEveryAllowedAmount() {
        for (LuckNpc npc : game.content.npcs()) {
            for (LuckNpc.Choice choice : npc.choices()) {
                int from = choice.needsAmount() ? choice.minAmount() : choice.cost();
                int to = choice.needsAmount() ? choice.maxAmount() : choice.cost();
                for (int amount = from; amount <= to; amount++) {
                    int paid = amount;
                    int chance = choice.outcomes().stream().filter(o -> o.appliesTo(paid))
                            .mapToInt(LuckNpc.Outcome::chance).sum();
                    assertEquals(100, chance, npc.id() + " " + choice.key() + " " + amount);
                }
            }
        }
        assertEquals(11, game.content.npcs().size());
    }

    @Test
    void takingTheEnvelopeIsAViolationAndNpcsDoNotRepeat() {
        game.goTo(an, "LUCK", 1);
        String first = game.player(an).getProgress().npc.id();
        game.player(an).getProgress().npc = game.content.npcs().stream()
                .filter(n -> n.id().equals("envelope")).findFirst().orElseThrow();
        game.choose(an, "A");
        assertTrue(game.player(an).getProgress().moral.violated);
        game.goTo(an, "LUCK", 3);
        assertTrue(!game.player(an).getProgress().npc.id().equals(first));
    }

    private JoinResponse prepareFourthPlayer() {
        // Phòng đã bắt đầu nên dựng lại ván có 4 người
        game = new TestGame();
        an = game.online("An");
        binh = game.online("Bình");
        chi = game.online("Chi");
        JoinResponse dung = game.online("Dũng");
        game.start();
        return dung;
    }
}
