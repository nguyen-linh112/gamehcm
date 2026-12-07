package vn.daoduc.game.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.daoduc.game.dto.CreateRoomResponse;
import vn.daoduc.game.dto.JoinRequest;
import vn.daoduc.game.dto.JoinResponse;
import vn.daoduc.game.dto.RoleResponse;
import vn.daoduc.game.dto.RoomInfoResponse;
import vn.daoduc.game.model.Room;
import vn.daoduc.game.security.LocalMachine;
import vn.daoduc.game.service.GameException;
import vn.daoduc.game.service.RoomService;

@RestController
@RequestMapping("/api/rooms")
public class RoomRestController {

    private final RoomService roomService;

    private final LocalMachine localMachine;

    public RoomRestController(RoomService roomService, LocalMachine localMachine) {
        this.roomService = roomService;
        this.localMachine = localMachine;
    }

    @PostMapping
    public CreateRoomResponse create(HttpServletRequest request) {
        if (!localMachine.mayCreateRoom(request)) {
            throw new GameException(HttpStatus.FORBIDDEN,
                    "Chỉ tạo phòng được trên laptop chạy game, mở bằng địa chỉ http://localhost.");
        }
        return roomService.createRoom();
    }

    @PostMapping("/{code}/join")
    public JoinResponse join(@PathVariable String code, @RequestBody JoinRequest request) {
        return roomService.join(code, request);
    }

    @GetMapping("/{code}")
    public RoomInfoResponse info(@PathVariable String code) {
        Room room = roomService.requireRoom(code);
        synchronized (room) {
            return new RoomInfoResponse(room.getCode(), room.getStatus().name(), room.getPlayers().size());
        }
    }

    @GetMapping("/{code}/me")
    public RoleResponse me(@PathVariable String code,
                           @RequestHeader(name = "X-Token", required = false) String token) {
        return new RoleResponse(roomService.roleOf(code, token));
    }
}
