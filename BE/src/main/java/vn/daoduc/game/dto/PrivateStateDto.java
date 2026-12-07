package vn.daoduc.game.dto;

/** Chỉ gửi cho đúng một người chơi. removed = true nghĩa là đã bị đưa ra khỏi phòng. */
public record PrivateStateDto(String playerId,
                              String name,
                              String color,
                              String teamName,
                              String teamPin,
                              boolean removed,
                              PlayView play,
                              FinalViews.Mine result) {

    public static PrivateStateDto removedNotice() {
        return new PrivateStateDto(null, null, null, null, null, true, null, null);
    }
}
