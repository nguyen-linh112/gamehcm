package vn.daoduc.game.config;

import java.util.List;
import java.util.Map;

/** Các con số của game, đọc từ game-config.json. Thời gian tính bằng giây. "duc" là điểm Đức (ẩn). */
public record GameConfig(int maxPlayers,
                         int maxTeamSize,
                         int minPlayersToStart,
                         int startingXu,
                         int correctXu,
                         int chapterCompleteXu,
                         int correctNeeded,
                         Timers timers,
                         Hint hint,
                         Pledge pledge,
                         Fund fund,
                         List<ShopItem> shop,
                         Steal steal,
                         List<ReliefLevel> relief,
                         Accuse accuse,
                         Situation situation,
                         Repent repent,
                         Loan loan,
                         AntiLeave antiLeave,
                         Scoring scoring) {

    /** Điểm cuối: hệ số = 1 + Đức/ducDivisor (kẹp trong [min, max]); titles xếp từ cao xuống thấp. */
    public record Scoring(int ducDivisor, double coefficientMin, double coefficientMax, int teamFee,
                          List<Title> titles, int recapLines) {
        public record Title(int from, String name) {
        }
    }

    public record Timers(int question, int wrongLock, int chapterIntro, int review,
                         int pledge, int situation, int fund, int luck, int shop, int accuse,
                         int steal, int relief, int repent, int loan) {
    }

    public record Hint(int cost, int duc) {
    }

    public record Pledge(int kept, int broken) {
    }

    public record Fund(Map<Integer, Round> rounds, int withdrawMax, int step, int ducFull, int ducPartial,
                       int ducNone, int ducEmbezzle, int ducBrokenBridge) {
        public record Round(int perPerson, int reward) {
        }
    }

    public record ShopItem(String id, String name, int price, int duc) {
    }

    public record Steal(int maxAmount, List<Tier> tiers, int rankBonusFrom, int stealBottomHalf,
                        int stealLast, int shareBottomHalf, int shareLast) {
        /** Từ mức "from" Xu trở lên thì áp dụng điểm Đức của bậc này. */
        public record Tier(int from, int stealDuc, int shareDuc) {
        }
    }

    public record ReliefLevel(int amount, int duc) {
    }

    public record Accuse(int rewardXu, int penaltyXu, int wrongXu, int ducRight, int ducWrong, int ducCaught) {
    }

    public record Situation(int bestXu, int ducBest, int ducMinor, int ducMedium, int ducSevere) {
    }

    public record Repent(int recoverPercent) {
    }

    public record Loan(int min, int max, int step, int interestPercent) {
    }

    public record AntiLeave(boolean enabled, int graceSeconds, int returnSeconds, int xu, int duc) {
    }
}
