package com.werewolf.game.game.service;

import com.werewolf.game.common.exception.*;
import com.werewolf.game.game.action.ActionType;
import com.werewolf.game.game.action.PlayerAction;
import com.werewolf.game.game.dto.*;
import com.werewolf.game.game.model.Game;
import com.werewolf.game.game.model.GamePlayer;
import com.werewolf.game.game.model.GameResult;
import com.werewolf.game.game.model.PlayerGameRecord;
import com.werewolf.game.game.model.Winner;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.game.repository.PlayerGameRecordRepository;
import com.werewolf.game.game.role.Role;
import com.werewolf.game.game.role.Team;
import com.werewolf.game.game.state.GamePhase;
import com.werewolf.game.room.model.GameRoom;
import com.werewolf.game.room.model.RoomPlayer;
import com.werewolf.game.room.model.RoomStatus;
import com.werewolf.game.room.repository.GameRoomRepository;
import com.werewolf.game.websocket.service.GameEventPublisher;
import com.werewolf.game.websocket.service.GameTimerService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class GameEngineService {

    private final GameRoomRepository roomRepository;
    private final GameResultRepository gameResultRepository;
    private final PlayerGameRecordRepository playerGameRecordRepository;
    private final RoleDistributor roleDistributor;
    private final GameEventPublisher eventPublisher;
    private final GameTimerService gameTimerService;

    // Active in-memory games mapped by roomCode
    private final Map<String, Game> activeGames = new ConcurrentHashMap<>();
    // Per-game lock objects for thread-safe state mutation
    private final Map<String, Object> gameLocks = new ConcurrentHashMap<>();

    public GameEngineService(
            GameRoomRepository roomRepository,
            GameResultRepository gameResultRepository,
            PlayerGameRecordRepository playerGameRecordRepository,
            RoleDistributor roleDistributor,
            GameEventPublisher eventPublisher,
            @Lazy GameTimerService gameTimerService
    ) {
        this.roomRepository = roomRepository;
        this.gameResultRepository = gameResultRepository;
        this.playerGameRecordRepository = playerGameRecordRepository;
        this.roleDistributor = roleDistributor;
        this.eventPublisher = eventPublisher;
        this.gameTimerService = gameTimerService;
    }

    private Object getLock(String roomCode) {
        return gameLocks.computeIfAbsent(roomCode, k -> new Object());
    }

    @Transactional
    public GameStateDTO initializeGame(String roomCode, String hostUsername) {
        synchronized (getLock(roomCode)) {
            GameRoom room = roomRepository.findByRoomCode(roomCode)
                    .orElseThrow(() -> new RoomNotFoundException("Room not found: " + roomCode));

            if (!room.getHost().getUsername().equals(hostUsername)) {
                throw new UnauthorizedGameActionException("Only the room host can start the game");
            }

            if (room.getStatus() != RoomStatus.WAITING) {
                throw new GameAlreadyStartedException("Game in room " + roomCode + " has already started or finished");
            }

            if (room.getPlayers().size() < room.getMinPlayers()) {
                throw new UnauthorizedGameActionException("Need at least " + room.getMinPlayers() + " players to start");
            }

            room.setStatus(RoomStatus.IN_GAME);
            roomRepository.save(room);

            String gameId = UUID.randomUUID().toString();
            Game game = new Game(gameId, roomCode, room.getId());

            // Populate players
            List<GamePlayer> gamePlayers = new ArrayList<>();
            for (RoomPlayer rp : room.getPlayers()) {
                GamePlayer gp = new GamePlayer(rp.getUser().getId(), rp.getUser().getUsername());
                gamePlayers.add(gp);
                game.addPlayer(gp);
            }

            // Distribute roles
            roleDistributor.distributeRoles(gamePlayers);

            // Set initial Night phase
            game.setCurrentPhase(GamePhase.NIGHT);
            game.setPhaseStartTime(LocalDateTime.now());
            game.setPhaseEndTime(LocalDateTime.now().plusSeconds(GameTimerService.NIGHT_DURATION_SECONDS));

            activeGames.put(roomCode, game);

            // Notify players of their secret roles and start server-authoritative night timer
            for (GamePlayer gp : gamePlayers) {
                eventPublisher.sendPrivateMessage(
                        gp.getUsername(),
                        "ROLE_ASSIGNED",
                        "Your secret role is: " + gp.getRole(),
                        buildGameStateDTO(game, gp.getUsername())
                );
            }
            gameTimerService.startNightPhaseTimer(roomCode);

            return buildGameStateDTO(game, hostUsername);
        }
    }

    public GameStateDTO getGameState(String roomCode, String username) {
        Game game = getActiveGame(roomCode);
        return buildGameStateDTO(game, username);
    }

    public GameStateDTO getGameStateForPlayer(String roomCode, String username) {
        GameStateDTO state = getGameState(roomCode, username);
        if (state.getMyInfo() == null) {
            throw new UnauthorizedGameActionException("You are not a participant in room " + roomCode);
        }
        return state;
    }

    public boolean isPlayerInGame(String roomCode, String username) {
        Game game = activeGames.get(roomCode);
        if (game == null) {
            return false;
        }
        return game.getAllPlayers().stream().anyMatch(p -> p.getUsername().equals(username));
    }

    public boolean isWerewolfInGame(String roomCode, String username) {
        Game game = activeGames.get(roomCode);
        if (game == null) {
            return false;
        }
        return game.getAllPlayers().stream()
                .anyMatch(p -> p.getUsername().equals(username) && p.getRole() == Role.WEREWOLF);
    }

    public void processWerewolfVote(String roomCode, String werewolfUsername, Long targetUserId) {
        synchronized (getLock(roomCode)) {
            Game game = getActiveGame(roomCode);
            validatePhase(game, GamePhase.NIGHT);

            GamePlayer werewolf = getLivingPlayer(game, werewolfUsername);
            if (werewolf.getRole() != Role.WEREWOLF) {
                throw new UnauthorizedGameActionException("Only werewolves can vote to kill at night");
            }

            GamePlayer target = getLivingPlayerById(game, targetUserId);
            if (target.getRole() == Role.WEREWOLF) {
                throw new InvalidVoteException("Werewolves cannot target other werewolves");
            }

            game.getNightWerewolfVotes().put(werewolf.getUserId(), targetUserId);
            game.getActionHistory().add(new PlayerAction(
                    werewolf.getUserId(),
                    werewolf.getUsername(),
                    ActionType.KILL_VOTE,
                    target.getUserId(),
                    target.getUsername(),
                    game.getRoundNumber()
            ));
        }
    }

    public void processDoctorProtection(String roomCode, String doctorUsername, Long targetUserId) {
        synchronized (getLock(roomCode)) {
            Game game = getActiveGame(roomCode);
            validatePhase(game, GamePhase.NIGHT);

            GamePlayer doctor = getLivingPlayer(game, doctorUsername);
            if (doctor.getRole() != Role.DOCTOR) {
                throw new UnauthorizedGameActionException("Only the doctor can protect a player");
            }

            GamePlayer target = getLivingPlayerById(game, targetUserId);
            game.setDoctorProtectedTargetId(target.getUserId());

            game.getActionHistory().add(new PlayerAction(
                    doctor.getUserId(),
                    doctor.getUsername(),
                    ActionType.PROTECT,
                    target.getUserId(),
                    target.getUsername(),
                    game.getRoundNumber()
            ));
        }
    }

    public InvestigationResultDTO processDetectiveInvestigation(String roomCode, String detectiveUsername, Long targetUserId) {
        synchronized (getLock(roomCode)) {
            Game game = getActiveGame(roomCode);
            validatePhase(game, GamePhase.NIGHT);

            GamePlayer detective = getLivingPlayer(game, detectiveUsername);
            if (detective.getRole() != Role.DETECTIVE) {
                throw new UnauthorizedGameActionException("Only the detective can investigate players");
            }

            GamePlayer target = getLivingPlayerById(game, targetUserId);
            boolean isWerewolf = (target.getRole() == Role.WEREWOLF);

            game.getDetectiveInvestigations().put(detective.getUserId(), targetUserId);
            game.getActionHistory().add(new PlayerAction(
                    detective.getUserId(),
                    detective.getUsername(),
                    ActionType.INVESTIGATE,
                    target.getUserId(),
                    target.getUsername(),
                    game.getRoundNumber()
            ));

            String message = target.getUsername() + " is " + (isWerewolf ? "a WEREWOLF! 🐺" : "NOT a Werewolf. 🛡️");
            return new InvestigationResultDTO(target.getUserId(), target.getUsername(), isWerewolf, message);
        }
    }

    @Transactional
    public NightResultDTO resolveNightPhase(String roomCode) {
        synchronized (getLock(roomCode)) {
            Game game = getActiveGame(roomCode);
            validatePhase(game, GamePhase.NIGHT);

            // 1. Tally Werewolf votes
            Map<Long, Integer> targetTally = new HashMap<>();
            for (Long targetId : game.getNightWerewolfVotes().values()) {
                targetTally.put(targetId, targetTally.getOrDefault(targetId, 0) + 1);
            }

            Long chosenVictimId = null;
            int highestVotes = 0;
            for (Map.Entry<Long, Integer> entry : targetTally.entrySet()) {
                if (entry.getValue() > highestVotes) {
                    highestVotes = entry.getValue();
                    chosenVictimId = entry.getKey();
                }
            }

            Long protectedTargetId = game.getDoctorProtectedTargetId();
            boolean someoneDied = false;
            String victimUsername = null;
            boolean protectedByDoctor = false;
            String announcement;

            if (chosenVictimId != null) {
                GamePlayer victim = game.getPlayer(chosenVictimId);
                if (victim != null) {
                    victimUsername = victim.getUsername();
                    if (chosenVictimId.equals(protectedTargetId)) {
                        protectedByDoctor = true;
                        announcement = "The sun rises over the village. The doctor's protection saved a life! Nobody died tonight.";
                    } else {
                        victim.eliminate("Killed by Werewolves during the night");
                        someoneDied = true;
                        announcement = "The sun rises over the village. Tragically, " + victimUsername + " was eliminated by Werewolves!";
                    }
                } else {
                    announcement = "The sun rises. Nobody died tonight.";
                }
            } else {
                announcement = "The sun rises. Nobody died tonight.";
            }

            game.setNightSummary(announcement);
            game.clearNightActions();

            // Check if game ended after night kill
            Winner winner = game.checkWinCondition();
            if (winner != Winner.NONE) {
                finishGame(game, winner);
            } else {
                game.setCurrentPhase(GamePhase.DAY_DISCUSSION);
                game.setPhaseStartTime(LocalDateTime.now());
                game.setPhaseEndTime(LocalDateTime.now().plusSeconds(60));
            }

            return new NightResultDTO(chosenVictimId, victimUsername, protectedByDoctor, someoneDied, announcement);
        }
    }

    public void startDayVoting(String roomCode) {
        synchronized (getLock(roomCode)) {
            Game game = getActiveGame(roomCode);
            if (game.getCurrentPhase() != GamePhase.DAY_DISCUSSION) {
                throw new InvalidGamePhaseException("Can only start voting from Day Discussion phase");
            }
            game.setCurrentPhase(GamePhase.DAY_VOTING);
            game.setPhaseStartTime(LocalDateTime.now());
            game.setPhaseEndTime(LocalDateTime.now().plusSeconds(30));
        }
    }

    public void processDayVote(String roomCode, String voterUsername, Long targetUserId) {
        synchronized (getLock(roomCode)) {
            Game game = getActiveGame(roomCode);
            validatePhase(game, GamePhase.DAY_VOTING);

            GamePlayer voter = getLivingPlayer(game, voterUsername);
            if (voter.getUserId().equals(targetUserId)) {
                throw new InvalidVoteException("You cannot vote for yourself");
            }

            GamePlayer target = getLivingPlayerById(game, targetUserId);

            game.getDayVotes().put(voter.getUserId(), targetUserId);
            game.getActionHistory().add(new PlayerAction(
                    voter.getUserId(),
                    voter.getUsername(),
                    ActionType.DAY_VOTE,
                    target.getUserId(),
                    target.getUsername(),
                    game.getRoundNumber()
            ));
        }
    }

    @Transactional
    public VoteResultDTO resolveDayVoting(String roomCode) {
        synchronized (getLock(roomCode)) {
            Game game = getActiveGame(roomCode);
            validatePhase(game, GamePhase.DAY_VOTING);

            // Tally votes
            Map<Long, Integer> voteCounts = new HashMap<>();
            for (Long targetId : game.getDayVotes().values()) {
                voteCounts.put(targetId, voteCounts.getOrDefault(targetId, 0) + 1);
            }

            Map<String, Integer> usernameTally = new HashMap<>();
            for (Map.Entry<Long, Integer> e : voteCounts.entrySet()) {
                GamePlayer p = game.getPlayer(e.getKey());
                if (p != null) {
                    usernameTally.put(p.getUsername(), e.getValue());
                }
            }

            Long topCandidateId = null;
            int maxVotes = 0;
            boolean isTie = false;

            for (Map.Entry<Long, Integer> entry : voteCounts.entrySet()) {
                if (entry.getValue() > maxVotes) {
                    maxVotes = entry.getValue();
                    topCandidateId = entry.getKey();
                    isTie = false;
                } else if (entry.getValue() == maxVotes && maxVotes > 0) {
                    isTie = true;
                }
            }

            Long eliminatedUserId = null;
            String eliminatedUsername = null;
            Role revealedRole = null;
            String announcement;

            if (isTie || topCandidateId == null || maxVotes == 0) {
                announcement = "The village was divided! Voting ended in a tie or no votes were cast. Nobody was executed.";
            } else {
                GamePlayer condemned = game.getPlayer(topCandidateId);
                if (condemned != null) {
                    condemned.eliminate("Executed by village vote");
                    eliminatedUserId = condemned.getUserId();
                    eliminatedUsername = condemned.getUsername();
                    revealedRole = condemned.getRole();
                    announcement = "The village has spoken! " + eliminatedUsername + " was executed. Their role was: " + revealedRole + ".";
                } else {
                    announcement = "Nobody was executed.";
                }
            }

            game.setVoteSummary(announcement);
            game.clearDayVotes();

            Winner winner = game.checkWinCondition();
            if (winner != Winner.NONE) {
                finishGame(game, winner);
            } else {
                // Advance to next night round
                game.setRoundNumber(game.getRoundNumber() + 1);
                game.setCurrentPhase(GamePhase.NIGHT);
                game.setPhaseStartTime(LocalDateTime.now());
                game.setPhaseEndTime(LocalDateTime.now().plusSeconds(30));
            }

            return new VoteResultDTO(eliminatedUserId, eliminatedUsername, revealedRole, isTie, usernameTally, announcement);
        }
    }

    @Transactional
    public NightResultDTO resolveNightPhaseByHost(String roomCode, String requesterUsername) {
        verifyRoomHost(roomCode, requesterUsername);
        gameTimerService.cancelExistingTimer(roomCode);
        NightResultDTO result = resolveNightPhase(roomCode);
        eventPublisher.publishGameEvent(roomCode, "NIGHT_RESOLVED", result.getAnnouncement(), result);

        GameStateDTO state = getGameState(roomCode, "SYSTEM");
        if (state.getCurrentPhase() == GamePhase.GAME_OVER) {
            eventPublisher.publishPhaseChange(roomCode, "GAME_OVER", Map.of("winner", state.getWinner()));
        } else {
            gameTimerService.startDiscussionPhaseTimer(roomCode);
        }
        return result;
    }

    @Transactional
    public void startDayVotingByHost(String roomCode, String requesterUsername) {
        verifyRoomHost(roomCode, requesterUsername);
        gameTimerService.cancelExistingTimer(roomCode);
        startDayVoting(roomCode);
        gameTimerService.startVotingPhaseTimer(roomCode);
    }

    @Transactional
    public VoteResultDTO resolveDayVotingByHost(String roomCode, String requesterUsername) {
        verifyRoomHost(roomCode, requesterUsername);
        gameTimerService.cancelExistingTimer(roomCode);
        VoteResultDTO result = resolveDayVoting(roomCode);
        eventPublisher.publishGameEvent(roomCode, "VOTE_RESOLVED", result.getAnnouncement(), result);

        GameStateDTO state = getGameState(roomCode, "SYSTEM");
        if (state.getCurrentPhase() == GamePhase.GAME_OVER) {
            eventPublisher.publishPhaseChange(roomCode, "GAME_OVER", Map.of("winner", state.getWinner()));
        } else {
            gameTimerService.startNightPhaseTimer(roomCode);
        }
        return result;
    }

    private void verifyRoomHost(String roomCode, String requesterUsername) {
        GameRoom room = roomRepository.findByRoomCode(roomCode)
                .orElseThrow(() -> new RoomNotFoundException("Room not found: " + roomCode));
        if (!room.getHost().getUsername().equals(requesterUsername)) {
            throw new UnauthorizedGameActionException("Only the room host can manually advance game phases");
        }
    }

    private void finishGame(Game game, Winner winner) {
        game.setCurrentPhase(GamePhase.GAME_OVER);
        game.setWinner(winner);
        LocalDateTime finishedAt = LocalDateTime.now();

        // Update database GameRoom status to FINISHED
        roomRepository.findByRoomCode(game.getRoomCode()).ifPresent(room -> {
            room.setStatus(RoomStatus.FINISHED);
            roomRepository.save(room);
        });

        // Store persistent match result
        GameResult result = new GameResult(
                game.getGameId(),
                game.getRoomCode(),
                winner,
                game.getRoundNumber(),
                game.getAllPlayers().size(),
                game.getStartedAt(),
                finishedAt
        );
        gameResultRepository.save(result);

        // Store per-player match records for accurate leaderboard stats
        List<PlayerGameRecord> playerRecords = new ArrayList<>();
        for (GamePlayer player : game.getAllPlayers()) {
            boolean won = (player.getRole().getTeam() == Team.WEREWOLF && winner == Winner.WEREWOLVES)
                    || (player.getRole().getTeam() == Team.VILLAGER && winner == Winner.VILLAGERS);
            playerRecords.add(new PlayerGameRecord(
                    game.getGameId(),
                    game.getRoomCode(),
                    player.getUserId(),
                    player.getUsername(),
                    player.getRole(),
                    won,
                    player.isAlive(),
                    finishedAt
            ));
        }
        playerGameRecordRepository.saveAll(playerRecords);

        gameTimerService.cancelExistingTimer(game.getRoomCode());
        gameTimerService.scheduleGameCleanup(() -> {
            activeGames.remove(game.getRoomCode());
            gameLocks.remove(game.getRoomCode());
        });
    }

    private Game getActiveGame(String roomCode) {
        Game game = activeGames.get(roomCode);
        if (game == null) {
            throw new GameNotFoundException("No active game found for room code: " + roomCode);
        }
        return game;
    }

    private GamePlayer getLivingPlayer(Game game, String username) {
        GamePlayer player = game.getAllPlayers().stream()
                .filter(p -> p.getUsername().equals(username))
                .findFirst()
                .orElseThrow(() -> new PlayerNotFoundException("Player " + username + " is not in game " + game.getRoomCode()));

        if (!player.isAlive()) {
            throw new PlayerAlreadyDeadException("Player " + username + " is eliminated and cannot perform actions");
        }
        return player;
    }

    private GamePlayer getLivingPlayerById(Game game, Long userId) {
        GamePlayer player = game.getPlayer(userId);
        if (player == null) {
            throw new PlayerNotFoundException("Player with ID " + userId + " not found in game");
        }
        if (!player.isAlive()) {
            throw new PlayerAlreadyDeadException("Target player " + player.getUsername() + " is already eliminated");
        }
        return player;
    }

    private void validatePhase(Game game, GamePhase expected) {
        if (game.getCurrentPhase() != expected) {
            throw new InvalidGamePhaseException("Action invalid: current phase is " + game.getCurrentPhase() + " but expected " + expected);
        }
    }

    private GameStateDTO buildGameStateDTO(Game game, String username) {
        boolean isGameOver = (game.getCurrentPhase() == GamePhase.GAME_OVER);

        List<PublicPlayerDTO> publicPlayers = game.getAllPlayers().stream()
                .map(p -> PublicPlayerDTO.fromEntity(p, isGameOver))
                .collect(Collectors.toList());

        PrivatePlayerDTO myInfo = null;
        GamePlayer requester = game.getAllPlayers().stream()
                .filter(p -> p.getUsername().equals(username))
                .findFirst()
                .orElse(null);

        if (requester != null) {
            List<String> fellowWerewolves = (requester.getRole() == Role.WEREWOLF)
                    ? game.getWerewolfUsernames()
                    : Collections.emptyList();

            myInfo = new PrivatePlayerDTO(
                    requester.getUserId(),
                    requester.getUsername(),
                    requester.getRole(),
                    requester.getRole().getDescription(),
                    requester.isAlive(),
                    fellowWerewolves
            );
        }

        return new GameStateDTO(
                game.getGameId(),
                game.getRoomCode(),
                game.getCurrentPhase(),
                game.getRoundNumber(),
                publicPlayers,
                myInfo,
                game.getWinner(),
                game.getNightSummary(),
                game.getVoteSummary(),
                game.getPhaseEndTime()
        );
    }
}
