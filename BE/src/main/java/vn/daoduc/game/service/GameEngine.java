package vn.daoduc.game.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.model.AnswerRecord;
import vn.daoduc.game.model.LastResult;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.PlayerProgress;
import vn.daoduc.game.model.Question;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.RoomStatus;
import vn.daoduc.game.model.Step;
import vn.daoduc.game.model.StepType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Bộ máy của ván chơi. Mỗi người đi theo tốc độ riêng, server giữ đồng hồ.
 * Mọi thay đổi đều nằm trong synchronized(room).
 */
@Service
public class GameEngine {

    private static final List<String> KEYS = List.of("A", "B", "C", "D");

    private final RoomRegistry registry;
    private final StateBroadcaster broadcaster;
    private final GameScheduler scheduler;
    private final QuestionBank bank;
    private final Journey journey;
    private final GameConfig config;
    private final Random random = new Random();

    public GameEngine(RoomRegistry registry, StateBroadcaster broadcaster, GameScheduler scheduler,
                      QuestionBank bank, Journey journey, GameConfig config) {
        this.registry = registry;
        this.broadcaster = broadcaster;
        this.scheduler = scheduler;
        this.bank = bank;
        this.journey = journey;
        this.config = config;
    }

    // ===== Người dẫn =====

    public void start(String code, String token) {
        Room room = requireRoom(code);
        synchronized (room) {
            requireHost(room, token);
            if (room.getStatus() != RoomStatus.LOBBY) {
                throw conflict("Ván đã bắt đầu.");
            }
            if (room.getPlayers().size() < config.minPlayersToStart()) {
                throw conflict("Cần ít nhất " + config.minPlayersToStart() + " người để bắt đầu.");
            }
            room.setStatus(RoomStatus.PLAYING);
            room.startedAt = scheduler.now();
            for (Player player : room.getPlayers().values()) {
                player.getProgress().xu = config.startingXu();
                enterStep(room, player, 0);
            }
            room.touch();
            broadcaster.broadcast(room);
        }
    }

    /** Tạm dừng: cất thời gian còn lại của từng người rồi hủy mọi đồng hồ. */
    public void pause(String code, String token) {
        Room room = requireRoom(code);
        synchronized (room) {
            requireHost(room, token);
            if (room.getStatus() != RoomStatus.PLAYING) {
                throw conflict("Trò chơi không ở trạng thái đang chạy.");
            }
            room.setStatus(RoomStatus.PAUSED);
            room.pausedAt = scheduler.now();
            for (Player player : room.getPlayers().values()) {
                PlayerProgress progress = player.getProgress();
                if (progress.deadline != null) {
                    progress.remainingWhenPaused = Math.max(0, progress.deadline - scheduler.now());
                    stopTimer(progress, true);
                }
            }
            room.touch();
            broadcaster.broadcast(room);
        }
    }

    public void resume(String code, String token) {
        Room room = requireRoom(code);
        synchronized (room) {
            requireHost(room, token);
            if (room.getStatus() != RoomStatus.PAUSED) {
                throw conflict("Trò chơi không tạm dừng.");
            }
            room.setStatus(RoomStatus.PLAYING);
            room.pausedTotal += scheduler.now() - room.pausedAt;
            for (Player player : room.getPlayers().values()) {
                if (player.getProgress().deadline != null) {
                    startTimer(room, player, player.getProgress().remainingWhenPaused);
                } else {
                    drawIfWaiting(room, player);
                }
            }
            room.touch();
            broadcaster.broadcast(room);
        }
    }

    /** Kết thúc: dừng hết, ai đang dở giữ nguyên chỗ đang đứng. */
    public void end(String code, String token) {
        Room room = requireRoom(code);
        synchronized (room) {
            requireHost(room, token);
            if (room.getStatus() != RoomStatus.PLAYING && room.getStatus() != RoomStatus.PAUSED) {
                throw conflict("Trò chơi chưa bắt đầu hoặc đã kết thúc.");
            }
            if (room.getStatus() == RoomStatus.PAUSED) {
                room.pausedTotal += scheduler.now() - room.pausedAt;
            }
            room.setStatus(RoomStatus.ENDED);
            room.endedAt = scheduler.now();
            for (Player player : room.getPlayers().values()) {
                stopTimer(player.getProgress(), false);
                player.getProgress().current = null;
                player.getProgress().locked = false;
            }
            room.touch();
            broadcaster.broadcast(room);
        }
    }

