package com.werewolf.game;

import com.werewolf.game.auth.dto.RegisterRequest;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.auth.service.AuthService;
import com.werewolf.game.game.dto.GameStateDTO;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.game.repository.PlayerGameRecordRepository;
import com.werewolf.game.game.role.Role;
import com.werewolf.game.game.service.GameEngineService;
import com.werewolf.game.room.dto.CreateRoomRequest;
import com.werewolf.game.room.repository.GameRoomRepository;
import com.werewolf.game.room.service.RoomService;
import com.werewolf.game.websocket.config.WebSocketAuthInterceptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class WebSocketAuthInterceptorTest {

    @Autowired
    private WebSocketAuthInterceptor interceptor;

    @Autowired
    private AuthService authService;

    @Autowired
    private RoomService roomService;

    @Autowired
    private GameEngineService gameEngineService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRoomRepository roomRepository;

    @Autowired
    private GameResultRepository gameResultRepository;

    @Autowired
    private PlayerGameRecordRepository playerGameRecordRepository;

    private final MessageChannel dummyChannel = (message, timeout) -> true;

    @BeforeEach
    void setUp() {
        playerGameRecordRepository.deleteAll();
        gameResultRepository.deleteAll();
        roomRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("WebSocket CONNECT requires valid JWT and SUBSCRIBE enforces room & werewolf channel access")
    void testConnectAndSubscribeAuthorization() {
        String token1 = authService.register(new RegisterRequest("ws1", "ws1@example.com", "password123")).getToken();
        String token2 = authService.register(new RegisterRequest("ws2", "ws2@example.com", "password123")).getToken();
        String token3 = authService.register(new RegisterRequest("ws3", "ws3@example.com", "password123")).getToken();
        String token4 = authService.register(new RegisterRequest("ws4", "ws4@example.com", "password123")).getToken();
        String outsiderToken = authService.register(new RegisterRequest("wsOut", "wsout@example.com", "password123")).getToken();

        // Missing token on CONNECT must fail
        StompHeaderAccessor noAuthAccessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        noAuthAccessor.setLeaveMutable(true);
        Message<?> noAuthMsg = MessageBuilder.createMessage(new byte[0], noAuthAccessor.getMessageHeaders());
        assertThrows(MessagingException.class, () -> interceptor.preSend(noAuthMsg, dummyChannel));

        // Valid token on CONNECT sets user Principal
        StompHeaderAccessor validConnect = StompHeaderAccessor.create(StompCommand.CONNECT);
        validConnect.addNativeHeader("Authorization", "Bearer " + token1);
        validConnect.setLeaveMutable(true);
        Message<?> connectMsg = MessageBuilder.createMessage(new byte[0], validConnect.getMessageHeaders());
        interceptor.preSend(connectMsg, dummyChannel);
        assertNotNull(validConnect.getUser());
        assertEquals("ws1", validConnect.getUser().getName());

        // Setup room and game
        String roomCode = roomService.createRoom("ws1", new CreateRoomRequest(4, 4)).getRoomCode();
        roomService.joinRoom(roomCode, "ws2");
        roomService.joinRoom(roomCode, "ws3");
        roomService.joinRoom(roomCode, "ws4");
        gameEngineService.initializeGame(roomCode, "ws1");

        String werewolfUser = null;
        String villagerUser = null;
        for (int i = 1; i <= 4; i++) {
            String u = "ws" + i;
            GameStateDTO s = gameEngineService.getGameState(roomCode, u);
            if (s.getMyInfo().getRole() == Role.WEREWOLF) {
                werewolfUser = u;
            } else {
                villagerUser = u;
            }
        }
        assertNotNull(werewolfUser);
        assertNotNull(villagerUser);

        // Werewolf can subscribe to /werewolves
        StompHeaderAccessor wolfSub = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        wolfSub.setDestination("/topic/game/" + roomCode + "/werewolves");
        String finalWerewolf = werewolfUser;
        wolfSub.setUser(() -> finalWerewolf);
        assertDoesNotThrow(() -> interceptor.preSend(MessageBuilder.createMessage(new byte[0], wolfSub.getMessageHeaders()), dummyChannel));

        // Non-werewolf cannot subscribe to /werewolves
        StompHeaderAccessor villagerWolfSub = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        villagerWolfSub.setDestination("/topic/game/" + roomCode + "/werewolves");
        String finalVillager = villagerUser;
        villagerWolfSub.setUser(() -> finalVillager);
        assertThrows(MessagingException.class, () -> interceptor.preSend(MessageBuilder.createMessage(new byte[0], villagerWolfSub.getMessageHeaders()), dummyChannel));

        // Outsider cannot subscribe to public room events
        StompHeaderAccessor outsiderSub = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        outsiderSub.setDestination("/topic/game/" + roomCode + "/events");
        outsiderSub.setUser(() -> "wsOut");
        assertThrows(MessagingException.class, () -> interceptor.preSend(MessageBuilder.createMessage(new byte[0], outsiderSub.getMessageHeaders()), dummyChannel));
    }
}
