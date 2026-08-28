package com.werewolf.game.websocket.service;

import com.werewolf.game.websocket.dto.ChatMessageDTO;
import com.werewolf.game.websocket.dto.GameEventDTO;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class GameEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public GameEventPublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Broadcasts general game events (e.g. state changes, player actions) to all players in a room.
     */
    public void publishGameEvent(String roomCode, String eventType, String message, Object payload) {
        GameEventDTO event = GameEventDTO.of(eventType, roomCode, message, payload);
        messagingTemplate.convertAndSend("/topic/game/" + roomCode + "/events", event);
        messagingTemplate.convertAndSend("/topic/game/" + roomCode, event);
    }

    /**
     * Broadcasts phase changes (e.g. NIGHT_STARTED, DAY_STARTED, VOTING_STARTED, GAME_OVER).
     */
    public void publishPhaseChange(String roomCode, String phaseName, Object phaseData) {
        GameEventDTO event = GameEventDTO.of(phaseName, roomCode, "Phase changed to " + phaseName, phaseData);
        messagingTemplate.convertAndSend("/topic/game/" + roomCode + "/phase", event);
    }

    /**
     * Broadcasts daytime chat messages to everyone in the room.
     */
    public void publishChatMessage(String roomCode, ChatMessageDTO message) {
        messagingTemplate.convertAndSend("/topic/game/" + roomCode + "/chat", message);
    }

    /**
     * Broadcasts werewolf-only chat messages and night target selections strictly to the werewolf channel.
     */
    public void publishWerewolfEvent(String roomCode, GameEventDTO event) {
        messagingTemplate.convertAndSend("/topic/game/" + roomCode + "/werewolves", event);
    }

    /**
     * Sends private secret messages (e.g. ROLE_ASSIGNED, INVESTIGATION_RESULT) directly to an individual player.
     */
    public void sendPrivateMessage(String username, String eventType, String message, Object payload) {
        GameEventDTO event = new GameEventDTO(eventType, null, message, payload);
        messagingTemplate.convertAndSendToUser(username, "/queue/private", event);
    }
}
