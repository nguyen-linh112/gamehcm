package vn.daoduc.game.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import vn.daoduc.game.dto.PrivateStateDto;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;

/** Gửi trạng thái cho client. Gọi khi đang giữ synchronized(room). */
@Component
public class StateBroadcaster {

    private final SimpMessagingTemplate messaging;
    private final ViewMapper views;

    public StateBroadcaster(SimpMessagingTemplate messaging, ViewMapper views) {
        this.messaging = messaging;
        this.views = views;
    }

    /** Có thay đổi chung (vào phòng, bắt đầu, tạm dừng...): gửi cho tất cả. */
    public void broadcast(Room room) {
        sendPublic(room);
        room.getPlayers().values().forEach(player -> sendPlayer(room, player));
        sendHost(room);
    }

    public void sendPublic(Room room) {
        messaging.convertAndSend("/topic/room/" + room.getCode() + "/public", views.toPublic(room));
    }

    /** Một người vừa làm gì đó: chỉ người đó và màn chiếu cần biết. */
    public void sendProgress(Room room, Player player) {
        sendPlayer(room, player);
        sendHost(room);
    }

    public void sendPlayer(Room room, Player player) {
        messaging.convertAndSendToUser(player.getToken(), "/queue/private", views.toPrivate(room, player));
    }

    public void sendHost(Room room) {
        messaging.convertAndSendToUser(room.getHostToken(), "/queue/host", views.toHost(room));
    }

    public void sendRemoved(Player player) {
        messaging.convertAndSendToUser(player.getToken(), "/queue/private",
                PrivateStateDto.removedNotice());
    }
}
