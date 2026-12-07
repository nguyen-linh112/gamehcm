package vn.daoduc.game.model;

/** Trạng thái chống rời màn hình. */
public enum AwayState {
    HERE,      // đang chơi bình thường
    GRACE,     // vừa rời trang, còn 3 giây để quay lại mà không bị phạt
    VIOLATING  // đã bị phạt, đang đếm 7 giây để quay lại
}
