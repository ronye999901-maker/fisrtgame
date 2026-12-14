package com.werewolf.game.websocket.service;

import com.werewolf.game.common.exception.GameNotFoundException;
import com.werewolf.game.common.exception.InvalidGamePhaseException;
import com.werewolf.game.game.dto.GameStateDTO;
import com.werewolf.game.game.dto.NightResultDTO;
import com.werewolf.game.game.dto.VoteResultDTO;
import com.werewolf.game.game.service.GameEngineService;
import com.werewolf.game.game.state.GamePhase;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.*;

@Service
public class GameTimerService {

    private static final Logger log = LoggerFactory.getLogger(GameTimerService.class);

    public static final int NIGHT_DURATION_SECONDS = 30;
    public static final int DISCUSSION_DURATION_SECONDS = 60;
    public static final int VOTING_DURATION_SECONDS = 30;
    public static final int GAME_CLEANUP_DELAY_MINUTES = 5;

    private final GameEngineService gameEngineService;
    private final GameEventPublisher eventPublisher;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "werewolf-game-timer");
        thread.setDaemon(true);
        return thread;
    });

    private final Map<String, ScheduledFuture<?>> activeTimers = new ConcurrentHashMap<>();

    public GameTimerService(@Lazy GameEngineService gameEngineService, GameEventPublisher eventPublisher) {
        this.gameEngineService = gameEngineService;
        this.eventPublisher = eventPublisher;
    }

    public void startNightPhaseTimer(String roomCode) {
        cancelExistingTimer(roomCode);
        eventPublisher.publishPhaseChange(roomCode, "NIGHT_STARTED", Map.of("durationSeconds", NIGHT_DURATION_SECONDS));

        ScheduledFuture<?> future = scheduler.schedule(() -> {
            try {
                log.info("Night timer expired for room {}. Resolving night phase...", roomCode);
                NightResultDTO result = gameEngineService.resolveNightPhase(roomCode);
                eventPublisher.publishGameEvent(roomCode, "NIGHT_RESOLVED", result.getAnnouncement(), result);

                GameStateDTO state = gameEngineService.getGameState(roomCode, "SYSTEM");
                if (state.getCurrentPhase() == GamePhase.GAME_OVER) {
                    eventPublisher.publishPhaseChange(roomCode, "GAME_OVER", Map.of("winner", state.getWinner()));
                } else {
                    startDiscussionPhaseTimer(roomCode);
                }
            } catch (GameNotFoundException | InvalidGamePhaseException e) {
                log.debug("Skipping night timer transition for room {}: {}", roomCode, e.getMessage());
            } catch (Exception e) {
                log.error("Error auto-resolving night phase for room {}", roomCode, e);
            }
        }, NIGHT_DURATION_SECONDS, TimeUnit.SECONDS);

        activeTimers.put(roomCode, future);
    }

    public void startDiscussionPhaseTimer(String roomCode) {
        cancelExistingTimer(roomCode);
        eventPublisher.publishPhaseChange(roomCode, "DAY_STARTED", Map.of("durationSeconds", DISCUSSION_DURATION_SECONDS));

        ScheduledFuture<?> future = scheduler.schedule(() -> {
            try {
                log.info("Discussion timer expired for room {}. Transitioning to day voting...", roomCode);
                gameEngineService.startDayVoting(roomCode);
                startVotingPhaseTimer(roomCode);
            } catch (GameNotFoundException | InvalidGamePhaseException e) {
                log.debug("Skipping discussion timer transition for room {}: {}", roomCode, e.getMessage());
            } catch (Exception e) {
                log.error("Error transitioning to voting for room {}", roomCode, e);
            }
        }, DISCUSSION_DURATION_SECONDS, TimeUnit.SECONDS);

        activeTimers.put(roomCode, future);
    }

    public void startVotingPhaseTimer(String roomCode) {
        cancelExistingTimer(roomCode);
        eventPublisher.publishPhaseChange(roomCode, "VOTING_STARTED", Map.of("durationSeconds", VOTING_DURATION_SECONDS));

        ScheduledFuture<?> future = scheduler.schedule(() -> {
            try {
                log.info("Voting timer expired for room {}. Resolving day votes...", roomCode);
                VoteResultDTO result = gameEngineService.resolveDayVoting(roomCode);
                eventPublisher.publishGameEvent(roomCode, "VOTE_RESOLVED", result.getAnnouncement(), result);

                GameStateDTO state = gameEngineService.getGameState(roomCode, "SYSTEM");
                if (state.getCurrentPhase() == GamePhase.GAME_OVER) {
                    eventPublisher.publishPhaseChange(roomCode, "GAME_OVER", Map.of("winner", state.getWinner()));
                } else {
                    startNightPhaseTimer(roomCode);
                }
            } catch (GameNotFoundException | InvalidGamePhaseException e) {
                log.debug("Skipping voting timer transition for room {}: {}", roomCode, e.getMessage());
            } catch (Exception e) {
                log.error("Error auto-resolving day voting for room {}", roomCode, e);
            }
        }, VOTING_DURATION_SECONDS, TimeUnit.SECONDS);

        activeTimers.put(roomCode, future);
    }

    public void cancelExistingTimer(String roomCode) {
        ScheduledFuture<?> existing = activeTimers.remove(roomCode);
        if (existing != null && !existing.isDone()) {
            existing.cancel(false);
        }
    }

    public void scheduleGameCleanup(Runnable cleanupTask) {
        scheduler.schedule(cleanupTask, GAME_CLEANUP_DELAY_MINUTES, TimeUnit.MINUTES);
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }
}
