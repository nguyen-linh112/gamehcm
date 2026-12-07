package vn.daoduc.game.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Tiến độ riêng của một người. Chỉ lớp service được sửa, và luôn trong synchronized(room). */
public class PlayerProgress {
    public final Wallet wallet = new Wallet();
    public final MoralRecord moral = new MoralRecord();
    public int stepIndex;

    // Đồng hồ của màn hiện tại
    public Long deadline;          // mốc hết giờ (epoch millis), null = màn không tính giờ
    public long remainingWhenPaused;
    public int timerVersion;       // đồng hồ cũ lỡ nổ sau khi đã đổi màn thì bị bỏ qua
    public Runnable cancelTimer;

    // Vòng câu hỏi
    public final Deque<Question> queue = new ArrayDeque<>();
    public final List<Question> missed = new ArrayList<>();
    public final List<AnswerRecord> chapterAnswers = new ArrayList<>();
    public Question current;
    public List<String> optionOrder = List.of(); // khóa gốc, xếp theo thứ tự đang hiện A-D
    public final Set<String> removedKeys = new HashSet<>(); // chữ cái bị loại do gợi ý
    public int questionSeq;
    public int correctInChapter;
    public boolean locked;
    public LastResult lastResult;

    // Màn đặc biệt
    public LuckNpc npc;                          // nhân vật vận may đang gặp
    public List<String> situationOrder = List.of();
    public String reliefTargetId;                // người đang được kêu gọi cứu trợ
    public boolean loanPending;                  // đang phải vay ngân hàng trước khi đi tiếp

    // Thông báo riêng (ví dụ: bị ai cướp)
    public int noticeSeq;
    public String notice;

    // Chống rời màn hình
    public AwayState away = AwayState.HERE;
    public Long awayDeadline;
    public long awayRemaining;     // giữ lại khi tạm dừng
    public int awayVersion;
    public Runnable cancelAway;
    public boolean ejected;        // không quay lại kịp: lượt chơi kết thúc tại chỗ

    /** Hủy đồng hồ của màn hiện tại. keepDeadline = true khi tạm dừng. */
    public void stopStepTimer(boolean keepDeadline) {
        timerVersion++;
        if (cancelTimer != null) {
            cancelTimer.run();
            cancelTimer = null;
        }
        if (!keepDeadline) {
            deadline = null;
        }
    }

    public void stopAwayTimer() {
        awayVersion++;
        if (cancelAway != null) {
            cancelAway.run();
            cancelAway = null;
        }
    }
}
