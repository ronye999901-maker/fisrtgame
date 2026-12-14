package com.werewolf.game.websocket.controller;

import com.werewolf.game.common.exception.PlayerAlreadyDeadException;
import com.werewolf.game.common.exception.UnauthorizedGameActionException;
import com.werewolf.game.game.dto.ActionRequest;
import com.werewolf.game.game.dto.GameStateDTO;
import com.werewolf.game.game.dto.InvestigationResultDTO;
import com.werewolf.game.game.role.Role;
import com.werewolf.game.game.service.GameEngineService;
import com.werewolf.game.websocket.dto.ChatMessageDTO;
import com.werewolf.game.websocket.dto.GameEventDTO;
import com.werewolf.game.websocket.service.GameEventPublisher;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class GameWebSocketController {

    private final GameEngineService gameEngineService;
    private final GameEventPublisher eventPublisher;

    public GameWebSocketController(GameEngineService gameEngineService, GameEventPublisher eventPublisher) {
        this.gameEngineService = gameEngineService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Handles real-time chat messages during the day (or private werewolf chat at night).
     */
    @MessageMapping("/chat/{roomCode}")
    public void handleChatMessage(
            @DestinationVariable String roomCode,
            @Payload ChatMessageDTO message,
            Principal principal
    ) {
        if (principal == null) return;
        String username = principal.getName();

        GameStateDTO gameState = gameEngineService.getGameState(roomCode, username);
        if (gameState.getMyInfo() == null) return;

        // Dead players cannot chat during active game
        if (!gameState.getMyInfo().isAlive() && !gameState.getCurrentPhase().isFinished()) {
            eventPublisher.sendPrivateMessage(username, "ERROR", "Eliminated players cannot send in-game chat messages.", null);
            return;
        }

        String content = message.getContent() == null ? "" : message.getContent().trim();
        if (content.isEmpty() || content.length() > 500) {
            eventPublisher.sendPrivateMessage(username, "ERROR", "Chat message must be between 1 and 500 characters.", null);
            return;
        }

        message.setSender(username);
        message.setContent(content);

        // Werewolf-only night chat
        if (message.isWerewolfOnly()) {
            if (gameState.getMyInfo().getRole() != Role.WEREWOLF) {
                eventPublisher.sendPrivateMessage(username, "ERROR", "You are not a werewolf.", null);
                return;
            }
            GameEventDTO event = GameEventDTO.of("WEREWOLF_CHAT", roomCode, message.getContent(), message);
            eventPublisher.publishWerewolfEvent(roomCode, event);
        } else {
            // General room chat
            eventPublisher.publishChatMessage(roomCode, message);
        }
    }

    /**
     * Handles real-time player actions sent over WebSockets (Votes, Investigations, Protections).
     */
    @MessageMapping("/game/{roomCode}/action")
    public void handlePlayerAction(
            @DestinationVariable String roomCode,
            @Payload ActionRequest request,
            Principal principal
    ) {
        if (principal == null) return;
        String username = principal.getName();

        try {
            switch (request.getActionType()) {
                case KILL_VOTE -> {
                    gameEngineService.processWerewolfVote(roomCode, username, request.getTargetUserId());
                    GameEventDTO update = GameEventDTO.of("WEREWOLF_TARGET_UPDATE", roomCode, username + " voted for target " + request.getTargetUserId());
                    eventPublisher.publishWerewolfEvent(roomCode, update);
                }
                case PROTECT -> {
                    gameEngineService.processDoctorProtection(roomCode, username, request.getTargetUserId());
                    eventPublisher.sendPrivateMessage(username, "PROTECTION_CONFIRMED", "Protection set for player ID " + request.getTargetUserId(), null);
                }
                case INVESTIGATE -> {
                    InvestigationResultDTO result = gameEngineService.processDetectiveInvestigation(roomCode, username, request.getTargetUserId());
                    eventPublisher.sendPrivateMessage(username, "INVESTIGATION_RESULT", result.getMessage(), result);
                }
                case DAY_VOTE -> {
                    gameEngineService.processDayVote(roomCode, username, request.getTargetUserId());
                    eventPublisher.publishGameEvent(roomCode, "VOTE_CAST", username + " has cast their vote.", null);
                }
            }
        } catch (Exception e) {
            eventPublisher.sendPrivateMessage(username, "ACTION_ERROR", e.getMessage(), null);
        }
    }
}
