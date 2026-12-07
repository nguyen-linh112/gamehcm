package vn.daoduc.game.service;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.dto.CreateRoomResponse;
import vn.daoduc.game.dto.JoinMode;
import vn.daoduc.game.dto.JoinRequest;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.RoomStatus;
import vn.daoduc.game.model.Team;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Tạo phòng, vào phòng, chia đội, bắt đầu, đưa người ra khỏi phòng. */
@Service
public class RoomService {

    // Bỏ O, 0, I, 1 vì dễ đọc nhầm
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 5;
    private static final int MAX_ROOMS = 50;
    private static final Duration IDLE_LIMIT = Duration.ofHours(2);
    private static final List<String> COLORS = List.of(
            "#d9363e", "#1677ff", "#d48806", "#389e0d",
            "#722ed1", "#13a8a8", "#eb2f96", "#8c5a2b");

    private final RoomRegistry registry;
    private final StateBroadcaster broadcaster;
    private final GameConfig config;
    private final SecureRandom random = new SecureRandom();

    public RoomService(RoomRegistry registry, StateBroadcaster broadcaster, GameConfig config) {
        this.registry = registry;
        this.broadcaster = broadcaster;
        this.config = config;
    }

    public CreateRoomResponse createRoom() {
        if (registry.size() >= MAX_ROOMS) {
            throw new GameException(HttpStatus.TOO_MANY_REQUESTS, "Máy chủ đang có quá nhiều phòng.");
        }
        Room room;
        do {
            room = new Room(randomCode(), UUID.randomUUID().toString());
        } while (!registry.add(room));
        return new CreateRoomResponse(room.getCode(), room.getHostToken());
    }

    public Room requireRoom(String code) {
        return registry.find(code)
                .orElseThrow(() -> new GameException(HttpStatus.NOT_FOUND, "Không tìm thấy phòng."));
    }

    public JoinResponse join(String code, JoinRequest request) {
        Room room = requireRoom(code);
        synchronized (room) {
            if (room.getStatus() != RoomStatus.LOBBY) {
                throw conflict("Ván đã bắt đầu.");
            }
            if (room.getPlayers().size() >= config.maxPlayers()) {
                throw conflict("Phòng đã đủ " + config.maxPlayers() + " người.");
            }
            String name = cleanName(request.name(), "Tên của bạn");
            if (room.getPlayers().values().stream().anyMatch(p -> p.getName().equalsIgnoreCase(name))) {
                throw conflict("Tên này đã có người dùng.");
            }

            JoinMode mode = request.mode() == null ? JoinMode.SOLO : request.mode();
            Team team = switch (mode) {
                case SOLO -> null;
                case CREATE_TEAM -> createTeam(room, request.teamName());
                case JOIN_TEAM -> findTeamByPin(room, request.pin());
            };
            // Người cùng đội dùng chung màu đội, người chơi riêng lấy màu kế tiếp
            String color = team != null ? team.color() : nextColor(room);

            Player player = new Player(shortId(), UUID.randomUUID().toString(), name, color,
                    team == null ? null : team.id());
            room.getPlayers().put(player.getId(), player);
            registry.registerToken(player.getToken(), room.getCode());
            room.touch();
            broadcaster.broadcast(room);
            return new JoinResponse(player.getId(), player.getToken());
        }
    }

    /** Trả về "HOST" hoặc "PLAYER"; token sai thì báo lỗi để client xóa token cũ. */
    public String roleOf(String code, String token) {
        Room room = requireRoom(code);
        synchronized (room) {
            if (room.getHostToken().equals(token)) {
                return "HOST";
            }
            if (token != null && room.findPlayerByToken(token) != null) {
                return "PLAYER";
            }
            throw new GameException(HttpStatus.UNAUTHORIZED, "Phiên chơi không còn hiệu lực.");
        }
    }

