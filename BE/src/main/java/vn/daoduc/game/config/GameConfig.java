package vn.daoduc.game.config;

/** Các con số của game, đọc từ game-config.json. */
public record GameConfig(int maxPlayers, int maxTeamSize, int minPlayersToStart) {
}
