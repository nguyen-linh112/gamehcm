package vn.daoduc.game.security;

import org.springframework.http.server.ServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

import java.security.Principal;
import java.util.Map;

/** Gắn Principal có name = token, nhờ đó gửi tin riêng được bằng convertAndSendToUser(token, ...). */
public class TokenHandshakeHandler extends DefaultHandshakeHandler {

    @Override
    protected Principal determineUser(ServerHttpRequest request, WebSocketHandler wsHandler,
                                      Map<String, Object> attributes) {
        String token = (String) attributes.get(TokenHandshakeInterceptor.TOKEN_ATTRIBUTE);
        return () -> token;
    }
}
