package vn.daoduc.game.model;

public enum RoomStatus {
    LOBBY,    // đang chờ người vào
    PLAYING,  // đã bấm Bắt đầu, không nhận thêm người
    PAUSED,   // người dẫn tạm dừng
    ENDED     // người dẫn đã kết thúc trò chơi
}
