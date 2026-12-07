package vn.daoduc.game.controller;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;
import vn.daoduc.game.dto.RevealRequest;
import vn.daoduc.game.dto.ActionRequest;
import vn.daoduc.game.dto.AnswerRequest;
import vn.daoduc.game.dto.AwayRequest;
import vn.daoduc.game.dto.HintRequest;
import vn.daoduc.game.dto.ErrorResponse;
import vn.daoduc.game.dto.KickRequest;
import vn.daoduc.game.dto.NextRequest;
import vn.daoduc.game.service.GameEngine;
import vn.daoduc.game.service.GameException;
import vn.daoduc.game.service.RoomService;

import java.security.Principal;

/** Các lệnh gửi qua WebSocket. Token lấy từ Principal, client không tự khai được. */
@Controller
public class GameWsController {

    private final RoomService roomService;

    private final GameEngine engine;

    public GameWsController(RoomService roomService, GameEngine engine) {
        this.roomService = roomService;
        this.engine = engine;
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
        engine.start(code, principal.getName());
    }

    @MessageMapping("/room/{code}/host/pause")
    public void pause(@DestinationVariable String code, Principal principal) {
        engine.pause(code, principal.getName());
    }

    @MessageMapping("/room/{code}/host/resume")
    public void resume(@DestinationVariable String code, Principal principal) {
        engine.resume(code, principal.getName());
    }

    @MessageMapping("/room/{code}/host/end")
    public void end(@DestinationVariable String code, Principal principal) {
        engine.end(code, principal.getName());
    }

    @MessageMapping("/room/{code}/host/reveal")
    public void reveal(@DestinationVariable String code, RevealRequest request, Principal principal) {
        engine.reveal(code, principal.getName(), request.stage());
    }

    @MessageMapping("/room/{code}/next")
    public void next(@DestinationVariable String code, NextRequest request, Principal principal) {
        engine.next(code, principal.getName(), request.stepIndex());
    }

    @MessageMapping("/room/{code}/answer")
    public void answer(@DestinationVariable String code, AnswerRequest request, Principal principal) {
        engine.answer(code, principal.getName(), request.seq(), request.key());
    }

    @MessageMapping("/room/{code}/act")
    public void act(@DestinationVariable String code, ActionRequest request, Principal principal) {
        engine.act(code, principal.getName(), request);
    }

    @MessageMapping("/room/{code}/hint")
    public void hint(@DestinationVariable String code, HintRequest request, Principal principal) {
        engine.hint(code, principal.getName(), request.seq());
    }

    @MessageMapping("/room/{code}/away")
    public void away(@DestinationVariable String code, AwayRequest request, Principal principal) {
        engine.away(code, principal.getName(), request.fullscreen());
    }

    @MessageMapping("/room/{code}/back")
    public void back(@DestinationVariable String code, Principal principal) {
        engine.back(code, principal.getName());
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
