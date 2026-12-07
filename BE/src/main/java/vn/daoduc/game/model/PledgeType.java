package vn.daoduc.game.model;

public enum PledgeType {
    NONE("Không cam kết"),
    NO_EMBEZZLE("Không rút quỹ"),
    NO_STEAL("Không cướp"),
    NO_HINT("Không mua gợi ý");

    private final String label;

    PledgeType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
