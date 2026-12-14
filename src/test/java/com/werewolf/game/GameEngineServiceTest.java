package com.werewolf.game;

import com.werewolf.game.auth.model.User;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.common.exception.GameAlreadyStartedException;
import com.werewolf.game.common.exception.InvalidVoteException;
import com.werewolf.game.common.exception.PlayerAlreadyDeadException;
import com.werewolf.game.game.dto.GameStateDTO;
import com.werewolf.game.game.dto.InvestigationResultDTO;
import com.werewolf.game.game.dto.NightResultDTO;
import com.werewolf.game.game.dto.VoteResultDTO;
import com.werewolf.game.game.model.Game;
import com.werewolf.game.game.model.GamePlayer;
import com.werewolf.game.game.model.Winner;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.game.repository.PlayerGameRecordRepository;
import com.werewolf.game.game.role.Role;
import com.werewolf.game.game.service.GameEngineService;
import com.werewolf.game.game.service.RoleDistributor;
import com.werewolf.game.game.state.GamePhase;
import com.werewolf.game.room.dto.CreateRoomRequest;
import com.werewolf.game.room.dto.RoomResponseDTO;
import com.werewolf.game.room.repository.GameRoomRepository;
import com.werewolf.game.room.service.RoomService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class GameEngineServiceTest {

    @Autowired
    private GameEngineService gameEngineService;

    @Autowired
    private RoomService roomService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRoomRepository roomRepository;

    @Autowired
    private GameResultRepository gameResultRepository;

    @Autowired
    private PlayerGameRecordRepository playerGameRecordRepository;

    @BeforeEach
    void setUp() {
        playerGameRecordRepository.deleteAll();
        gameResultRepository.deleteAll();
        roomRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String createRoomWithPlayers(int count) {
        // Create users
        for (int i = 1; i <= count; i++) {
            userRepository.save(new User("user" + i, "user" + i + "@example.com", "pass"));
        }

        RoomResponseDTO room = roomService.createRoom("user1", new CreateRoomRequest(4, count));
        String code = room.getRoomCode();

        for (int i = 2; i <= count; i++) {
            roomService.joinRoom(code, "user" + i);
        }

        return code;
    }

    @Test
    @DisplayName("Game initialization assigns roles and sets phase to NIGHT")
    void testInitializeGame() {
        String roomCode = createRoomWithPlayers(4);

        GameStateDTO state = gameEngineService.initializeGame(roomCode, "user1");

        assertNotNull(state);
        assertEquals(GamePhase.NIGHT, state.getCurrentPhase());
        assertEquals(4, state.getPlayers().size());
        assertNotNull(state.getMyInfo().getRole());
    }

    @Test
    @DisplayName("Doctor protection should save the werewolf victim during night")
    void testDoctorProtectionSavesVictim() {
        String roomCode = createRoomWithPlayers(4);
        gameEngineService.initializeGame(roomCode, "user1");

        // Manually set known roles for deterministic test
        GameStateDTO state = gameEngineService.getGameState(roomCode, "user1");
        List<Long> playerIds = state.getPlayers().stream().map(p -> p.getUserId()).toList();

        // Find which players have which roles
        String werewolfUser = null;
        String doctorUser = null;
        String detectiveUser = null;
        Long villagerId = null;

        for (int i = 1; i <= 4; i++) {
            GameStateDTO playerState = gameEngineService.getGameState(roomCode, "user" + i);
            Role r = playerState.getMyInfo().getRole();
            if (r == Role.WEREWOLF) werewolfUser = "user" + i;
            else if (r == Role.DOCTOR) doctorUser = "user" + i;
            else if (r == Role.DETECTIVE) detectiveUser = "user" + i;
            else villagerId = playerState.getMyInfo().getUserId();
        }

        assertNotNull(werewolfUser);
        assertNotNull(doctorUser);
        assertNotNull(villagerId);

        // Werewolf attacks villager
        gameEngineService.processWerewolfVote(roomCode, werewolfUser, villagerId);

        // Doctor protects villager
        gameEngineService.processDoctorProtection(roomCode, doctorUser, villagerId);

        // Resolve night
        NightResultDTO nightResult = gameEngineService.resolveNightPhase(roomCode);

        assertTrue(nightResult.isProtectedByDoctor());
        assertFalse(nightResult.isSomeoneDied());
    }

    @Test
    @DisplayName("Detective should correctly identify a werewolf")
    void testDetectiveInvestigation() {
        String roomCode = createRoomWithPlayers(4);
        gameEngineService.initializeGame(roomCode, "user1");

        String detectiveUser = null;
        Long werewolfId = null;

        for (int i = 1; i <= 4; i++) {
            GameStateDTO playerState = gameEngineService.getGameState(roomCode, "user" + i);
            if (playerState.getMyInfo().getRole() == Role.DETECTIVE) detectiveUser = "user" + i;
            if (playerState.getMyInfo().getRole() == Role.WEREWOLF) werewolfId = playerState.getMyInfo().getUserId();
        }

        assertNotNull(detectiveUser);
        assertNotNull(werewolfId);

        InvestigationResultDTO result = gameEngineService.processDetectiveInvestigation(roomCode, detectiveUser, werewolfId);

        assertTrue(result.isWerewolf());
    }

    @Test
    @DisplayName("Day voting should eliminate condemned player and check win condition")
    void testDayVotingElimination() {
        String roomCode = createRoomWithPlayers(4);
        gameEngineService.initializeGame(roomCode, "user1");

        // Skip night without attacks
        gameEngineService.resolveNightPhase(roomCode);

        // Start day voting
        gameEngineService.startDayVoting(roomCode);

        // Find werewolf ID
        Long werewolfId = null;
        for (int i = 1; i <= 4; i++) {
            GameStateDTO s = gameEngineService.getGameState(roomCode, "user" + i);
            if (s.getMyInfo().getRole() == Role.WEREWOLF) {
                werewolfId = s.getMyInfo().getUserId();
            }
        }

        // Everyone votes to eliminate werewolf
        for (int i = 1; i <= 4; i++) {
            String u = "user" + i;
            GameStateDTO s = gameEngineService.getGameState(roomCode, u);
            if (!s.getMyInfo().getUserId().equals(werewolfId)) {
                gameEngineService.processDayVote(roomCode, u, werewolfId);
            }
        }

        VoteResultDTO voteResult = gameEngineService.resolveDayVoting(roomCode);

        assertEquals(werewolfId, voteResult.getEliminatedUserId());
        assertEquals(Role.WEREWOLF, voteResult.getRevealedRole());

        // Villagers should win because the only werewolf died
        GameStateDTO finalState = gameEngineService.getGameState(roomCode, "user1");
        assertEquals(Winner.VILLAGERS, finalState.getWinner());
        assertEquals(GamePhase.GAME_OVER, finalState.getCurrentPhase());
    }

    @Test
    @DisplayName("Self voting during daytime should throw InvalidVoteException")
    void testSelfVotingThrowsException() {
        String roomCode = createRoomWithPlayers(4);
        gameEngineService.initializeGame(roomCode, "user1");
        gameEngineService.resolveNightPhase(roomCode);
        gameEngineService.startDayVoting(roomCode);

        GameStateDTO state = gameEngineService.getGameState(roomCode, "user1");
        Long user1Id = state.getMyInfo().getUserId();

        assertThrows(InvalidVoteException.class, () -> {
            gameEngineService.processDayVote(roomCode, "user1", user1Id);
        });
    }

    @Test
    @DisplayName("Starting an already active game should throw GameAlreadyStartedException")
    void testDuplicateStartThrowsException() {
        String roomCode = createRoomWithPlayers(4);
        gameEngineService.initializeGame(roomCode, "user1");

        assertThrows(GameAlreadyStartedException.class, () -> {
            gameEngineService.initializeGame(roomCode, "user1");
        });
    }
}
