package vn.daoduc.game.service;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/** Theo dõi ai đang online để màn chiếu làm mờ người mất kết nối. */
@Component
public class PresenceListener {

    private final RoomService roomService;

    public PresenceListener(RoomService roomService) {
        this.roomService = roomService;
    }

    @EventListener
    public void onConnected(SessionConnectedEvent event) {
        String sessionId = SimpMessageHeaderAccessor.getSessionId(event.getMessage().getHeaders());
        if (event.getUser() != null && sessionId != null) {
            roomService.connected(event.getUser().getName(), sessionId);
        }
    }

    @EventListener
    public void onDisconnected(SessionDisconnectEvent event) {
        if (event.getUser() != null) {
            roomService.disconnected(event.getUser().getName(), event.getSessionId());
        }
    }
}
