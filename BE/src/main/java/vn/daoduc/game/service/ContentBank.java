package vn.daoduc.game.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import vn.daoduc.game.model.LuckNpc;
import vn.daoduc.game.model.SituationQuestion;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/** Đọc nhân vật vận may và câu tình huống. File sai thì server báo lỗi ngay khi khởi động. */
@Component
public class ContentBank {

    private final List<LuckNpc> npcs;
    private final List<SituationQuestion> situations;

    public ContentBank(ObjectMapper json) throws IOException {
        npcs = read(json, "luck.json", new TypeReference<>() {
        });
        situations = read(json, "situations.json", new TypeReference<>() {
        });
        for (LuckNpc npc : npcs) {
            // Luôn phải có một lựa chọn không tốn tiền, để người hết Xu vẫn chọn được
            if (npc.choices().stream().noneMatch(c -> c.cost() == 0 && !c.needsAmount())) {
                throw new IllegalStateException("luck.json: " + npc.id() + " thiếu lựa chọn miễn phí.");
            }
        }
        for (SituationQuestion s : situations) {
            if (s.options().size() != 4 || s.options().stream().anyMatch(o -> o.grade() == null)) {
                throw new IllegalStateException("situations.json: " + s.id() + " phải có 4 đáp án và mức chấm.");
            }
        }
    }

    private static <T> T read(ObjectMapper json, String file, TypeReference<T> type) throws IOException {
        try (InputStream in = new ClassPathResource(file).getInputStream()) {
            return json.readValue(in, type);
        }
    }

    public List<LuckNpc> npcs() {
        return npcs;
    }

    public SituationQuestion situation(int chapter) {
        return situations.stream()
                .filter(s -> s.chapter() == chapter)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Thiếu tình huống chặng " + chapter));
    }
}
