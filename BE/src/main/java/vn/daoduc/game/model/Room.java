package vn.daoduc.game.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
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

    // Dòng thông báo công khai trên màn chiếu, mới nhất ở cuối
    private final List<Announcement> announcements = new ArrayList<>();
    private int announcementSeq;
    // Chặng đã báo "có dấu hiệu thất thoát" (chỉ báo một lần mỗi chặng)
    private final Set<Integer> leakReported = new HashSet<>();

    // Màn kết: kết quả đã tính, màn đang lật, và các dòng "chốt sổ" (quỹ, tố cáo)
    private final List<ClosingNote> closingNotes = new ArrayList<>();
    public FinalResult finalResult;
    public FinalStage revealStage;

    // Đồng hồ tổng của ván (epoch millis)
    public long startedAt;
    public long pausedAt;
    public long pausedTotal;
    public long endedAt;

    public Room(String code, String hostToken) {
        this.code = code;
        this.hostToken = hostToken;
    }

    public record Announcement(int seq, String text) {
    }

    public record ClosingNote(boolean good, String text) {
    }

    public void addClosingNote(boolean good, String text) {
        closingNotes.add(new ClosingNote(good, text));
    }

    public List<ClosingNote> getClosingNotes() {
        return closingNotes;
    }

    public void announce(String text) {
        announcements.add(new Announcement(++announcementSeq, text));
        if (announcements.size() > 30) {
            announcements.remove(0);
        }
    }

    public List<Announcement> getAnnouncements() {
        return announcements;
    }

    /** Trả về true ở lần đầu tiên của chặng đó. */
    public boolean reportLeakOnce(int chapter) {
        return leakReported.add(chapter);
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
