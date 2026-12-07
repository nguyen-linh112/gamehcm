package vn.daoduc.game.security;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.service.RoomRegistry;

import java.security.Principal;

/**
 * Chặn gian lận qua WebSocket:
 * - Client không được tự gửi thẳng vào /topic hoặc /queue (giả mạo thông báo của server).
 * - Client chỉ được nghe phòng của chính mình.
 */
@Component
public class StompGuardInterceptor implements ChannelInterceptor {

    private final RoomRegistry registry;

    public StompGuardInterceptor(RoomRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        String destination = accessor.getDestination();
        if (accessor.getCommand() == StompCommand.SEND) {
            return destination != null && destination.startsWith("/app/") ? message : null;
        }
        if (accessor.getCommand() == StompCommand.SUBSCRIBE) {
            return maySubscribe(accessor.getUser(), destination) ? message : null;
        }
        return message;
    }

    private boolean maySubscribe(Principal user, String destination) {
        if (user == null || destination == null) {
            return false;
        }
        if (destination.equals("/user/queue/private") || destination.equals("/user/queue/errors")) {
            return true;
        }
        return registry.findRoomByToken(user.getName())
                .map(Room::getCode)
                .map(code -> destination.equals("/topic/room/" + code + "/public"))
                .orElse(false);
    }
}
