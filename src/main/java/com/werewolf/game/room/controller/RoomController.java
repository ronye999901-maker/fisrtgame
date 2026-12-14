package com.werewolf.game.room.controller;

import com.werewolf.game.common.response.ApiResponse;
import com.werewolf.game.game.service.GameEngineService;
import com.werewolf.game.room.dto.CreateRoomRequest;
import com.werewolf.game.room.dto.RoomResponseDTO;
import com.werewolf.game.room.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;
    private final GameEngineService gameEngineService;

    public RoomController(RoomService roomService, GameEngineService gameEngineService) {
        this.roomService = roomService;
        this.gameEngineService = gameEngineService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<RoomResponseDTO>> createRoom(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody(required = false) CreateRoomRequest request
    ) {
        if (request == null) {
            request = new CreateRoomRequest();
        }
        RoomResponseDTO room = roomService.createRoom(userDetails.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Room created successfully", room));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<RoomResponseDTO>>> getOpenRooms() {
        List<RoomResponseDTO> rooms = roomService.getOpenRooms();
        return ResponseEntity.ok(ApiResponse.success("Open rooms fetched", rooms));
    }

    @GetMapping("/{roomCode}")
    public ResponseEntity<ApiResponse<RoomResponseDTO>> getRoom(@PathVariable String roomCode) {
        RoomResponseDTO room = roomService.getRoomByCode(roomCode);
        return ResponseEntity.ok(ApiResponse.success("Room details fetched", room));
    }

    @PostMapping("/{roomCode}/join")
    public ResponseEntity<ApiResponse<RoomResponseDTO>> joinRoom(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RoomResponseDTO room = roomService.joinRoom(roomCode, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Joined room successfully", room));
    }

    @PostMapping("/{roomCode}/leave")
    public ResponseEntity<ApiResponse<RoomResponseDTO>> leaveRoom(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        RoomResponseDTO room = roomService.leaveRoom(roomCode, userDetails.getUsername());
        String message = room == null ? "Left room and room was closed" : "Left room successfully";
        return ResponseEntity.ok(ApiResponse.success(message, room));
    }

    @PostMapping("/{roomCode}/start")
    public ResponseEntity<ApiResponse<RoomResponseDTO>> startRoom(
            @PathVariable String roomCode,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        gameEngineService.initializeGame(roomCode, userDetails.getUsername());
        RoomResponseDTO room = roomService.getRoomByCode(roomCode);
        return ResponseEntity.ok(ApiResponse.success("Game started successfully", room));
    }
}
