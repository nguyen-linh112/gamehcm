package vn.daoduc.game.dto;

import java.util.List;

/** Những gì cả phòng được thấy. Không có token, không có PIN đội. */
public record PublicStateDto(String code,
                             String status,
                             int maxPlayers,
                             int minPlayersToStart,
                             List<PlayerView> players,
                             List<TeamView> teams) {

    public record PlayerView(String id, String name, String color, String teamId, boolean online) {
    }

    public record TeamView(String id, String name, String color) {
    }
}
