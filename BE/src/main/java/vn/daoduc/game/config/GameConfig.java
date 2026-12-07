package vn.daoduc.game.config;

/** Các con số của game, đọc từ game-config.json. Thời gian tính bằng giây. */
public record GameConfig(int maxPlayers,
                         int maxTeamSize,
                         int minPlayersToStart,
                         int startingXu,
                         int correctXu,
                         int chapterCompleteXu,
                         int correctNeeded,
                         Timers timers) {

    public record Timers(int question, int wrongLock, int chapterIntro, int review) {
    }
}
