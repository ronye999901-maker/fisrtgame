package com.werewolf.game;

import com.werewolf.game.websocket.dto.ChatMessageDTO;
import com.werewolf.game.websocket.dto.GameEventDTO;
import com.werewolf.game.websocket.service.GameEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameEventPublisherTest {

    private GameEventPublisher eventPublisher;
    private List<String> sentDestinations;
    private List<Object> sentPayloads;

    @BeforeEach
    void setUp() {
        sentDestinations = new ArrayList<>();
        sentPayloads = new ArrayList<>();

        // Test double channel that intercepts convertAndSend calls cleanly without bytecode instrumentation
        MessageChannel dummyChannel = new MessageChannel() {
            @Override
            public boolean send(Message<?> message, long timeout) {
                return true;
            }

            @Override
            public boolean send(Message<?> message) {
                return true;
            }
        };

        SimpMessagingTemplate testTemplate = new SimpMessagingTemplate(dummyChannel) {
            @Override
            public void convertAndSend(String destination, Object payload) {
                sentDestinations.add(destination);
                sentPayloads.add(payload);
            }

            @Override
            public void convertAndSendToUser(String user, String destination, Object payload) {
                sentDestinations.add("/user/" + user + destination);
                sentPayloads.add(payload);
            }
        };

        eventPublisher = new GameEventPublisher(testTemplate);
    }

    @Test
    @DisplayName("Should publish game events to public topic destinations")
    void testPublishGameEvent() {
        eventPublisher.publishGameEvent("ABC123", "GAME_STARTED", "The game has begun!", null);

        assertTrue(sentDestinations.contains("/topic/game/ABC123/events"));
        assertTrue(sentDestinations.contains("/topic/game/ABC123"));

        GameEventDTO event = (GameEventDTO) sentPayloads.get(0);
        assertEquals("GAME_STARTED", event.getEventType());
        assertEquals("ABC123", event.getRoomCode());
        assertEquals("The game has begun!", event.getMessage());
    }

    @Test
    @DisplayName("Should publish private message to user queue")
    void testSendPrivateMessage() {
        eventPublisher.sendPrivateMessage("sayan", "ROLE_ASSIGNED", "You are the WEREWOLF", null);

        assertTrue(sentDestinations.contains("/user/sayan/queue/private"));

        GameEventDTO event = (GameEventDTO) sentPayloads.get(0);
        assertEquals("ROLE_ASSIGNED", event.getEventType());
        assertEquals("You are the WEREWOLF", event.getMessage());
    }

    @Test
    @DisplayName("Should broadcast chat messages to chat topic")
    void testPublishChatMessage() {
        ChatMessageDTO chat = new ChatMessageDTO("alex", "I suspect player 3", false);
        eventPublisher.publishChatMessage("XYZ999", chat);

        assertTrue(sentDestinations.contains("/topic/game/XYZ999/chat"));
        assertEquals(chat, sentPayloads.get(0));
    }
}
