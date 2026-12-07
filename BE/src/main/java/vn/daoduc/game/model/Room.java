package vn.daoduc.game.model;

import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Một phòng chơi. Mọi thao tác đọc/ghi phải nằm trong synchronized(room)
 * để hai yêu cầu cùng lúc không làm hỏng dữ liệu.
 */
public class Room {
    private final String code;
    private final String hostToken;
    private final Map<String, Player> players = new LinkedHashMap<>(); // giữ thứ tự vào phòng
    private final Map<String, Team> teams = new LinkedHashMap<>();
    private final Set<String> hostSessionIds = new HashSet<>();
    private RoomStatus status = RoomStatus.LOBBY;
    private Instant lastActivity = Instant.now();
    private int colorCounter = 0;

    // Đồng hồ tổng của ván (epoch millis)
    public long startedAt;
    public long pausedAt;
    public long pausedTotal;
    public long endedAt;

    public Room(String code, String hostToken) {
        this.code = code;
        this.hostToken = hostToken;
    }

    public String getCode() {
        return code;
    }

    public String getHostToken() {
        return hostToken;
    }

    public Map<String, Player> getPlayers() {
        return players;
    }

    public Map<String, Team> getTeams() {
        return teams;
    }

    public Set<String> getHostSessionIds() {
        return hostSessionIds;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public Instant getLastActivity() {
        return lastActivity;
    }

    public void touch() {
        lastActivity = Instant.now();
    }

    public int nextColorIndex() {
        return colorCounter++;
    }

    public Player findPlayerByToken(String token) {
        return players.values().stream()
                .filter(p -> p.getToken().equals(token))
                .findFirst()
                .orElse(null);
    }

    public boolean hasAnyConnection() {
        return !hostSessionIds.isEmpty() || players.values().stream().anyMatch(Player::isOnline);
    }
}
