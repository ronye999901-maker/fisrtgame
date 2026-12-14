package com.werewolf.game.game.controller;

import com.werewolf.game.common.response.ApiResponse;
import com.werewolf.game.game.dto.ActionRequest;
import com.werewolf.game.game.dto.GameStateDTO;
import com.werewolf.game.game.dto.InvestigationResultDTO;
import com.werewolf.game.game.dto.NightResultDTO;
import com.werewolf.game.game.dto.VoteResultDTO;
import com.werewolf.game.game.model.GameResult;
import com.werewolf.game.game.repository.GameResultRepository;
import com.werewolf.game.game.service.GameEngineService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameEngineService gameEngineService;
    private final GameResultRepository gameResultRepository;

    public GameController(GameEngineService gameEngineService, GameResultRepository gameResultRepository) {
        this.gameEngineService = gameEngineService;
        this.gameResultRepository = gameResultRepository;
    }

    @PostMapping("/{roomCode}/start")
    public ResponseEntity<ApiResponse<GameStateDTO>> startGame(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        GameStateDTO state = gameEngineService.initializeGame(roomCode, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Game started and roles assigned", state));
    }

    @GetMapping("/{roomCode}")
    public ResponseEntity<ApiResponse<GameStateDTO>> getGameState(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        GameStateDTO state = gameEngineService.getGameStateForPlayer(roomCode, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Game state retrieved", state));
    }

    @PostMapping("/{roomCode}/night/werewolf-vote")
    public ResponseEntity<ApiResponse<Void>> werewolfVote(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ActionRequest request
    ) {
        gameEngineService.processWerewolfVote(roomCode, userDetails.getUsername(), request.getTargetUserId());
        return ResponseEntity.ok(ApiResponse.success("Werewolf vote registered", null));
    }

    @PostMapping("/{roomCode}/night/doctor-protect")
    public ResponseEntity<ApiResponse<Void>> doctorProtect(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ActionRequest request
    ) {
        gameEngineService.processDoctorProtection(roomCode, userDetails.getUsername(), request.getTargetUserId());
        return ResponseEntity.ok(ApiResponse.success("Doctor protection registered", null));
    }

    @PostMapping("/{roomCode}/night/detective-investigate")
    public ResponseEntity<ApiResponse<InvestigationResultDTO>> detectiveInvestigate(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ActionRequest request
    ) {
        InvestigationResultDTO result = gameEngineService.processDetectiveInvestigation(
                roomCode,
                userDetails.getUsername(),
                request.getTargetUserId()
        );
        return ResponseEntity.ok(ApiResponse.success("Investigation complete", result));
    }

    @PostMapping("/{roomCode}/night/resolve")
    public ResponseEntity<ApiResponse<NightResultDTO>> resolveNight(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        NightResultDTO result = gameEngineService.resolveNightPhaseByHost(roomCode, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Night phase resolved", result));
    }

    @PostMapping("/{roomCode}/day/start-voting")
    public ResponseEntity<ApiResponse<Void>> startDayVoting(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        gameEngineService.startDayVotingByHost(roomCode, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Day voting phase started", null));
    }

    @PostMapping("/{roomCode}/day/vote")
    public ResponseEntity<ApiResponse<Void>> dayVote(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ActionRequest request
    ) {
        gameEngineService.processDayVote(roomCode, userDetails.getUsername(), request.getTargetUserId());
        return ResponseEntity.ok(ApiResponse.success("Day vote registered", null));
    }

    @PostMapping("/{roomCode}/day/resolve")
    public ResponseEntity<ApiResponse<VoteResultDTO>> resolveDay(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        VoteResultDTO result = gameEngineService.resolveDayVotingByHost(roomCode, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Day voting resolved", result));
    }

    @GetMapping("/{roomCode}/history")
    public ResponseEntity<ApiResponse<List<GameResult>>> getMatchHistory(@PathVariable String roomCode) {
        List<GameResult> history = gameResultRepository.findByRoomCodeOrderByFinishedAtDesc(roomCode);
        return ResponseEntity.ok(ApiResponse.success("Match history retrieved", history));
    }
}
