package vn.daoduc.game.model;

import java.util.HashSet;
import java.util.Set;

/** Một người chơi. Chỉ nằm trong bộ nhớ server, KHÔNG gửi thẳng object này ra client. */
public class Player {
    private final String id;
    private final String token;
    private final String name;
    private final String color;
    private final String teamId; // null = chơi một mình
    private final Set<String> sessionIds = new HashSet<>(); // các kết nối đang mở
    private final PlayerProgress progress = new PlayerProgress();

    public Player(String id, String token, String name, String color, String teamId) {
        this.id = id;
        this.token = token;
        this.name = name;
        this.color = color;
        this.teamId = teamId;
    }

    public String getId() {
        return id;
    }

    public String getToken() {
        return token;
    }

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }

    public String getTeamId() {
        return teamId;
    }

    public Set<String> getSessionIds() {
        return sessionIds;
    }

    public PlayerProgress getProgress() {
        return progress;
    }

    public boolean isOnline() {
        return !sessionIds.isEmpty();
    }
}
