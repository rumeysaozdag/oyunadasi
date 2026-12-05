package com.oyunadasi.websocket;

import com.oyunadasi.repository.UserRepository;
import com.oyunadasi.room.RoomState;
import com.oyunadasi.room.RoomStore;
import com.oyunadasi.security.AuthenticatedUser;
import com.oyunadasi.security.JwtService;
import io.jsonwebtoken.Claims;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final Pattern ROOM_TOPIC_PATTERN = Pattern.compile(
            "^/topic/rooms/([A-Z0-9]{4,16})(?:/.*)?$",
            Pattern.CASE_INSENSITIVE
    );

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RoomStore roomStore;

    public WebSocketAuthChannelInterceptor(
            JwtService jwtService,
            UserRepository userRepository,
            RoomStore roomStore
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.roomStore = roomStore;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscribe(accessor);
        } else if (StompCommand.SEND.equals(accessor.getCommand())) {
            requireAuthenticated(accessor);
        }

        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null) {
            authHeader = accessor.getFirstNativeHeader("authorization");
        }
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new MessagingException("WebSocket bağlantısı için geçerli JWT token gereklidir.");
        }

        String token = authHeader.substring(7).trim();
        try {
            Claims claims = jwtService.parseToken(token);
            Long userId = Long.parseLong(claims.getSubject());
            var user = userRepository.findById(userId)
                    .orElseThrow(() -> new MessagingException("Kullanıcı bulunamadı."));

            AuthenticatedUser principal = new AuthenticatedUser(
                    user.getId(),
                    user.getUsername(),
                    user.isGuest()
            );
            String role = user.isGuest() ? "ROLE_GUEST" : "ROLE_USER";
            var authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority(role))
            );
            accessor.setUser(authentication);
        } catch (MessagingException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new MessagingException("Geçersiz veya süresi dolmuş WebSocket token.");
        }
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        AuthenticatedUser user = requireAuthenticated(accessor);
        String destination = accessor.getDestination();
        if (destination == null) {
            return;
        }

        Matcher matcher = ROOM_TOPIC_PATTERN.matcher(destination.trim());
        if (matcher.matches()) {
            String roomCode = matcher.group(1).toUpperCase(Locale.ROOT);
            RoomState room = roomStore.findByCode(roomCode)
                    .orElseThrow(() -> new MessagingException("Oda bulunamadı: " + roomCode));
            boolean isMember = room.getPlayers().stream()
                    .anyMatch(p -> p.getUserId().equals(user.userId()));
            if (!isMember) {
                throw new MessagingException("Bu odanın canlı kanalına abone olma yetkiniz yok.");
            }
        }
    }

    private AuthenticatedUser requireAuthenticated(StompHeaderAccessor accessor) {
        if (accessor.getUser() instanceof UsernamePasswordAuthenticationToken auth
                && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        if (accessor.getUser() instanceof AuthenticatedUser user) {
            return user;
        }
        throw new MessagingException("Yetkisiz WebSocket işlemi.");
    }
}
