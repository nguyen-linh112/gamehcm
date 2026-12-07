package vn.daoduc.game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.dto.CreateRoomResponse;
import vn.daoduc.game.dto.JoinMode;
import vn.daoduc.game.dto.JoinRequest;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.RoomStatus;
import vn.daoduc.game.service.GameException;
import vn.daoduc.game.service.RoomRegistry;
import vn.daoduc.game.service.RoomService;
import vn.daoduc.game.service.StateBroadcaster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class RoomServiceTest {

    private RoomRegistry registry;
    private RoomService service;
    private CreateRoomResponse host;

    @BeforeEach
    void setUp() {
        registry = new RoomRegistry();
        service = new RoomService(registry, mock(StateBroadcaster.class), new GameConfig(35, 4, 2));
        host = service.createRoom();
    }

    private JoinResponse solo(String name) {
        return service.join(host.code(), new JoinRequest(name, JoinMode.SOLO, null, null));
    }

    private Room room() {
        return service.requireRoom(host.code());
    }

    private String errorOf(Runnable action) {
        return assertThrows(GameException.class, action::run).getMessage();
    }

    @Test
    void roomCodeHasFiveUnambiguousCharacters() {
        for (int i = 0; i < 40; i++) {
            assertTrue(service.createRoom().code().matches("[A-HJ-NP-Z2-9]{5}"));
        }
    }

    @Test
    void duplicateNameIsRejectedIgnoringCaseAndSpaces() {
        solo("Minh Anh");
        assertEquals("Tên này đã có người dùng.", errorOf(() -> solo("  minh   anh ")));
    }

    @Test
    void nameMustBeTwoToTwentyCharacters() {
        assertThrows(GameException.class, () -> solo("A"));
        assertThrows(GameException.class, () -> solo("A".repeat(21)));
    }

    @Test
    void teamIsJoinedByPinAndHoldsAtMostFourPeople() {
        service.join(host.code(), new JoinRequest("Một", JoinMode.CREATE_TEAM, "Sen Vàng", null));
        String pin = room().getTeams().values().iterator().next().pin();
        assertTrue(pin.matches("\\d{4}"));
        for (String name : new String[]{"Hai", "Ba", "Bốn"}) {
            service.join(host.code(), new JoinRequest(name, JoinMode.JOIN_TEAM, null, pin));
        }
        assertEquals("Đội đã đủ 4 người.", errorOf(() ->
                service.join(host.code(), new JoinRequest("Năm", JoinMode.JOIN_TEAM, null, pin))));
        assertEquals(1, room().getTeams().size());
        assertEquals(1, room().getPlayers().values().stream().map(p -> p.getColor()).distinct().count());
    }

    @Test
    void wrongPinIsRejected() {
        assertEquals("Mã PIN đội không đúng.", errorOf(() ->
                service.join(host.code(), new JoinRequest("Lan", JoinMode.JOIN_TEAM, null, "9999"))));
        assertTrue(room().getPlayers().isEmpty());
    }

    @Test
    void roomHoldsAtMostThirtyFivePeople() {
        for (int i = 0; i < 35; i++) {
            solo("Người " + i);
        }
        assertEquals("Phòng đã đủ 35 người.", errorOf(() -> solo("Người thừa")));
    }

    @Test
    void onlyHostCanStartAndNobodyJoinsAfterwards() {
        JoinResponse first = solo("Một");
        assertEquals("Cần ít nhất 2 người để bắt đầu.", errorOf(() -> service.start(host.code(), host.hostToken())));
        solo("Hai");
        assertThrows(GameException.class, () -> service.start(host.code(), first.token()));
        service.start(host.code(), host.hostToken());
        assertEquals(RoomStatus.PLAYING, room().getStatus());
        assertEquals("Ván đã bắt đầu.", errorOf(() -> solo("Đến trễ")));
        assertThrows(GameException.class, () -> service.leave(host.code(), first.token()));
    }

    @Test
    void kickedPlayerLosesTokenAndEmptyTeamDisappears() {
        JoinResponse player = service.join(host.code(),
                new JoinRequest("Một", JoinMode.CREATE_TEAM, "Sen Vàng", null));
        service.kick(host.code(), host.hostToken(), player.playerId());
        assertTrue(room().getTeams().isEmpty());
        assertTrue(registry.findRoomByToken(player.token()).isEmpty());
        assertThrows(GameException.class, () -> service.roleOf(host.code(), player.token()));
    }
}
