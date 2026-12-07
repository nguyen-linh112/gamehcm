package vn.daoduc.game.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.dto.PrivateStateDto;
import vn.daoduc.game.dto.PublicStateDto;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.model.Team;

/** Đổi Room trong bộ nhớ thành DTO an toàn rồi gửi cho client. Gọi khi đang giữ synchronized(room). */
@Component
public class StateBroadcaster {

    private final SimpMessagingTemplate messaging;
    private final GameConfig config;

    public StateBroadcaster(SimpMessagingTemplate messaging, GameConfig config) {
        this.messaging = messaging;
        this.config = config;
    }

    public void broadcast(Room room) {
        messaging.convertAndSend("/topic/room/" + room.getCode() + "/public", toPublic(room));
        room.getPlayers().values().forEach(player -> sendPrivate(room, player));
    }

    public void sendPrivate(Room room, Player player) {
        messaging.convertAndSendToUser(player.getToken(), "/queue/private", toPrivate(room, player));
    }

    public void sendRemoved(Player player) {
        messaging.convertAndSendToUser(player.getToken(), "/queue/private",
                PrivateStateDto.removedNotice());
    }

    PublicStateDto toPublic(Room room) {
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

    PrivateStateDto toPrivate(Room room, Player player) {
        Team team = player.getTeamId() == null ? null : room.getTeams().get(player.getTeamId());
        return new PrivateStateDto(
                player.getId(),
                player.getName(),
                player.getColor(),
                team == null ? null : team.name(),
                team == null ? null : team.pin(),
                false);
    }
}
