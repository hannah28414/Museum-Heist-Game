package com.museumheist.room;

import com.museumheist.room.dto.CreateRoomRequest;
import com.museumheist.room.dto.CreateRoomResponse;
import com.museumheist.room.dto.JoinRoomRequest;
import com.museumheist.room.dto.JoinRoomResponse;
import com.museumheist.room.dto.ReadyRequest;
import com.museumheist.room.dto.RoomResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RoomController {

    private final RoomService roomService;

    @PostMapping("/create")
    public CreateRoomResponse createRoom(@Valid @RequestBody CreateRoomRequest request) {
        return roomService.createRoom(request);
    }

    @PostMapping("/{roomCode}/join")
    public JoinRoomResponse joinRoom(
            @PathVariable String roomCode,
            @Valid @RequestBody JoinRoomRequest request
    ) {
        return roomService.joinRoom(roomCode, request);
    }

    @PostMapping("/{roomCode}/ready")
    public RoomResponse setReady(
            @PathVariable String roomCode,
            @Valid @RequestBody ReadyRequest request
    ) {
        return roomService.setReady(
                roomCode,
                request.getPlayerId(),
                request.isReady()
        );
    }

    @PostMapping("/{roomCode}/start")
    public RoomResponse startGame(
            @PathVariable String roomCode,
            @RequestParam String hostPlayerId
    ) {
        return roomService.startGame(roomCode, hostPlayerId);
    }

    @GetMapping("/{roomCode}")
    public RoomResponse getRoom(@PathVariable String roomCode) {
        return roomService.getRoom(roomCode);
    }
}