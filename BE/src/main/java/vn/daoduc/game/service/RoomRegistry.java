package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.model.Room;

import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Kho lưu các phòng trong bộ nhớ và bảng tra token -> phòng. */
@Component
public class RoomRegistry {
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final Map<String, String> roomCodeByToken = new ConcurrentHashMap<>();

    public boolean add(Room room) {
        if (rooms.putIfAbsent(room.getCode(), room) != null) {
            return false;
        }
        roomCodeByToken.put(room.getHostToken(), room.getCode());
        return true;
    }

    public Optional<Room> find(String code) {
        return code == null ? Optional.empty()
                : Optional.ofNullable(rooms.get(code.toUpperCase(Locale.ROOT)));
    }

    public Optional<Room> findRoomByToken(String token) {
        return token == null ? Optional.empty()
                : Optional.ofNullable(roomCodeByToken.get(token)).map(rooms::get);
    }

    public void registerToken(String token, String code) {
        roomCodeByToken.put(token, code);
    }

    public void removeToken(String token) {
        roomCodeByToken.remove(token);
    }

    public void remove(Room room) {
        rooms.remove(room.getCode());
        roomCodeByToken.values().removeIf(code -> code.equals(room.getCode()));
    }

    public Collection<Room> all() {
        return rooms.values();
    }

    public int size() {
        return rooms.size();
    }
}
