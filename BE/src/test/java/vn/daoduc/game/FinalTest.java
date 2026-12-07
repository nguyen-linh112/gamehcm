package vn.daoduc.game;

import org.junit.jupiter.api.Test;
import vn.daoduc.game.dto.FinalViews;
import vn.daoduc.game.dto.JoinMode;
import vn.daoduc.game.dto.JoinRequest;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.model.FinalResult;
import vn.daoduc.game.model.FinalStage;
import vn.daoduc.game.model.LogEntry;
import vn.daoduc.game.model.Wallet;
import vn.daoduc.game.service.GameException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Điểm cuối, chia đội, xếp hạng và các màn lật. */
class FinalTest {

    private final TestGame game = new TestGame();

    private JoinResponse team(String name, JoinMode mode, String teamName, String pin) {
        JoinResponse joined = game.rooms.join(game.host.code(), new JoinRequest(name, mode, teamName, pin));
        game.rooms.connected(joined.token(), "s-" + joined.playerId());
        return joined;
    }

    private void reveal(FinalStage stage) {
        game.engine.reveal(game.host.code(), game.host.hostToken(), stage);
    }

    private void revealUpTo(FinalStage last) {
        for (FinalStage stage : FinalStage.values()) {
            if (stage != FinalStage.XU && stage.ordinal() <= last.ordinal()) {
                reveal(stage);
            }
        }
    }

    private FinalResult.PlayerResult result(JoinResponse who) {
        return game.room().finalResult.player(who.playerId());
    }

    /** Đặt ví về đúng số cần thử: tổng Xu và điểm Đức. */
    private void set(JoinResponse who, int total, int duc) {
        Wallet wallet = game.wallet(who);
        wallet.addOpen(total - wallet.total());
        wallet.addDuc(duc - wallet.duc());
    }

    // ===== Công thức =====

    @Test
    void coefficientIsClampedBetweenZeroPointThreeAndOneAndAHalf() {
        assertEquals(1.0, game.scoring.coefficient(0));
        assertEquals(1.2, game.scoring.coefficient(10));
        assertEquals(0.8, game.scoring.coefficient(-10));
        assertEquals(1.5, game.scoring.coefficient(80));
        assertEquals(0.3, game.scoring.coefficient(-100));
    }

    @Test
    void titlesFollowTheThresholds() {
        assertEquals("Ngọc sáng", game.scoring.title(15));
        assertEquals("Ngọc đang mài", game.scoring.title(14));
        assertEquals("Ngọc đang mài", game.scoring.title(5));
        assertEquals("Đá thô", game.scoring.title(4));
        assertEquals("Đá thô", game.scoring.title(-5));
        assertEquals("Ngọc vẩn đục", game.scoring.title(-6));
    }

    @Test
    void debtIsNotShrunkByLowVirtue() {
        assertEquals(80, game.scoring.personalScore(100, -10));
        assertEquals(-40, game.scoring.personalScore(-40, -30));
        assertEquals(0, game.scoring.personalScore(0, 20));
    }

    @Test
    void teamPoolsScoresSplitsEvenlyAndPaysTheFee() {
        assertEquals(98, game.scoring.share(List.of(144, 90, 88, 90)));
        assertEquals(50, game.scoring.share(List.of(50)));
    }

    // ===== Chốt sổ =====

    @Test
    void loanIsRepaidWithTenPercentInterest() {
        JoinResponse an = game.online("An");
        game.online("Bình");
        game.start();
        game.wallet(an).borrow(30);
        game.end();
        assertEquals(30, result(an).loan());
        assertEquals(3, result(an).interest());
        assertEquals(game.wallet(an).total() - 33, result(an).net());
    }

    @Test
    void publicBoardKeepsXuFromBeforeTheFundIsSettled() {
        JoinResponse an = game.online("An");
        JoinResponse binh = game.online("Bình");
        game.start();
        for (JoinResponse who : List.of(an, binh)) {
            game.goTo(who, "FUND", 2);
            game.fund(who, 10, 0);
        }
        int open = game.wallet(an).open();
        game.end();

        FinalResult.PlayerResult mine = result(an);
        assertEquals(open, mine.publicXu());
        assertEquals(15, mine.closingXu(), "thưởng xây cầu nằm ở phần chốt cuối ván");
        assertEquals(mine.net(),
                mine.publicXu() + mine.hiddenXu() + mine.closingXu() - mine.loan() - mine.interest());
        assertEquals(open, game.play(an).xu());
        assertEquals(open, game.views.toHost(game.room()).rows().get(0).xu());
    }

    @Test
    void historyExplainsEveryXuAndEveryVirtuePoint() {
        List<JoinResponse> players = new ArrayList<>();
        for (String name : new String[]{"An", "Bình", "Chi", "Dũng"}) {
            players.add(game.online(name));
        }
        game.start();
        JoinResponse an = players.get(0);
        game.goTo(an, "QUESTIONS", 1);
        game.engine.hint(game.host.code(), an.token(), game.play(an).question().seq());
        for (JoinResponse who : players) {
            JoinResponse next = players.get((players.indexOf(who) + 1) % 4);
            game.goTo(who, "PLEDGE", 2);
            game.choose(who, "NO_STEAL");
            game.goTo(who, "FUND", 2);
            game.fund(who, 5, 10);
            game.steal(who, "STEAL", next, 5);
            game.goTo(who, "ACCUSE", 3);
            game.act(who, null, next.playerId(), null, null, null);
            game.goTo(who, "REPENT", 5);
            game.choose(who, who == an ? "RETURN" : "KEEP");
            game.goTo(who, "FINISHED", 0);
        }
        game.end();
        for (JoinResponse who : players) {
            Wallet wallet = game.wallet(who);
            assertEquals(wallet.total(),
                    game.config.startingXu() + wallet.log().stream().mapToInt(LogEntry::xu).sum());
            assertEquals(wallet.duc(), wallet.log().stream().mapToInt(LogEntry::duc).sum());
        }
    }

