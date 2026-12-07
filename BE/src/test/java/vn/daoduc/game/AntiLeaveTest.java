package vn.daoduc.game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.service.GameException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Chống rời màn hình. */
class AntiLeaveTest {

    private TestGame game;
    private JoinResponse an;

    @BeforeEach
    void setUp() {
        game = new TestGame();
        an = game.online("An");
        game.online("Bình");
        game.start();
        game.next(an);
        game.next(an); // đang ở câu hỏi chặng 1
    }

    private void away(boolean fullscreen) {
        game.engine.away(game.host.code(), an.token(), fullscreen);
    }

    private void back() {
        game.engine.back(game.host.code(), an.token());
    }

    private boolean ejected() {
        return game.play(an).ejected();
    }

    @Test
    void leavingFullscreenCostsXuAndVirtueAtOnce() {
        away(true);
        assertEquals(17, game.wallet(an).total());
        assertEquals(20, game.wallet(an).open(), "phạt nằm ở sổ ẩn");
        assertEquals(-3, game.wallet(an).duc());
        assertTrue(game.play(an).away().violating());
        away(true); // đang đếm ngược thì không phạt chồng
        away(false);
        assertEquals(-3, game.wallet(an).duc());
    }

    @Test
    void comingBackWithinSevenSecondsKeepsPlaying() {
        away(true);
        game.clock.advanceSeconds(6.9);
        back();
        game.clock.advanceSeconds(30);
        assertFalse(ejected());
    }

    @Test
    void notComingBackEndsTheRun() {
        away(true);
        game.clock.advanceSeconds(7);
        assertTrue(ejected());
        assertThrows(GameException.class, () -> game.next(an));
        game.clock.advanceSeconds(600);
        assertEquals("QUESTIONS", game.play(an).step());
        assertTrue(game.views.toHost(game.room()).rows().get(0).ejected());
    }

    @Test
    void shortlyLeavingThePageIsForgiven() {
        away(false);
        game.clock.advanceSeconds(2.9);
        back();
        game.clock.advanceSeconds(30);
        assertEquals(0, game.wallet(an).duc());
        assertFalse(ejected());
    }

    @Test
    void leavingThePageForThreeSecondsCounts() {
        away(false);
        game.clock.advanceSeconds(3);
        assertEquals(-3, game.wallet(an).duc());
        game.clock.advanceSeconds(7);
        assertTrue(ejected());
    }

    @Test
    void pauseFreezesTheCountdownAndIgnoresNewLeaves() {
        away(true);
        game.clock.advanceSeconds(5);
        game.engine.pause(game.host.code(), game.host.hostToken());
        game.clock.advanceSeconds(100);
        assertFalse(ejected());
        game.engine.resume(game.host.code(), game.host.hostToken());
        game.clock.advanceSeconds(1.9);
        assertFalse(ejected());
        game.clock.advanceSeconds(0.2);
        assertTrue(ejected());
    }

    @Test
    void leavingDuringPauseIsNotCounted() {
        game.engine.pause(game.host.code(), game.host.hostToken());
        away(true);
        assertEquals(0, game.wallet(an).duc());
    }

    @Test
    void losingTheNetworkAloneIsNotCounted() {
        game.rooms.disconnected(an.token(), "s-" + an.playerId());
        game.clock.advanceSeconds(60);
        assertEquals(0, game.wallet(an).duc());
        assertFalse(ejected());
    }

    @Test
    void nothingCountsBeforeThePlayerLeavesTheRulesScreen() {
        TestGame fresh = new TestGame();
        JoinResponse late = fresh.online("Trễ");
        fresh.online("Bạn");
        fresh.start();
        fresh.engine.away(fresh.host.code(), late.token(), false);
        fresh.engine.away(fresh.host.code(), late.token(), true);
        fresh.clock.advanceSeconds(600);
        assertEquals(0, fresh.wallet(late).duc());
        assertFalse(fresh.play(late).ejected());
    }

    @Test
    void finishedPlayersMayLeave() {
        game.goTo(an, "FINISHED", 0);
        int duc = game.wallet(an).duc();
        away(true);
        assertEquals(duc, game.wallet(an).duc());
    }
}
