package com.werewolf.game.room.service;

import com.werewolf.game.auth.model.User;
import com.werewolf.game.auth.repository.UserRepository;
import com.werewolf.game.common.exception.*;
import com.werewolf.game.room.dto.CreateRoomRequest;
import com.werewolf.game.room.dto.RoomResponseDTO;
import com.werewolf.game.room.model.GameRoom;
import com.werewolf.game.room.model.RoomPlayer;
import com.werewolf.game.room.model.RoomStatus;
import com.werewolf.game.room.repository.GameRoomRepository;
import com.werewolf.game.room.util.RoomCodeGenerator;
import com.werewolf.game.websocket.service.GameEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RoomService {

    private final GameRoomRepository roomRepository;
    private final UserRepository userRepository;
    private final GameEventPublisher eventPublisher;

    public RoomService(
            GameRoomRepository roomRepository,
            UserRepository userRepository,
            GameEventPublisher eventPublisher
    ) {
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public RoomResponseDTO createRoom(String username, CreateRoomRequest request) {
        User user = getUser(username);

        if (request.getMinPlayers() > request.getMaxPlayers()) {
            throw new WerewolfApiException("Minimum players cannot exceed maximum players", org.springframework.http.HttpStatus.BAD_REQUEST);
        }

        String roomCode;
        do {
            roomCode = RoomCodeGenerator.generate();
        } while (roomRepository.existsByRoomCode(roomCode));

        GameRoom room = new GameRoom(roomCode, user, request.getMinPlayers(), request.getMaxPlayers());
        room.addPlayer(user, true);

        GameRoom savedRoom = roomRepository.save(room);
        return RoomResponseDTO.fromEntity(savedRoom);
    }

    @Transactional(readOnly = true)
    public List<RoomResponseDTO> getOpenRooms() {
        return roomRepository.findByStatusOrderByCreatedAtDesc(RoomStatus.WAITING)
                .stream()
                .map(RoomResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RoomResponseDTO getRoomByCode(String roomCode) {
        GameRoom room = getRoom(roomCode);
        return RoomResponseDTO.fromEntity(room);
    }

    @Transactional
    public RoomResponseDTO joinRoom(String roomCode, String username) {
        GameRoom room = getRoom(roomCode);
        User user = getUser(username);

        if (room.getStatus() != RoomStatus.WAITING) {
            throw new GameAlreadyStartedException("Cannot join game: room is already " + room.getStatus());
        }

        if (room.hasPlayer(user)) {
            // Already joined, idempotent
            return RoomResponseDTO.fromEntity(room);
        }

        if (room.getPlayers().size() >= room.getMaxPlayers()) {
            throw new RoomFullException("Room " + roomCode + " has reached maximum capacity of " + room.getMaxPlayers() + " players");
        }

        room.addPlayer(user, false);
        GameRoom saved = roomRepository.save(room);
        RoomResponseDTO dto = RoomResponseDTO.fromEntity(saved);
        eventPublisher.publishGameEvent(roomCode, "PLAYER_JOINED", username + " joined the lobby.", dto);
        return dto;
    }

    @Transactional
    public RoomResponseDTO leaveRoom(String roomCode, String username) {
        GameRoom room = getRoom(roomCode);
        User user = getUser(username);

        boolean removed = room.removePlayer(user);
        if (!removed) {
            return RoomResponseDTO.fromEntity(room);
        }

        // If no players remain, remove the room
        if (room.getPlayers().isEmpty()) {
            roomRepository.delete(room);
            eventPublisher.publishGameEvent(roomCode, "PLAYER_LEFT", username + " left and the room was closed.", null);
            return null;
        }

        // If the host left, reassign host to the first remaining player
        if (room.getHost().getId().equals(user.getId())) {
            RoomPlayer newHostPlayer = room.getPlayers().get(0);
            newHostPlayer.setHost(true);
            room.setHost(newHostPlayer.getUser());
        }

        GameRoom saved = roomRepository.save(room);
        RoomResponseDTO dto = RoomResponseDTO.fromEntity(saved);
        eventPublisher.publishGameEvent(roomCode, "PLAYER_LEFT", username + " left the lobby.", dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public boolean isUserInRoom(String roomCode, String username) {
        return roomRepository.findByRoomCode(roomCode)
                .map(room -> room.getPlayers().stream()
                        .anyMatch(p -> p.getUser().getUsername().equals(username)))
                .orElse(false);
    }

    @Transactional
    public RoomResponseDTO startRoom(String roomCode, String username) {
        GameRoom room = getRoom(roomCode);
        User user = getUser(username);

        if (!room.getHost().getId().equals(user.getId())) {
            throw new UnauthorizedGameActionException("Only the room host (" + room.getHost().getUsername() + ") can start the game");
        }

        if (room.getStatus() != RoomStatus.WAITING) {
            throw new GameAlreadyStartedException("Game in room " + roomCode + " is already started or finished");
        }

        if (room.getPlayers().size() < room.getMinPlayers()) {
            throw new UnauthorizedGameActionException(
                    "Cannot start game: requires at least " + room.getMinPlayers() + " players, but only " + room.getPlayers().size() + " joined"
            );
        }

        room.setStatus(RoomStatus.IN_GAME);
        GameRoom saved = roomRepository.save(room);
        return RoomResponseDTO.fromEntity(saved);
    }

    private User getUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private GameRoom getRoom(String roomCode) {
        return roomRepository.findByRoomCode(roomCode)
                .orElseThrow(() -> new RoomNotFoundException("Room not found with code: " + roomCode));
    }
}
