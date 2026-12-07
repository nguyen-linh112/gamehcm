package vn.daoduc.game.model;

/** Một đội. Thành viên được xác định bằng Player.teamId. PIN chỉ gửi cho thành viên trong đội. */
public record Team(String id, String name, String pin, String color) {
}
