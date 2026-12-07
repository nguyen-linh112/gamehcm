package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.dto.HostStateDto;
import vn.daoduc.game.dto.PlayView;
import vn.daoduc.game.dto.PrivateStateDto;
import vn.daoduc.game.dto.PublicStateDto;
import vn.daoduc.game.model.AnswerRecord;
import vn.daoduc.game.model.AwayState;
import vn.daoduc.game.model.Chapter;
import vn.daoduc.game.model.LastResult;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.PlayerProgress;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.RoomStatus;
import vn.daoduc.game.model.Step;
import vn.daoduc.game.model.StepType;
import vn.daoduc.game.model.Team;

import java.util.ArrayList;
import java.util.List;

/** Đổi dữ liệu trong bộ nhớ thành DTO. Đây là chỗ quyết định client được thấy gì. */
@Component
public class ViewMapper {

    private static final String[] DISPLAY_KEYS = {"A", "B", "C", "D"};

    private final GameConfig config;
    private final QuestionBank bank;
    private final Journey journey;
    private final GameScheduler clock;
    private final ActionViewBuilder actions;
    private final FinalViewBuilder finals;

    public ViewMapper(GameConfig config, QuestionBank bank, Journey journey, GameScheduler clock,
                      ActionViewBuilder actions, FinalViewBuilder finals) {
        this.config = config;
        this.bank = bank;
        this.journey = journey;
        this.clock = clock;
        this.actions = actions;
        this.finals = finals;
    }

    public PublicStateDto toPublic(Room room) {
        return new PublicStateDto(
                room.getCode(),
                room.getStatus().name(),
                config.maxPlayers(),
                config.minPlayersToStart(),
                room.getPlayers().values().stream()
                        .map(p -> new PublicStateDto.PlayerView(
                                p.getId(), p.getName(), p.getColor(), p.getTeamId(), p.isOnline()))
                        .toList(),
                room.getTeams().values().stream()
                        .map(t -> new PublicStateDto.TeamView(t.id(), t.name(), t.color()))
                        .toList());
    }

    public PrivateStateDto toPrivate(Room room, Player player) {
        Team team = player.getTeamId() == null ? null : room.getTeams().get(player.getTeamId());
        return new PrivateStateDto(
                player.getId(),
                player.getName(),
                player.getColor(),
                team == null ? null : team.name(),
                team == null ? null : team.pin(),
                false,
                room.getStatus() == RoomStatus.LOBBY ? null : toPlay(room, player),
                finals.mine(room, player));
    }

    private PlayView toPlay(Room room, Player player) {
        PlayerProgress progress = player.getProgress();
        Step step = journey.get(progress.stepIndex);
        Chapter chapter = step.chapter() == 0 ? null : bank.chapter(step.chapter());
        boolean paused = room.getStatus() == RoomStatus.PAUSED;
        boolean playing = room.getStatus() == RoomStatus.PLAYING || paused;
        boolean active = playing && !progress.ejected;
        LastResult last = progress.lastResult;
        return new PlayView(
                progress.stepIndex,
                progress.loanPending ? GameEngine.LOAN_STEP : step.type().name(),
                step.chapter(),
                bank.chapterCount(),
                chapter == null ? null : chapter.title(),
                chapter == null ? null : chapter.intro(),
                publicXu(room, player),
                progress.correctInChapter,
                config.correctNeeded(),
                paused ? null : progress.deadline,
                paused && progress.deadline != null ? progress.remainingWhenPaused : null,
                clock.now(),
                toQuestion(progress),
                progress.locked,
                last == null ? null
                        : new PlayView.LastResultView(last.seq(), last.correct(), last.timedOut(), last.gained()),
                step.type() == StepType.REVIEW && !progress.loanPending ? toReview(progress) : null,
                active ? actions.build(room, player, step) : null,
                progress.moral.pledge == null ? null : progress.moral.pledge.label(),
                progress.notice == null ? null : new PlayView.Notice(progress.noticeSeq, progress.notice),
                new PlayView.AwayView(config.antiLeave().enabled(),
                        progress.away == AwayState.VIOLATING,
                        progress.away == AwayState.VIOLATING && !paused ? progress.awayDeadline : null),
                progress.ejected);
    }

    private PlayView.QuestionView toQuestion(PlayerProgress progress) {
        if (progress.current == null) {
            return null;
        }
        List<PlayView.Option> options = new ArrayList<>();
        for (int i = 0; i < progress.optionOrder.size(); i++) {
            if (progress.removedKeys.contains(DISPLAY_KEYS[i])) {
                continue; // đã bị loại nhờ gợi ý
            }
            String originalKey = progress.optionOrder.get(i);
            options.add(new PlayView.Option(DISPLAY_KEYS[i], progress.current.options().get(originalKey)));
        }
        return new PlayView.QuestionView(progress.questionSeq, progress.current.text(), options,
                !progress.removedKeys.isEmpty(), config.hint().cost());
    }

    private List<PlayView.ReviewItem> toReview(PlayerProgress progress) {
        List<PlayView.ReviewItem> items = new ArrayList<>();
        for (AnswerRecord record : progress.chapterAnswers) {
            var question = record.question();
            items.add(new PlayView.ReviewItem(
                    question.text(),
                    record.chosenKey() == null ? null : question.options().get(record.chosenKey()),
                    question.options().get(question.correctKey()),
                    record.correct(),
                    question.explanation(),
                    question.source()));
        }
        return items;
    }

    public HostStateDto toHost(Room room) {
        long until = switch (room.getStatus()) {
            case PAUSED -> room.pausedAt;
            case ENDED -> room.endedAt;
            default -> clock.now();
        };
        long elapsed = room.startedAt == 0 ? 0 : until - room.startedAt - room.pausedTotal;
        return new HostStateDto(
                elapsed,
                room.getStatus() == RoomStatus.PLAYING,
                room.getStatus() == RoomStatus.LOBBY ? List.of()
                        : room.getPlayers().values().stream().map(p -> toRow(room, p)).toList(),
                room.getAnnouncements().stream()
                        .skip(Math.max(0, room.getAnnouncements().size() - 6))
                        .map(a -> new HostStateDto.News(a.seq(), a.text()))
                        .toList(),
                room.finalResult == null ? null : finals.host(room));
    }

    /** Sau khi kết thúc vẫn hiện Xu công khai lúc dừng, để không lộ trước kết quả chốt quỹ, tố cáo. */
    private int publicXu(Room room, Player player) {
        var result = room.finalResult == null ? null : room.finalResult.player(player.getId());
        return result == null ? player.getProgress().wallet.open() : result.publicXu();
    }

    private HostStateDto.Row toRow(Room room, Player player) {
        PlayerProgress progress = player.getProgress();
        Step step = journey.get(progress.stepIndex);
        boolean finished = step.type() == StepType.FINISHED;
        return new HostStateDto.Row(
                player.getId(),
                finished ? bank.chapterCount() : step.chapter(),
                step.type().name(),
                progress.correctInChapter,
                config.correctNeeded(),
                publicXu(room, player),
                finished,
                progress.ejected,
                config.shop().stream().map(GameConfig.ShopItem::id)
                        .filter(progress.moral.items::contains).toList());
    }
}
