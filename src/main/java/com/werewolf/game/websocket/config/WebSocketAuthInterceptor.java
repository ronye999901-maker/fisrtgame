package com.werewolf.game.websocket.config;

import com.werewolf.game.auth.security.JwtService;
import com.werewolf.game.game.service.GameEngineService;
import com.werewolf.game.room.service.RoomService;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final Pattern ROOM_TOPIC_PATTERN = Pattern.compile("^/topic/game/([^/]+)(?:/(.*))?$");

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final GameEngineService gameEngineService;
    private final RoomService roomService;

    public WebSocketAuthInterceptor(
            JwtService jwtService,
            UserDetailsService userDetailsService,
            @Lazy GameEngineService gameEngineService,
            @Lazy RoomService roomService
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.gameEngineService = gameEngineService;
        this.roomService = roomService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command)) {
            authenticateConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(command)) {
            authorizeSubscribe(accessor);
        }

        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new MessagingException("Missing or invalid Authorization header for WebSocket CONNECT");
        }

        String token = authHeader.substring(7);
        try {
            String username = jwtService.extractUsername(token);
            if (username == null || !jwtService.isTokenValid(token, username)) {
                throw new MessagingException("Invalid or expired JWT token");
            }
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities()
            );
            accessor.setUser(auth);
        } catch (MessagingException e) {
            throw e;
        } catch (Exception e) {
            throw new MessagingException("WebSocket authentication failed", e);
        }
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        Principal user = accessor.getUser();
        if (user == null) {
            throw new MessagingException("Unauthenticated WebSocket subscription rejected");
        }

        String destination = accessor.getDestination();
        if (destination == null) {
            return;
        }

        Matcher matcher = ROOM_TOPIC_PATTERN.matcher(destination);
        if (!matcher.matches()) {
            return;
        }

        String roomCode = matcher.group(1);
        String subTopic = matcher.group(2);
        String username = user.getName();

        if ("werewolves".equals(subTopic)) {
            if (!gameEngineService.isWerewolfInGame(roomCode, username)) {
                throw new MessagingException("Only werewolves in an active game can subscribe to the werewolf channel");
            }
            return;
        }

        if (!roomService.isUserInRoom(roomCode, username)
                && !gameEngineService.isPlayerInGame(roomCode, username)) {
            throw new MessagingException("Not authorized to subscribe to room " + roomCode);
        }
    }
}
