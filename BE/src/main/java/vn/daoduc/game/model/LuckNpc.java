package vn.daoduc.game.model;

import java.util.List;

/**
 * Một nhân vật "Vận may" đọc từ luck.json.
 * cost: Xu phải trả cố định; minAmount/maxAmount: người chơi tự chọn số Xu bỏ ra.
 * gain: nhận ngay; backTimes/backAdd: tiền quay về SAU (= backTimes × số bỏ ra + backAdd).
 */
public record LuckNpc(String id, String name, String story, List<Choice> choices) {

    public record Choice(String key, String label, int cost, int minAmount, int maxAmount,
                         boolean violation, List<Outcome> outcomes) {
        public boolean needsAmount() {
            return maxAmount > 0;
        }
    }

    /** amountUnder / amountAtLeast: kết quả chỉ áp dụng cho số Xu trong khoảng đó (0 = không xét). */
    public record Outcome(int chance, int amountUnder, int amountAtLeast, int gain,
                          double backTimes, int backAdd, int duc) {
        public boolean appliesTo(int amount) {
            return (amountUnder == 0 || amount < amountUnder) && amount >= amountAtLeast;
        }
    }
}
