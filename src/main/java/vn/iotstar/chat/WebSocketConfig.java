package vn.iotstar.chat;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor acc =
                        MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (acc == null) return message;
                StompCommand cmd = acc.getCommand();
                String dest = String.valueOf(acc.getDestination());
                boolean admin = acc.getUser() instanceof Authentication auth
                        && auth.getAuthorities().stream()
                               .anyMatch(g -> "ROLE_ADMIN".equals(g.getAuthority()));

                // Khách chỉ được subscribe đúng 1 phòng, không dùng được ký tự đại diện *
                if (cmd == StompCommand.SUBSCRIBE && !admin
                        && !dest.matches("/topic/chat/[0-9a-f-]{36}")) {
                    throw new MessagingException("Không có quyền subscribe");
                }
                // Cấm client gửi thẳng vào /topic; /app/admin.* chỉ dành cho admin
                if (cmd == StompCommand.SEND && (!dest.startsWith("/app/")
                        || (dest.startsWith("/app/admin.") && !admin))) {
                    throw new MessagingException("Không có quyền gửi");
                }
                return message;
            }
        });
    }
}
