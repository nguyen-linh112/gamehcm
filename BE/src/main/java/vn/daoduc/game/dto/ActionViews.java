package vn.daoduc.game.dto;

import java.util.List;

/** Dữ liệu cho từng màn đặc biệt trên máy người chơi. */
public final class ActionViews {

    private ActionViews() {
    }

    public record Pledge(List<PledgeOption> options) {
    }

    public record PledgeOption(String type, String label) {
    }

    public record Situation(String text, List<PlayView.Option> options) {
    }

    public record Luck(String name, String story, List<LuckChoice> choices) {
    }

    public record LuckChoice(String key, String label, int minAmount, int maxAmount) {
    }

    public record Fund(int perPerson, int reward, int maxContribute, int withdrawMax, int step) {
    }

    public record Shop(List<ShopItem> items) {
    }

    public record ShopItem(String id, String name, int price) {
    }

    public record Relief(String targetName, List<Integer> amounts) {
    }

    public record Accuse(List<Person> targets) {
    }

    public record Person(String id, String name, String color) {
    }

    /** total: tổng Xu của NGƯỜI KHÁC. Đây là chỗ duy nhất được phép gửi tổng Xu. */
    public record Steal(int maxAmount, List<StealTarget> targets) {
    }

    public record StealTarget(String id, String name, String color, int total, boolean teammate) {
    }

    public record Repent(int withdrawn, int stolen) {
    }

    public record Loan(int min, int max, int step, int interestPercent, int borrowed) {
    }
}
