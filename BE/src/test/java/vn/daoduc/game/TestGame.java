package vn.daoduc.game;

import com.fasterxml.jackson.databind.ObjectMapper;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.config.GameConfigLoader;
import vn.daoduc.game.dto.CreateRoomResponse;
import vn.daoduc.game.dto.JoinMode;
import vn.daoduc.game.dto.JoinRequest;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.dto.PlayView;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.service.GameEngine;
import vn.daoduc.game.service.Journey;
import vn.daoduc.game.service.QuestionBank;
import vn.daoduc.game.service.RoomRegistry;
import vn.daoduc.game.service.RoomService;
import vn.daoduc.game.service.StateBroadcaster;
import vn.daoduc.game.service.ViewMapper;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.mockito.Mockito.mock;

/** Dựng cả game bằng file cấu hình và câu hỏi thật, chỉ giả đồng hồ và đường truyền. */
class TestGame {
    final ObjectMapper json = new ObjectMapper();
    final FakeScheduler clock = new FakeScheduler();
    final RoomRegistry registry = new RoomRegistry();
    final StateBroadcaster broadcaster = mock(StateBroadcaster.class);
    final GameConfig config;
    final QuestionBank bank;
    final ViewMapper views;
    final GameEngine engine;
    final RoomService rooms;
    final CreateRoomResponse host;

    TestGame() {
        try {
            config = new GameConfigLoader().gameConfig(json);
            bank = new QuestionBank(json, config);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Journey journey = new Journey(bank);
        views = new ViewMapper(config, bank, journey, clock);
        engine = new GameEngine(registry, broadcaster, clock, bank, journey, config);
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

    Room room() {
        return rooms.requireRoom(host.code());
    }

    Player player(JoinResponse joined) {
        return room().getPlayers().get(joined.playerId());
    }

    PlayView play(JoinResponse joined) {
        return views.toPrivate(room(), player(joined)).play();
    }

    void next(JoinResponse joined) {
        engine.next(host.code(), joined.token(), play(joined).stepIndex());
    }

    /** Chữ cái đang hiện trên máy ứng với đáp án đúng (hoặc một đáp án sai). */
    String key(JoinResponse joined, boolean correct) {
        Player player = player(joined);
        var order = player.getProgress().optionOrder;
        int right = order.indexOf(player.getProgress().current.correctKey());
        return String.valueOf("ABCD".charAt(correct ? right : (right + 1) % 4));
    }

    void answer(JoinResponse joined, boolean correct) {
        engine.answer(host.code(), joined.token(), play(joined).question().seq(), key(joined, correct));
    }
}
