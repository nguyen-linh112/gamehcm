package vn.daoduc.game.service;

import org.springframework.http.HttpStatus;

/** Lỗi thao tác của người dùng, kèm câu thông báo tiếng Việt để hiện lên màn hình. */
public class GameException extends RuntimeException {
    private final HttpStatus status;

    public GameException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
