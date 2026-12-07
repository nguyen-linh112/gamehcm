package vn.daoduc.game.dto;

import java.util.List;

public record ServerInfoResponse(String publicUrl, List<String> lanAddresses, boolean canCreateRoom) {
}
