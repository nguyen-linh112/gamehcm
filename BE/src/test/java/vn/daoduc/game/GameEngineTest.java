package vn.daoduc.game;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.dto.PlayView;
import vn.daoduc.game.model.RoomStatus;
import vn.daoduc.game.service.GameException;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameEngineTest {

    private TestGame game;
    private JoinResponse an;
    private JoinResponse binh;

    @BeforeEach
    void setUp() {
        game = new TestGame();
        an = game.online("An");
        binh = game.online("Bình");
        game.start();
    }

    /** Qua màn luật và màn giới thiệu chặng 1 để tới câu hỏi đầu tiên. */
    private void toFirstQuestion(JoinResponse player) {
        game.next(player);
        game.next(player);
    }

    @Test
    void everyoneStartsAtRulesWithStartingXu() {
        PlayView play = game.play(an);
        assertEquals("RULES", play.step());
        assertEquals(20, play.xu());
    }

    @Test
    void eachPlayerMovesAtOwnPace() {
        toFirstQuestion(an);
        assertEquals("QUESTIONS", game.play(an).step());
        assertEquals("RULES", game.play(binh).step());
    }

    @Test
    void answeringEverythingCorrectlyGives220OpenXuFromQuestions() {
        game.next(an);
        for (int chapter = 1; chapter <= 5; chapter++) {
            game.goTo(an, "QUESTIONS", chapter);
            for (int i = 0; i < 3; i++) {
                game.answer(an, true);
            }
            assertEquals("REVIEW", game.play(an).step());
            assertEquals(3, game.play(an).review().size());
        }
        game.goTo(an, "FINISHED", 0);
        // 20 vốn + 5 chặng x (3 câu x 10 + 10)
        assertEquals(20 + 5 * (3 * 10 + 10), game.play(an).xu());
    }

    @Test
    void wrongAnswerLocksForSixSecondsThenGivesAnotherQuestion() {
        toFirstQuestion(an);
        String first = game.play(an).question().text();
        game.answer(an, false);
        assertTrue(game.play(an).locked());
        assertNull(game.play(an).question());
        assertNull(game.play(an).review());
        game.clock.advanceSeconds(5.9);
        assertNull(game.play(an).question());
        game.clock.advanceSeconds(0.2);
        assertNotNull(game.play(an).question());
        assertFalse(first.equals(game.play(an).question().text()));
        assertEquals(20, game.play(an).xu());
    }

    @Test
    void missedQuestionsReturnOnlyAfterThePoolRunsOut() {
        toFirstQuestion(an);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 8; i++) {
            assertTrue(seen.add(game.play(an).question().text()), "câu bị lặp khi kho còn câu mới");
            game.answer(an, false);
            game.clock.advanceSeconds(6);
        }
        assertTrue(seen.contains(game.play(an).question().text()));
    }

    @Test
    void runningOutOfTimeCountsAsWrong() {
        toFirstQuestion(an);
        game.clock.advanceSeconds(15);
        PlayView play = game.play(an);
        assertTrue(play.locked());
        assertTrue(play.lastResult().timedOut());
    }

    @Test
    void staleOrDoubleAnswerIsRejected() {
        toFirstQuestion(an);
        int seq = game.play(an).question().seq();
        game.answer(an, true);
        assertThrows(GameException.class,
                () -> game.engine.answer(game.host.code(), an.token(), seq, "A"));
        assertEquals(30, game.play(an).xu());
    }

    @Test
    void introAndReviewMoveOnByThemselves() {
        game.next(an);
        game.clock.advanceSeconds(6);
        assertEquals("QUESTIONS", game.play(an).step());
        for (int i = 0; i < 3; i++) {
            game.answer(an, true);
        }
        game.clock.advanceSeconds(20);
        assertEquals("LUCK", game.play(an).step());
        game.clock.advanceSeconds(15);
        assertEquals("CHAPTER_INTRO", game.play(an).step());
        assertEquals(2, game.play(an).chapter());
    }

    @Test
    void doubleClickOnNextDoesNotSkipTwoScreens() {
        game.engine.next(game.host.code(), an.token(), 0);
        game.engine.next(game.host.code(), an.token(), 0);
        assertEquals("CHAPTER_INTRO", game.play(an).step());
    }

    @Test
    void questionScreenNeverContainsTheAnswer() throws JsonProcessingException {
        toFirstQuestion(an);
        game.answer(an, false);
        String locked = game.json.writeValueAsString(game.play(an));
        game.clock.advanceSeconds(6);
        String asking = game.json.writeValueAsString(game.play(an));
        for (String payload : new String[]{locked, asking}) {
            assertFalse(payload.contains("correctKey"), payload);
            assertFalse(payload.contains("explanation"), payload);
            assertFalse(payload.contains("correctAnswer"), payload);
        }
    }

    @Test
    void pauseFreezesTimersAndBlocksAnswers() {
        toFirstQuestion(an);
        game.clock.advanceSeconds(10);
        game.engine.pause(game.host.code(), game.host.hostToken());
        assertEquals(5000L, game.play(an).remainingMs());
        game.clock.advanceSeconds(100);
        assertNotNull(game.play(an).question());
        assertThrows(GameException.class, () -> game.answer(an, true));
        game.engine.resume(game.host.code(), game.host.hostToken());
        game.clock.advanceSeconds(4.9);
        assertNotNull(game.play(an).question());
        game.clock.advanceSeconds(0.2);
        assertTrue(game.play(an).locked());
    }

    @Test
    void offlinePlayerLosesAtMostOneQuestionAndContinuesAfterReconnect() {
        toFirstQuestion(an);
        game.rooms.disconnected(an.token(), "s-" + an.playerId());
        game.clock.advanceSeconds(600);
        assertNull(game.play(an).question());
        assertEquals(1, game.player(an).getProgress().chapterAnswers.size());
        game.rooms.connected(an.token(), "s-moi");
        assertNotNull(game.play(an).question());
    }

    @Test
    void endStopsTheGameAndKeepsWhereEveryoneWas() {
        toFirstQuestion(an);
        game.answer(an, true);
        game.engine.end(game.host.code(), game.host.hostToken());
        assertEquals(RoomStatus.ENDED, game.room().getStatus());
        assertEquals(0, game.clock.pending());
        assertEquals("QUESTIONS", game.play(an).step());
        assertEquals(30, game.play(an).xu());
        assertThrows(GameException.class, () -> game.next(binh));
    }

    @Test
    void onlyHostControlsTheGame() {
        assertThrows(GameException.class, () -> game.engine.pause(game.host.code(), an.token()));
        assertThrows(GameException.class, () -> game.engine.end(game.host.code(), an.token()));
    }

    @Test
    void kickingAPlayerCancelsTheirTimer() {
        toFirstQuestion(an);
        game.rooms.kick(game.host.code(), game.host.hostToken(), an.playerId());
        assertEquals(0, game.clock.pending());
    }

    @Test
    void hostSeesProgressAndPublicXu() {
        toFirstQuestion(an);
        game.answer(an, true);
        var row = game.views.toHost(game.room()).rows().get(0);
        assertEquals(1, row.chapter());
        assertEquals(1, row.correct());
        assertEquals(30, row.xu());
        assertFalse(row.finished());
    }
}
