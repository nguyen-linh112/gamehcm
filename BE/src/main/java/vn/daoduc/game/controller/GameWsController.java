package vn.daoduc.game.controller;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;
import vn.daoduc.game.dto.ErrorResponse;
import vn.daoduc.game.dto.KickRequest;
import vn.daoduc.game.service.GameException;
import vn.daoduc.game.service.RoomService;

import java.security.Principal;

/** Các lệnh gửi qua WebSocket. Token lấy từ Principal, client không tự khai được. */
@Controller
public class GameWsController {

    private final RoomService roomService;

    public GameWsController(RoomService roomService) {
        this.roomService = roomService;
    }

    @MessageMapping("/room/{code}/sync")
    public void sync(@DestinationVariable String code, Principal principal) {
        roomService.sync(code, principal.getName());
    }

    @MessageMapping("/room/{code}/leave")
    public void leave(@DestinationVariable String code, Principal principal) {
        roomService.leave(code, principal.getName());
    }

    @MessageMapping("/room/{code}/host/start")
    public void start(@DestinationVariable String code, Principal principal) {
        roomService.start(code, principal.getName());
    }

    @MessageMapping("/room/{code}/host/kick")
    public void kick(@DestinationVariable String code, KickRequest request, Principal principal) {
        roomService.kick(code, principal.getName(), request.playerId());
    }

    @MessageExceptionHandler(GameException.class)
    @SendToUser(destinations = "/queue/errors", broadcast = false)
    public ErrorResponse handle(GameException ex) {
        return new ErrorResponse(ex.getMessage());
    }
}
