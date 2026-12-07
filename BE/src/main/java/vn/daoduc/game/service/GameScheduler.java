package vn.daoduc.game.service;

/** Đồng hồ và hẹn giờ của server. Tách thành interface để test chỉnh được thời gian. */
public interface GameScheduler {

    long now();

    /** Trả về một hàm hủy hẹn giờ. */
    Runnable schedule(Runnable task, long delayMillis);
}