    // ===== Người chơi =====

    /** Bấm nút đi tiếp ở màn luật, màn giới thiệu chặng hoặc màn xem đáp án. */
    public void next(String code, String token, int stepIndex) {
        Room room = requireRoom(code);
        synchronized (room) {
            Player player = requirePlaying(room, token);
            PlayerProgress progress = player.getProgress();
            if (progress.stepIndex != stepIndex) {
                return; // đã sang màn khác rồi (bấm đúp, hoặc hết giờ tự chuyển)
            }
            StepType type = journey.get(stepIndex).type();
            if (type != StepType.RULES && type != StepType.CHAPTER_INTRO && type != StepType.REVIEW) {
                throw conflict("Màn này không bỏ qua được.");
            }
            enterStep(room, player, stepIndex + 1);
            room.touch();
            broadcaster.sendProgress(room, player);
        }
    }

    public void answer(String code, String token, int seq, String key) {
        Room room = requireRoom(code);
        synchronized (room) {
            Player player = requirePlaying(room, token);
            PlayerProgress progress = player.getProgress();
            if (progress.current == null || progress.questionSeq != seq) {
                throw conflict("Câu này đã đóng.");
            }
            if (key == null || !KEYS.contains(key)) {
                throw new GameException(HttpStatus.BAD_REQUEST, "Đáp án không hợp lệ.");
            }
            resolve(room, player, key);
            room.touch();
            broadcaster.sendProgress(room, player);
        }
    }

    // ===== Gọi từ RoomService (đang giữ synchronized(room)) =====

    /** Người vừa nối lại: nếu đang chờ câu mới thì phát câu. */
    public void onConnected(Room room, Player player) {
        if (room.getStatus() == RoomStatus.PLAYING) {
            drawIfWaiting(room, player);
        }
    }

    public void forget(Player player) {
        stopTimer(player.getProgress(), false);
    }

    // ===== Bên trong =====

    private void enterStep(Room room, Player player, int index) {
        PlayerProgress progress = player.getProgress();
        stopTimer(progress, false);
        progress.stepIndex = index;
        progress.current = null;
        progress.locked = false;
        Step step = journey.get(index);
        switch (step.type()) {
            case CHAPTER_INTRO -> {
                progress.correctInChapter = 0;
                progress.lastResult = null;
                startTimer(room, player, config.timers().chapterIntro() * 1000L);
            }
            case QUESTIONS -> {
                progress.correctInChapter = 0;
                progress.chapterAnswers.clear();
                progress.missed.clear();
                progress.queue.clear();
                progress.queue.addAll(shuffled(bank.chapter(step.chapter()).questions()));
                drawQuestion(room, player);
            }
            case REVIEW -> startTimer(room, player, config.timers().review() * 1000L);
            case RULES, FINISHED -> {
                // không tính giờ
            }
        }
    }

    private void drawQuestion(Room room, Player player) {
        PlayerProgress progress = player.getProgress();
        // Mất mạng thì chưa phát câu, tránh bị tính sai liên tục khi không nhìn thấy gì
        if (!player.isOnline()) {
            return;
        }
        // Dùng hết kho mới lấy lại các câu từng trả lời sai
        if (progress.queue.isEmpty()) {
            progress.queue.addAll(shuffled(progress.missed));
            progress.missed.clear();
        }
        Question question = progress.queue.poll();
        progress.current = question;
        List<String> order = new ArrayList<>(KEYS);
        if (question.shufflable()) {
            Collections.shuffle(order, random);
        }
        progress.optionOrder = order;
        progress.questionSeq++;
        startTimer(room, player, config.timers().question() * 1000L);
    }

    private void drawIfWaiting(Room room, Player player) {
        PlayerProgress progress = player.getProgress();
        if (journey.get(progress.stepIndex).type() == StepType.QUESTIONS
                && progress.current == null && !progress.locked) {
            drawQuestion(room, player);
        }
    }

