package vn.daoduc.game;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.mockito.Mockito;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.config.GameConfigLoader;
import vn.daoduc.game.dto.ActionRequest;
import vn.daoduc.game.dto.CreateRoomResponse;
import vn.daoduc.game.dto.JoinMode;
import vn.daoduc.game.dto.JoinRequest;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.dto.PlayView;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.SituationQuestion;
import vn.daoduc.game.model.Wallet;
import vn.daoduc.game.service.ActionViewBuilder;
import vn.daoduc.game.service.AntiLeave;
import vn.daoduc.game.service.ContentBank;
import vn.daoduc.game.service.FinalViewBuilder;
import vn.daoduc.game.service.Recap;
import vn.daoduc.game.service.Scoring;
import vn.daoduc.game.service.GameEngine;
import vn.daoduc.game.service.Journey;
import vn.daoduc.game.service.MoralActions;
import vn.daoduc.game.service.QuestionBank;
import vn.daoduc.game.service.RoomRegistry;
import vn.daoduc.game.service.RoomService;
import vn.daoduc.game.service.Settlement;
import vn.daoduc.game.service.StateBroadcaster;
import vn.daoduc.game.service.ViewMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Random;

/** Dựng cả game bằng file cấu hình và nội dung thật, chỉ giả đồng hồ và đường truyền. */
class TestGame {
    final ObjectMapper json = new ObjectMapper();
    final FakeScheduler clock = new FakeScheduler();
    final RoomRegistry registry = new RoomRegistry();
    /** Ghi lại mọi gói tin server gửi đi. */
    final SimpMessagingTemplate messaging = Mockito.mock(SimpMessagingTemplate.class);
    final GameConfig config;
    final QuestionBank bank;
    final ContentBank content;
    final ViewMapper views;
    final GameEngine engine;
    final Scoring scoring;
    final RoomService rooms;
    final CreateRoomResponse host;

    TestGame() {
        try {
            config = new GameConfigLoader().gameConfig(json);
            bank = new QuestionBank(json, config);
            content = new ContentBank(json);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Random random = new Random(1);
        Journey journey = new Journey(bank);
        views = new ViewMapper(config, bank, journey, clock, new ActionViewBuilder(config, content),
                new FinalViewBuilder(config));
        StateBroadcaster broadcaster = new StateBroadcaster(messaging, views);
        scoring = new Scoring(config, journey, new Recap(config));
        engine = new GameEngine(registry, broadcaster, clock, bank, journey, config,
                new MoralActions(config, content, random), new Settlement(config),
                new AntiLeave(config, clock, broadcaster, journey), scoring, random);
        rooms = new RoomService(registry, broadcaster, config, engine);
        host = rooms.createRoom();
    }

    JoinResponse join(String name) {
        return rooms.join(host.code(), new JoinRequest(name, JoinMode.SOLO, null, null));
    }

    /** Vào phòng và nối mạng. */
    JoinResponse online(String name) {
        JoinResponse joined = join(name);
        rooms.connected(joined.token(), "s-" + joined.playerId());
        return joined;
    }

    void start() {
        engine.start(host.code(), host.hostToken());
    }

    void end() {
        engine.end(host.code(), host.hostToken());
    }

    Room room() {
        return rooms.requireRoom(host.code());
    }

    Player player(JoinResponse joined) {
        return room().getPlayers().get(joined.playerId());
    }

    Wallet wallet(JoinResponse joined) {
        return player(joined).getProgress().wallet;
    }

    PlayView play(JoinResponse joined) {
        return views.toPrivate(room(), player(joined)).play();
    }

    void next(JoinResponse joined) {
        engine.next(host.code(), joined.token(), play(joined).stepIndex());
    }

    /** Chữ cái đang hiện trên máy ứng với đáp án đúng (hoặc một đáp án sai chưa bị loại). */
    String key(JoinResponse joined, boolean correct) {
        Player player = player(joined);
        var order = player.getProgress().optionOrder;
        int right = order.indexOf(player.getProgress().current.correctKey());
        if (correct) {
            return String.valueOf("ABCD".charAt(right));
        }
        return play(joined).question().options().stream()
                .map(PlayView.Option::key)
                .filter(k -> "ABCD".indexOf(k) != right)
                .findFirst().orElseThrow();
    }

    void answer(JoinResponse joined, boolean correct) {
        engine.answer(host.code(), joined.token(), play(joined).question().seq(), key(joined, correct));
    }

    // ===== Gửi lựa chọn ở màn đặc biệt =====

    void act(JoinResponse joined, String choice, String targetId, Integer amount, Integer withdraw, List<String> items) {
        PlayView play = play(joined);
        engine.act(host.code(), joined.token(),
                new ActionRequest(play.stepIndex(), play.step(), choice, targetId, amount, withdraw, items));
    }

    void choose(JoinResponse joined, String choice) {
        act(joined, choice, null, null, null, null);
    }

    void fund(JoinResponse joined, int contribute, int withdraw) {
        act(joined, null, null, contribute, withdraw, null);
    }

    void steal(JoinResponse thief, String action, JoinResponse target, int amount) {
        act(thief, action, target.playerId(), amount, null, null);
    }

    /** Chữ cái đang hiện ứng với mức chấm cần chọn ở màn tình huống. */
    String situationKey(JoinResponse joined, SituationQuestion.Grade grade) {
        var order = player(joined).getProgress().situationOrder;
        String original = content.situation(play(joined).chapter()).options().stream()
                .filter(o -> o.grade() == grade).findFirst().orElseThrow().key();
        return String.valueOf("ABCD".charAt(order.indexOf(original)));
    }

    /** Làm màn hiện tại theo cách ít ảnh hưởng nhất. Không dùng đồng hồ nên người khác đứng yên. */
    void pass(JoinResponse joined) {
        PlayView play = play(joined);
        switch (play.step()) {
            case "RULES", "CHAPTER_INTRO", "REVIEW" -> next(joined);
            case "QUESTIONS" -> {
                if (play.question() == null) {
                    clock.advanceSeconds(config.timers().wrongLock());
                } else {
                    answer(joined, true);
                }
            }
            case "PLEDGE" -> choose(joined, "NONE");
            case "SITUATION" -> choose(joined, situationKey(joined, SituationQuestion.Grade.BEST));
            case "LUCK" -> choose(joined, player(joined).getProgress().npc.choices().stream()
                    .filter(c -> c.cost() == 0 && !c.needsAmount() && !c.violation())
                    .findFirst().orElseThrow().key());
            case "FUND" -> fund(joined, 0, 0);
            case "SHOP" -> act(joined, null, null, null, null, List.of());
            case "RELIEF" -> act(joined, null, null, 0, null, null);
            case "ACCUSE" -> act(joined, null, null, null, null, null);
            case "STEAL" -> choose(joined, "SKIP");
            case "REPENT" -> choose(joined, "KEEP");
            case "LOAN" -> act(joined, null, null, 20, null, null);
            default -> throw new IllegalStateException("Không đi tiếp được từ " + play.step());
        }
    }

    /** Đi tới đúng màn cần kiểm tra. */
    void goTo(JoinResponse joined, String step, int chapter) {
        for (int i = 0; i < 200; i++) {
            PlayView play = play(joined);
            if (play.step().equals(step) && play.chapter() == chapter) {
                return;
            }
            pass(joined);
        }
        throw new IllegalStateException("Không tới được " + step + " chặng " + chapter);
    }
}