    public void sync(String code, String token) {
        Room room = requireRoom(code);
        synchronized (room) {
            requireMember(room, token);
            room.touch();
            broadcaster.broadcast(room);
        }
    }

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
            room.touch();
            broadcaster.broadcast(room);
        }
    }

    public void kick(String code, String hostToken, String playerId) {
        Room room = requireRoom(code);
        synchronized (room) {
            requireHost(room, hostToken);
            Player player = room.getPlayers().get(playerId);
            if (player == null) {
                throw new GameException(HttpStatus.NOT_FOUND, "Không tìm thấy người chơi.");
            }
            broadcaster.sendRemoved(player);
            removePlayer(room, player);
        }
    }

    /** Người chơi tự rời phòng, chỉ khi còn ở phòng chờ (để đổi đội hoặc đổi tên). */
    public void leave(String code, String token) {
        Room room = requireRoom(code);
        synchronized (room) {
            Player player = room.findPlayerByToken(token);
            if (player == null) {
                throw new GameException(HttpStatus.UNAUTHORIZED, "Phiên chơi không còn hiệu lực.");
            }
            if (room.getStatus() != RoomStatus.LOBBY) {
                throw conflict("Ván đã bắt đầu, không thể rời phòng.");
            }
            broadcaster.sendRemoved(player);
            removePlayer(room, player);
        }
    }

    public void connected(String token, String sessionId) {
        registry.findRoomByToken(token).ifPresent(room -> {
            synchronized (room) {
                if (room.getHostToken().equals(token)) {
                    room.getHostSessionIds().add(sessionId);
                } else {
                    Player player = room.findPlayerByToken(token);
                    if (player != null) {
                        player.getSessionIds().add(sessionId);
                    }
                }
                room.touch();
                broadcaster.broadcast(room);
            }
        });
    }

    public void disconnected(String token, String sessionId) {
        registry.findRoomByToken(token).ifPresent(room -> {
            synchronized (room) {
                room.getHostSessionIds().remove(sessionId);
                Player player = room.findPlayerByToken(token);
                if (player != null) {
                    player.getSessionIds().remove(sessionId);
                }
                broadcaster.broadcast(room);
            }
        });
    }

    /** Dọn phòng không còn ai kết nối và đã im lặng quá 2 giờ. */
    @Scheduled(fixedDelay = 600_000)
    public void removeIdleRooms() {
        Instant limit = Instant.now().minus(IDLE_LIMIT);
        for (Room room : List.copyOf(registry.all())) {
            synchronized (room) {
                if (!room.hasAnyConnection() && room.getLastActivity().isBefore(limit)) {
                    registry.remove(room);
                }
            }
        }
    }

    private void removePlayer(Room room, Player player) {
        room.getPlayers().remove(player.getId());
        registry.removeToken(player.getToken());
        // Đội không còn ai thì xóa luôn
        String teamId = player.getTeamId();
        if (teamId != null && room.getPlayers().values().stream().noneMatch(p -> teamId.equals(p.getTeamId()))) {
            room.getTeams().remove(teamId);
        }
        room.touch();
        broadcaster.broadcast(room);
    }

    private Team createTeam(Room room, String rawName) {
        String name = cleanName(rawName, "Tên đội");
        if (room.getTeams().values().stream().anyMatch(t -> t.name().equalsIgnoreCase(name))) {
            throw conflict("Tên đội đã có.");
        }
        String pin;
        do {
            pin = String.format("%04d", random.nextInt(10_000));
        } while (pinExists(room, pin));
        Team team = new Team(shortId(), name, pin, nextColor(room));
        room.getTeams().put(team.id(), team);
        return team;
    }

    private Team findTeamByPin(Room room, String pin) {
        String wanted = pin == null ? "" : pin.strip();
        Team team = room.getTeams().values().stream()
                .filter(t -> t.pin().equals(wanted))
                .findFirst()
                .orElseThrow(() -> new GameException(HttpStatus.NOT_FOUND, "Mã PIN đội không đúng."));
        long members = room.getPlayers().values().stream()
                .filter(p -> team.id().equals(p.getTeamId()))
                .count();
        if (members >= config.maxTeamSize()) {
            throw conflict("Đội đã đủ " + config.maxTeamSize() + " người.");
        }
        return team;
    }

    private boolean pinExists(Room room, String pin) {
        return room.getTeams().values().stream().anyMatch(t -> t.pin().equals(pin));
    }

    private String cleanName(String raw, String label) {
        // Chuẩn hóa Unicode để cùng một tên gõ bằng hai bộ gõ khác nhau vẫn bị coi là trùng
        String name = raw == null ? ""
                : Normalizer.normalize(raw, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
        if (name.length() < 2 || name.length() > 20) {
            throw new GameException(HttpStatus.BAD_REQUEST, label + " phải dài từ 2 đến 20 ký tự.");
        }
        return name;
    }

    private void requireHost(Room room, String token) {
        if (!room.getHostToken().equals(token)) {
            throw new GameException(HttpStatus.FORBIDDEN, "Chỉ màn chiếu mới được làm thao tác này.");
        }
    }

    private void requireMember(Room room, String token) {
        if (!room.getHostToken().equals(token) && room.findPlayerByToken(token) == null) {
            throw new GameException(HttpStatus.UNAUTHORIZED, "Bạn không ở trong phòng này.");
        }
    }

    private String nextColor(Room room) {
        return COLORS.get(room.nextColorIndex() % COLORS.size());
    }

    private String randomCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return code.toString();
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static GameException conflict(String message) {
        return new GameException(HttpStatus.CONFLICT, message);
    }
}
