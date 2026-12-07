package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.model.AwayState;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.PlayerProgress;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.RoomStatus;
import vn.daoduc.game.model.StepType;

/**
 * Chống rời màn hình để hỏi bài (SPEC.md mục 7). Mọi hàm được gọi khi đang giữ synchronized(room).
 * Server giữ đồng hồ, nên đóng trang vẫn bị tính. Chỉ mất mạng thì không bị tính.
 */
@Component
public class AntiLeave {

    private final GameConfig config;
    private final GameScheduler scheduler;
    private final StateBroadcaster broadcaster;
    private final Journey journey;

    public AntiLeave(GameConfig config, GameScheduler scheduler, StateBroadcaster broadcaster, Journey journey) {
        this.config = config;
        this.scheduler = scheduler;
        this.broadcaster = broadcaster;
        this.journey = journey;
    }

    /** leftFullscreen = true: thoát toàn màn hình (phạt ngay). false: rời trang (được 3 giây). */
    public void away(Room room, Player player, boolean leftFullscreen) {
        PlayerProgress progress = player.getProgress();
        StepType step = journey.get(progress.stepIndex).type();
        // Ở màn luật chưa tính: lúc người dẫn bấm Bắt đầu, có người còn chưa cầm máy lên
        if (!config.antiLeave().enabled() || room.getStatus() != RoomStatus.PLAYING || progress.ejected
                || step == StepType.RULES || step == StepType.FINISHED
                || progress.away == AwayState.VIOLATING) {
            return;
        }
        if (leftFullscreen) {
            violate(room, player);
        } else if (progress.away == AwayState.HERE) {
            progress.away = AwayState.GRACE;
            startTimer(room, player, config.antiLeave().graceSeconds() * 1000L);
        }
    }

    /** Đã quay lại kịp: hủy đếm ngược. */
    public void back(Player player) {
        stop(player.getProgress());
    }

    public void pause(PlayerProgress progress) {
        if (progress.away != AwayState.HERE) {
            progress.awayRemaining = Math.max(0, progress.awayDeadline - scheduler.now());
            progress.stopAwayTimer();
        }
    }

    public void resume(Room room, Player player) {
        if (player.getProgress().away != AwayState.HERE) {
            startTimer(room, player, player.getProgress().awayRemaining);
        }
    }

    public void stop(PlayerProgress progress) {
        progress.stopAwayTimer();
        progress.away = AwayState.HERE;
        progress.awayDeadline = null;
    }

    private void violate(Room room, Player player) {
        PlayerProgress progress = player.getProgress();
        GameConfig.AntiLeave rule = config.antiLeave();
        progress.wallet.addHidden(-rule.xu());
        progress.wallet.addDuc(rule.duc());
        progress.wallet.record(journey.get(progress.stepIndex).chapter(), "LEAVE",
                "Rời màn hình khi đang chơi", -rule.xu(), rule.duc());
        progress.away = AwayState.VIOLATING;
        startTimer(room, player, rule.returnSeconds() * 1000L);
    }

    /** Không quay lại kịp: lượt chơi kết thúc tại chỗ. */
    private void eject(Player player) {
        PlayerProgress progress = player.getProgress();
        stop(progress);
        progress.ejected = true;
        progress.stopStepTimer(false);
        progress.current = null;
        progress.locked = false;
        progress.loanPending = false;
    }

    private void startTimer(Room room, Player player, long millis) {
        PlayerProgress progress = player.getProgress();
        progress.stopAwayTimer();
        int version = progress.awayVersion;
        progress.awayDeadline = scheduler.now() + millis;
        progress.cancelAway = scheduler.schedule(() -> {
            synchronized (room) {
                if (progress.awayVersion != version
                        || room.getStatus() != RoomStatus.PLAYING
                        || room.getPlayers().get(player.getId()) != player) {
                    return;
                }
                if (progress.away == AwayState.GRACE) {
                    violate(room, player);
                } else {
                    eject(player);
                }
                broadcaster.sendProgress(room, player);
            }
        }, millis);
    }
}