    /** Chấm một câu. displayKey = null nghĩa là hết giờ. */
    private void resolve(Room room, Player player, String displayKey) {
        PlayerProgress progress = player.getProgress();
        Question question = progress.current;
        // Đổi chữ cái đang hiện (đã trộn) về khóa gốc trong questions.json
        String chosen = displayKey == null ? null : progress.optionOrder.get(KEYS.indexOf(displayKey));
        boolean correct = question.correctKey().equals(chosen);

        stopTimer(progress, false);
        progress.current = null;
        progress.chapterAnswers.add(new AnswerRecord(question, chosen, correct));

        if (!correct) {
            progress.missed.add(question);
            progress.locked = true;
            progress.lastResult = new LastResult(progress.questionSeq, false, chosen == null, 0);
            startTimer(room, player, config.timers().wrongLock() * 1000L);
            return;
        }

        progress.correctInChapter++;
        int gained = config.correctXu();
        boolean chapterDone = progress.correctInChapter >= config.correctNeeded();
        if (chapterDone) {
            gained += config.chapterCompleteXu();
        }
        progress.xu += gained;
        progress.lastResult = new LastResult(progress.questionSeq, true, false, gained);
        if (chapterDone) {
            enterStep(room, player, progress.stepIndex + 1);
        } else {
            drawQuestion(room, player);
        }
    }

    /** Hết giờ: việc phải làm phụ thuộc người đó đang ở đâu. */
    private void onTimeUp(Room room, Player player) {
        PlayerProgress progress = player.getProgress();
        if (journey.get(progress.stepIndex).type() != StepType.QUESTIONS) {
            enterStep(room, player, progress.stepIndex + 1);
        } else if (progress.current != null) {
            resolve(room, player, null);
        } else if (progress.locked) {
            progress.locked = false;
            stopTimer(progress, false);
            drawQuestion(room, player);
        }
    }

    private void startTimer(Room room, Player player, long millis) {
        PlayerProgress progress = player.getProgress();
        stopTimer(progress, false);
        int version = progress.timerVersion;
        progress.deadline = scheduler.now() + millis;
        progress.cancelTimer = scheduler.schedule(() -> {
            synchronized (room) {
                // Bỏ qua đồng hồ cũ, người đã bị đưa ra, hoặc ván đang dừng
                if (progress.timerVersion != version
                        || room.getStatus() != RoomStatus.PLAYING
                        || room.getPlayers().get(player.getId()) != player) {
                    return;
                }
                onTimeUp(room, player);
                broadcaster.sendProgress(room, player);
            }
        }, millis);
    }

    private void stopTimer(PlayerProgress progress, boolean keepDeadline) {
        progress.timerVersion++;
        if (progress.cancelTimer != null) {
            progress.cancelTimer.run();
            progress.cancelTimer = null;
        }
        if (!keepDeadline) {
            progress.deadline = null;
        }
    }

    private <T> List<T> shuffled(List<T> source) {
        List<T> copy = new ArrayList<>(source);
        Collections.shuffle(copy, random);
        return copy;
    }

    private Room requireRoom(String code) {
        return registry.find(code)
                .orElseThrow(() -> new GameException(HttpStatus.NOT_FOUND, "Không tìm thấy phòng."));
    }

    private void requireHost(Room room, String token) {
        if (!room.getHostToken().equals(token)) {
            throw new GameException(HttpStatus.FORBIDDEN, "Chỉ màn chiếu mới được làm thao tác này.");
        }
    }

    private Player requirePlaying(Room room, String token) {
        Player player = room.findPlayerByToken(token);
        if (player == null) {
            throw new GameException(HttpStatus.UNAUTHORIZED, "Phiên chơi không còn hiệu lực.");
        }
        switch (room.getStatus()) {
            case LOBBY -> throw conflict("Trò chơi chưa bắt đầu.");
            case PAUSED -> throw conflict("Trò chơi đang tạm dừng.");
            case ENDED -> throw conflict("Trò chơi đã kết thúc.");
            case PLAYING -> {
                return player;
            }
        }
        return player;
    }

    private static GameException conflict(String message) {
        return new GameException(HttpStatus.CONFLICT, message);
    }
}
