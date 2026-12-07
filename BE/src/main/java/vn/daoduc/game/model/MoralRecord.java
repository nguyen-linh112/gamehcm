package vn.daoduc.game.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Những việc một người đã làm trong ván, dùng để chấm cam kết, quỹ, tố cáo, tự kiểm điểm. */
public class MoralRecord {

    /** Cam kết của chặng đang đi (null = không cam kết). */
    public PledgeType pledge;
    public int pledgeChapter;
    public boolean pledgeBroken;

    /** Đã từng rút quỹ, nhận phong bì hoặc phá cam kết: tố cáo người này là đúng. */
    public boolean violated;

    /** Chặng -> góp và rút bao nhiêu (chỉ có chặng đã tới màn quỹ). */
    public final Map<Integer, Fund> funds = new LinkedHashMap<>();
    /** Mã người bị cướp -> tổng Xu đã cướp của người đó. */
    public final Map<String, Integer> stolen = new LinkedHashMap<>();
    public final List<Accusation> accusations = new ArrayList<>();
    public final List<PendingReturn> pendingReturns = new ArrayList<>();
    public final Set<String> metNpcs = new HashSet<>();
    public final Set<String> items = new HashSet<>(); // đồ mua ở cửa hàng

    // Đức đã mất do rút quỹ và cướp (số dương), để tự kiểm điểm hồi lại một phần
    public int ducLostEmbezzle;
    public int ducLostSteal;

    public static class Fund {
        public final int contributed;
        public final int withdrawn;
        public int returned; // đã trả lại quỹ khi tự kiểm điểm

        public Fund(int contributed, int withdrawn) {
            this.contributed = contributed;
            this.withdrawn = withdrawn;
        }

        /** Số tiền thật sự đang thiếu trong quỹ do người này. */
        public int missing() {
            return withdrawn - returned;
        }
    }

    public record Accusation(int chapter, String targetId) {
    }

    /** Tiền vận may quay về sau: trả khi xong vòng câu hỏi chặng kế tiếp, hoặc lúc kết thúc. */
    public record PendingReturn(int chapter, int amount, String npcName) {
    }

    public void clear() {
        pledge = null;
        pledgeChapter = 0;
        pledgeBroken = false;
        violated = false;
        funds.clear();
        stolen.clear();
        accusations.clear();
        pendingReturns.clear();
        metNpcs.clear();
        items.clear();
        ducLostEmbezzle = 0;
        ducLostSteal = 0;
    }
}
