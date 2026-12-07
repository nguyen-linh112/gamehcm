package vn.daoduc.game.dto;

import java.util.List;

/**
 * Những gì một người chơi thấy về phần chơi của chính mình.
 * Đáp án đúng và lời giải thích chỉ có trong review (sau khi xong vòng câu hỏi).
 * KHÔNG có điểm Đức, không có tổng Xu của chính mình. "xu" là Xu công khai.
 * action là dữ liệu của màn đặc biệt đang mở (xem ActionViews).
 */
public record PlayView(int stepIndex,
                       String step,
                       int chapter,
                       int chapterCount,
                       String chapterTitle,
                       String chapterIntro,
                       int xu,
                       int correct,
                       int needed,
                       Long endsAt,
                       Long remainingMs,
                       long serverNow,
                       QuestionView question,
                       boolean locked,
                       LastResultView lastResult,
                       List<ReviewItem> review,
                       Object action,
                       String pledge,
                       Notice notice,
                       AwayView away,
                       boolean ejected) {

    public record QuestionView(int seq, String text, List<Option> options, boolean hintUsed, int hintCost) {
    }

    public record Option(String key, String text) {
    }

    public record LastResultView(int seq, boolean correct, boolean timedOut, int gained) {
    }

    public record ReviewItem(String question, String yourAnswer, String correctAnswer,
                             boolean correct, String explanation, String source) {
    }

    public record Notice(int seq, String text) {
    }

    /** enabled: có bật chống rời màn hình không. violating: đang đếm ngược để quay lại. */
    public record AwayView(boolean enabled, boolean violating, Long endsAt) {
    }
}
