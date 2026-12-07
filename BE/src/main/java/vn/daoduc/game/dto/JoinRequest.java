package vn.daoduc.game.dto;

public record JoinRequest(String name, JoinMode mode, String teamName, String pin) {
}