    // ===== Xếp hạng =====

    @Test
    void aTeamWithAnUnfinishedMemberGoesToTheSecondBoard() {
        JoinResponse an = team("An", JoinMode.CREATE_TEAM, "Sen", null);
        String pin = game.views.toPrivate(game.room(), game.player(an)).teamPin();
        JoinResponse binh = team("Bình", JoinMode.JOIN_TEAM, null, pin);
        JoinResponse chi = game.online("Chi");
        game.start();
        game.goTo(an, "FINISHED", 0);
        game.goTo(chi, "FINISHED", 0);
        set(an, 100, 0);
        set(binh, 60, 0);
        set(chi, 10, 0);
        game.end();

        FinalResult result = game.room().finalResult;
        assertEquals(1, result.finished().size());
        assertEquals(List.of(chi.playerId()), result.finished().get(0).playerIds());
        FinalResult.Entry lotus = result.unfinished().get(0);
        assertEquals("Sen", lotus.teamName());
        assertEquals(75, lotus.finalXu(), "(100 + 60) / 2 − 5");
        assertEquals(75, result(an).finalXu());
        assertEquals(75, result(binh).finalXu());
    }

    @Test
    void tiesAreBrokenByVirtueThenJoinOrderAndRankChangesAreKept() {
        JoinResponse an = game.online("An");
        JoinResponse binh = game.online("Bình");
        JoinResponse chi = game.online("Chi");
        game.start();
        set(an, 120, -10);   // 120 × 0.8 = 96
        set(binh, 96, 0);    // 96, Đức cao hơn An
        set(chi, 96, 0);     // như Bình nhưng vào sau
        game.end();

        List<FinalResult.Entry> board = game.room().finalResult.unfinished();
        assertEquals(List.of(binh.playerId(), chi.playerId(), an.playerId()),
                board.stream().map(e -> e.playerIds().get(0)).toList());
        assertEquals(1, board.get(2).publicRank(), "An đứng đầu nếu chỉ nhìn Xu");
        assertEquals(3, board.get(2).rank());
    }

    // ===== Lật từng màn =====

    @Test
    void eachStageOnlySendsWhatHasBeenRevealed() {
        JoinResponse an = game.online("An");
        game.online("Bình");
        game.start();
        game.goTo(an, "FINISHED", 0);
        game.end();

        FinalViews.Host view = game.views.toHost(game.room()).finale();
        assertEquals("XU", view.stage());
        assertNull(view.players().get(0).net());
        assertNull(view.players().get(0).duc());
        assertNull(view.notes());
        assertNull(game.views.toPrivate(game.room(), game.player(an)).result());

        reveal(FinalStage.VIRTUE); // nhảy cóc thì bỏ qua
        assertEquals("XU", game.views.toHost(game.room()).finale().stage());

        reveal(FinalStage.LEDGER);
        view = game.views.toHost(game.room()).finale();
        assertNotNull(view.players().get(0).net());
        assertNull(view.players().get(0).duc());

        reveal(FinalStage.VIRTUE);
        view = game.views.toHost(game.room()).finale();
        assertNotNull(view.players().get(0).duc());
        assertNotNull(view.players().get(0).title());
        assertNull(view.finished());
        assertNull(game.views.toPrivate(game.room(), game.player(an)).result());

        reveal(FinalStage.RANKING);
        view = game.views.toHost(game.room()).finale();
        assertNotNull(view.players().get(0).history());
        assertNull(view.recap());
        FinalViews.Mine mine = game.views.toPrivate(game.room(), game.player(an)).result();
        assertTrue(mine.finished());
        assertEquals(1, mine.rank());
        assertTrue(mine.history().stream().anyMatch(h -> h.text().equals("Trả lời đúng 3 câu hỏi")));

        reveal(FinalStage.RECAP);
        assertNotNull(game.views.toHost(game.room()).finale().recap());
    }

    @Test
    void onlyTheHostCanRevealAndOnlyAfterTheEnd() {
        JoinResponse an = game.online("An");
        game.online("Bình");
        game.start();
        assertThrows(GameException.class, () -> reveal(FinalStage.LEDGER));
        game.end();
        assertThrows(GameException.class,
                () -> game.engine.reveal(game.host.code(), an.token(), FinalStage.LEDGER));
    }

    // ===== Nhìn lại =====

    @Test
    void recapTellsTheMostStrikingThingsAndStaysShort() {
        List<JoinResponse> players = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            players.add(game.online("Bạn " + i));
        }
        game.start();
        for (JoinResponse who : players) {
            JoinResponse next = players.get((players.indexOf(who) + 1) % 8);
            game.goTo(who, "FUND", 2);
            game.fund(who, 0, 10);
            game.steal(who, "STEAL", next, 5);
        }
        game.goTo(players.get(0), "REPENT", 5);
        game.choose(players.get(0), "RETURN");
        game.end();

        List<FinalResult.RecapLine> recap = game.room().finalResult.recap();
        assertTrue(recap.size() <= game.config.scoring().recapLines());
        assertTrue(recap.stream().anyMatch(l -> !l.good() && l.text().contains("quỹ xây cầu")));
        assertTrue(recap.stream().anyMatch(l -> l.good() && l.text().contains("tự kiểm điểm")));
        assertTrue(recap.stream().allMatch(l -> l.a() != null && l.text().contains("{a}")));
    }
}
