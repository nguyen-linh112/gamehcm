package vn.daoduc.game.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Tiến độ riêng của một người. Chỉ GameEngine được sửa, và luôn trong synchronized(room). */
public class PlayerProgress {
    public int xu;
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
    public int questionSeq;
    public int correctInChapter;
    public boolean locked;
    public LastResult lastResult;
}
