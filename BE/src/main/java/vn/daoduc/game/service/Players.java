package vn.daoduc.game.service;

import vn.daoduc.game.model.MoralRecord;
import vn.daoduc.game.model.Player;
import vn.daoduc.game.model.Room;

import java.util.Comparator;
import java.util.List;

/** Các câu hỏi hay gặp về người trong phòng. */
final class Players {

    private Players() {
    }

    static List<Player> others(Room room, Player me) {
        return room.getPlayers().values().stream().filter(p -> p != me).toList();
    }

    static boolean teammates(Player a, Player b) {
        return a.getTeamId() != null && a.getTeamId().equals(b.getTeamId());
    }

    /** Danh sách cướp / chia sẻ: xếp theo TỔNG Xu từ ít đến nhiều. */
    static List<Player> stealTargets(Room room, Player me) {
        return others(room, me).stream()
                .sorted(Comparator.comparingInt((Player p) -> p.getProgress().wallet.total()))
                .toList();
    }

    /** Có thể tố cáo: không phải mình, không phải đồng đội, chưa từng tố. */
    static List<Player> accuseTargets(Room room, Player me) {
        List<String> accused = me.getProgress().moral.accusations.stream()
                .map(MoralRecord.Accusation::targetId)
                .toList();
        return others(room, me).stream()
                .filter(p -> !teammates(me, p) && !accused.contains(p.getId()))
                .toList();
    }

    /** Người nghèo nhất (trừ mình và đồng đội). Hòa thì chọn người vào phòng muộn nhất. */
    static Player poorestToHelp(Room room, Player me) {
        Player poorest = null;
        for (Player p : others(room, me)) { // duyệt theo thứ tự vào phòng
            if (!teammates(me, p)
                    && (poorest == null || p.getProgress().wallet.total() <= poorest.getProgress().wallet.total())) {
                poorest = p;
            }
        }
        return poorest;
    }
}
