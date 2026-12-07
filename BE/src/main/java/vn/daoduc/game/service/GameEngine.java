package vn.daoduc.game.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.dto.ActionRequest;
import vn.daoduc.game.model.AnswerRecord;
import vn.daoduc.game.model.FinalStage;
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
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Bộ máy của ván chơi. Mỗi người đi theo tốc độ riêng, server giữ đồng hồ.
 * Mọi thay đổi đều nằm trong synchronized(room).
 * Việc cộng trừ của từng cơ chế nằm ở MoralActions, chốt cuối chặng / cuối ván ở Settlement.
 */
@Service
public class GameEngine {

    private static final List<String> KEYS = List.of("A", "B", "C", "D");
    /** Tên màn "ảo" khi phải vay ngân hàng trước khi vào màn thật. */
    public static final String LOAN_STEP = "LOAN";

    private final RoomRegistry registry;
    private final StateBroadcaster broadcaster;
    private final GameScheduler scheduler;
    private final QuestionBank bank;
    private final Journey journey;
    private final GameConfig config;
    private final MoralActions moral;
    private final Settlement settlement;
    private final AntiLeave antiLeave;
    private final Scoring scoring;
    private final Random random;

    public GameEngine(RoomRegistry registry, StateBroadcaster broadcaster, GameScheduler scheduler,
                      QuestionBank bank, Journey journey, GameConfig config, MoralActions moral,
                      Settlement settlement, AntiLeave antiLeave, Scoring scoring, Random random) {
        this.registry = registry;
        this.broadcaster = broadcaster;
        this.scheduler = scheduler;
        this.bank = bank;
        this.journey = journey;
        this.config = config;
        this.moral = moral;
        this.settlement = settlement;
        this.antiLeave = antiLeave;
        this.scoring = scoring;
        this.random = random;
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
                player.getProgress().wallet.reset(config.startingXu());
                player.getProgress().moral.clear();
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
                    progress.stopStepTimer(true);
                }
                antiLeave.pause(progress);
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
                antiLeave.resume(room, player);
            }
            room.touch();
            broadcaster.broadcast(room);
        }
    }

    /** Kết thúc: dừng hết, ai đang dở giữ nguyên chỗ đang đứng, rồi chốt sổ. */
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
                PlayerProgress progress = player.getProgress();
                progress.stopStepTimer(false);
                antiLeave.stop(progress);
                progress.current = null;
                progress.locked = false;
                progress.loanPending = false;
            }
            // Chụp hai sổ TRƯỚC khi chốt quỹ, tố cáo: màn kết lật lần lượt từng lớp
            Map<String, Scoring.Snapshot> before = scoring.snapshot(room);
            settlement.settleGame(room);
            room.finalResult = scoring.compute(room, before);
            room.revealStage = FinalStage.XU;
            room.touch();
            broadcaster.broadcast(room);
        }
    }

    /** Màn kết: người dẫn lật sang màn kế tiếp. Chỉ đi từng bước một, bấm đúp không nhảy cóc. */
    public void reveal(String code, String token, FinalStage target) {
        Room room = requireRoom(code);
        synchronized (room) {
            requireHost(room, token);
            if (room.getStatus() != RoomStatus.ENDED) {
                throw conflict("Trò chơi chưa kết thúc.");
            }
            if (target == null || target.ordinal() != room.revealStage.ordinal() + 1) {
                return;
            }
            room.revealStage = target;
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
            if (progress.stepIndex != stepIndex || progress.loanPending) {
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
            PlayerProgress progress = requireQuestion(player, seq);
            if (key == null || !KEYS.contains(key) || progress.removedKeys.contains(key)) {
                throw new GameException(HttpStatus.BAD_REQUEST, "Đáp án không hợp lệ.");
            }
            resolve(room, player, key);
            room.touch();
            broadcaster.sendProgress(room, player);
        }
    }

    public void hint(String code, String token, int seq) {
        Room room = requireRoom(code);
        synchronized (room) {
            Player player = requirePlaying(room, token);
            requireQuestion(player, seq);
            moral.hint(player, journey.get(player.getProgress().stepIndex).chapter());
            room.touch();
            broadcaster.sendProgress(room, player);
        }
    }

    /** Lựa chọn ở một màn đặc biệt (cam kết, quỹ, cướp, vay tiền...). */
    public void act(String code, String token, ActionRequest request) {
        Room room = requireRoom(code);
        synchronized (room) {
            Player player = requirePlaying(room, token);
            PlayerProgress progress = player.getProgress();
            if (progress.stepIndex != request.stepIndex() || !stepName(progress).equals(request.step())) {
                return; // gửi trễ hoặc bấm đúp
            }
            Step step = journey.get(progress.stepIndex);
            Set<Player> affected = Set.of();
            if (progress.loanPending) {
                moral.borrow(player, step.chapter(), request.amount());
                openStep(room, player);
            } else {
                affected = moral.apply(room, player, step, request);
                enterStep(room, player, progress.stepIndex + 1);
            }
            room.touch();
            broadcaster.sendProgress(room, player);
            affected.forEach(other -> broadcaster.sendPlayer(room, other));
        }
    }

    /** Máy người chơi báo vừa thoát toàn màn hình hoặc rời trang. */
    public void away(String code, String token, boolean leftFullscreen) {
        Room room = requireRoom(code);
        synchronized (room) {
            Player player = room.findPlayerByToken(token);
            if (player != null) {
                antiLeave.away(room, player, leftFullscreen);
                broadcaster.sendProgress(room, player);
            }
        }
    }

    public void back(String code, String token) {
        Room room = requireRoom(code);
        synchronized (room) {
            Player player = room.findPlayerByToken(token);
            if (player != null) {
                antiLeave.back(player);
                broadcaster.sendProgress(room, player);
            }
        }
    }

    /** Tên màn đang hiện trên máy người chơi. */
    public String stepName(PlayerProgress progress) {
        return progress.loanPending ? LOAN_STEP : journey.get(progress.stepIndex).type().name();
    }

    // ===== Gọi từ RoomService (đang giữ synchronized(room)) =====

    /** Người vừa nối lại: nếu đang chờ câu mới thì phát câu. */
    public void onConnected(Room room, Player player) {
        if (room.getStatus() == RoomStatus.PLAYING) {
            drawIfWaiting(room, player);
        }
    }

    public void forget(Player player) {
        player.getProgress().stopStepTimer(false);
        antiLeave.stop(player.getProgress());
    }

    // ===== Bên trong =====

    private void enterStep(Room room, Player player, int index) {
        PlayerProgress progress = player.getProgress();
        int previousChapter = journey.get(progress.stepIndex).chapter();
        // Rời một chặng thì chốt cam kết của chặng đó
        if (previousChapter > 0 && previousChapter != journey.get(index).chapter()) {
            settlement.settlePledge(player, true);
        }
        progress.stepIndex = index;
        openStep(room, player);
    }

    /** Mở màn tại stepIndex. Gọi lại sau khi vay tiền xong. */
    private void openStep(Room room, Player player) {
        PlayerProgress progress = player.getProgress();
        progress.stopStepTimer(false);
        progress.current = null;
        progress.locked = false;
        progress.loanPending = false;
        progress.removedKeys.clear();
        Step step = journey.get(progress.stepIndex);

        if (step.type() == StepType.FINISHED) {
            antiLeave.stop(progress);
            return;
        }
        if (step.type() == StepType.REVIEW) {
            settlement.payReturns(player, step.chapter() - 1);
        }
        // Hết sạch Xu thì phải vay ngân hàng nhà nước rồi mới đi tiếp
        if (step.type() != StepType.RULES && progress.wallet.total() <= 0) {
            progress.loanPending = true;
            startTimer(room, player, config.timers().loan() * 1000L);
            return;
        }
        switch (step.type()) {
            case RULES -> {
                // không tính giờ
            }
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
            default -> {
                if (moral.prepare(room, player, step)) {
                    startTimer(room, player, seconds(step.type()) * 1000L);
                } else {
                    enterStep(room, player, progress.stepIndex + 1);
                }
            }
        }
    }

    private int seconds(StepType type) {
        GameConfig.Timers t = config.timers();
        return switch (type) {
            case PLEDGE -> t.pledge();
            case SITUATION -> t.situation();
            case LUCK -> t.luck();
            case FUND -> t.fund();
            case SHOP -> t.shop();
            case RELIEF -> t.relief();
            case ACCUSE -> t.accuse();
            case STEAL -> t.steal();
            case REPENT -> t.repent();
            default -> throw new IllegalStateException("Màn không có giới hạn giờ riêng: " + type);
        };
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
        progress.removedKeys.clear();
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
        if (!progress.ejected && !progress.loanPending
                && journey.get(progress.stepIndex).type() == StepType.QUESTIONS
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

        progress.stopStepTimer(false);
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
        progress.wallet.addOpen(gained);
        progress.wallet.record(journey.get(progress.stepIndex).chapter(), "CORRECT", "Trả lời đúng", gained, 0);
        progress.lastResult = new LastResult(progress.questionSeq, true, false, gained);
        if (chapterDone) {
            enterStep(room, player, progress.stepIndex + 1);
        } else {
            drawQuestion(room, player);
        }
    }

    /** Hết giờ: việc phải làm phụ thuộc người đó đang ở đâu. Trả về người khác bị ảnh hưởng. */
    private void onTimeUp(Room room, Player player) {
        PlayerProgress progress = player.getProgress();
        Step step = journey.get(progress.stepIndex);
        if (progress.loanPending) {
            moral.borrow(player, step.chapter(), null); // không chọn thì vay mức thấp nhất
            openStep(room, player);
            return;
        }
        switch (step.type()) {
            case QUESTIONS -> {
                if (progress.current != null) {
                    resolve(room, player, null);
                } else if (progress.locked) {
                    progress.locked = false;
                    progress.stopStepTimer(false);
                    drawQuestion(room, player);
                }
            }
            case CHAPTER_INTRO, REVIEW -> enterStep(room, player, progress.stepIndex + 1);
            default -> {
                moral.apply(room, player, step, null); // lựa chọn mặc định: không làm gì
                enterStep(room, player, progress.stepIndex + 1);
            }
        }
    }

    private void startTimer(Room room, Player player, long millis) {
        PlayerProgress progress = player.getProgress();
        progress.stopStepTimer(false);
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

    private <T> List<T> shuffled(List<T> source) {
        List<T> copy = new ArrayList<>(source);
        Collections.shuffle(copy, random);
        return copy;
    }

    private PlayerProgress requireQuestion(Player player, int seq) {
        PlayerProgress progress = player.getProgress();
        if (progress.current == null || progress.questionSeq != seq) {
            throw conflict("Câu này đã đóng.");
        }
        return progress;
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
        if (room.getStatus() == RoomStatus.LOBBY) {
            throw conflict("Trò chơi chưa bắt đầu.");
        }
        if (room.getStatus() == RoomStatus.PAUSED) {
            throw conflict("Trò chơi đang tạm dừng.");
        }
        if (room.getStatus() == RoomStatus.ENDED) {
            throw conflict("Trò chơi đã kết thúc.");
        }
        if (player.getProgress().ejected) {
            throw conflict("Lượt chơi của bạn đã kết thúc.");
        }
        return player;
    }

    private static GameException conflict(String message) {
        return new GameException(HttpStatus.CONFLICT, message);
    }
}
