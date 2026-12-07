package vn.daoduc.game.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import vn.daoduc.game.security.StompGuardInterceptor;
import vn.daoduc.game.security.TokenHandshakeHandler;
import vn.daoduc.game.security.TokenHandshakeInterceptor;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final TokenHandshakeInterceptor handshakeInterceptor;
    private final StompGuardInterceptor guardInterceptor;

    public WebSocketConfig(TokenHandshakeInterceptor handshakeInterceptor,
                           StompGuardInterceptor guardInterceptor) {
        this.handshakeInterceptor = handshakeInterceptor;
        this.guardInterceptor = guardInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Xử lý tin nhắn của một máy theo đúng thứ tự gửi (subscribe xong mới tới sync)
        registry.setPreserveReceiveOrder(true);
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .addInterceptors(handshakeInterceptor)
                .setHandshakeHandler(new TokenHandshakeHandler())
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
        // Trạng thái mới không được tới trước trạng thái cũ
        registry.setPreservePublishOrder(true);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(guardInterceptor);
    }
}
