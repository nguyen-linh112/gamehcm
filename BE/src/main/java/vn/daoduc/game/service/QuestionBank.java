package vn.daoduc.game.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import vn.daoduc.game.config.GameConfig;
import vn.daoduc.game.model.Chapter;
import vn.daoduc.game.model.Question;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Đọc questions.json lúc khởi động. File sai thì dừng app ngay để sửa trước buổi học. */
@Component
public class QuestionBank {

    private static final Logger log = LoggerFactory.getLogger(QuestionBank.class);
    private static final int CHAPTER_COUNT = 5;
    private static final Set<String> KEYS = Set.of("A", "B", "C", "D");

    private record File(List<Chapter> chapters) {
    }

    private final List<Chapter> chapters;

    @Autowired
    public QuestionBank(ObjectMapper objectMapper, GameConfig config) throws IOException {
        try (InputStream in = new ClassPathResource("questions.json").getInputStream()) {
            chapters = objectMapper.readValue(in, File.class).chapters();
        }
        validate(chapters, config.correctNeeded());
        List<String> toCheck = chapters.stream()
                .flatMap(c -> c.questions().stream())
                .filter(Question::verify)
                .map(Question::id)
                .toList();
        log.info("Câu cần đối chiếu giáo trình ({} câu): {}", toCheck.size(), toCheck);
    }

    static void validate(List<Chapter> chapters, int correctNeeded) {
        require(chapters != null && chapters.size() == CHAPTER_COUNT, "Cần đúng " + CHAPTER_COUNT + " chặng.");
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < chapters.size(); i++) {
            Chapter chapter = chapters.get(i);
            require(chapter.id() == i + 1, "Chặng phải đánh số 1 đến 5 theo thứ tự.");
            require(chapter.questions() != null && chapter.questions().size() > correctNeeded,
                    "Chặng " + chapter.id() + " cần nhiều hơn " + correctNeeded + " câu.");
            for (Question q : chapter.questions()) {
                require(q.id() != null && ids.add(q.id()), "Trùng hoặc thiếu id: " + q.id());
                require(q.text() != null && !q.text().isBlank(), "Câu " + q.id() + " thiếu nội dung.");
                require(q.options() != null && q.options().keySet().equals(KEYS),
                        "Câu " + q.id() + " phải có đủ đáp án A, B, C, D.");
                require(q.correctKey() != null && KEYS.contains(q.correctKey()),
                        "Câu " + q.id() + " có correctKey không hợp lệ.");
            }
        }
    }

    private static void require(boolean ok, String message) {
        if (!ok) {
            throw new IllegalStateException("questions.json sai: " + message);
        }
    }

    public int chapterCount() {
        return chapters.size();
    }

    public Chapter chapter(int number) {
        return chapters.get(number - 1);
    }
}
