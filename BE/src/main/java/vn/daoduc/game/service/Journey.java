package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.model.Step;
import vn.daoduc.game.model.StepType;

import java.util.ArrayList;
import java.util.List;

/** Đường đi chung: mọi người đi qua cùng danh sách màn này, mỗi người một tốc độ. */
@Component
public class Journey {

    private final List<Step> steps;

    public Journey(QuestionBank bank) {
        List<Step> list = new ArrayList<>();
        list.add(new Step(StepType.RULES, 0));
        for (int chapter = 1; chapter <= bank.chapterCount(); chapter++) {
            list.add(new Step(StepType.CHAPTER_INTRO, chapter));
            list.add(new Step(StepType.QUESTIONS, chapter));
            list.add(new Step(StepType.REVIEW, chapter));
        }
        list.add(new Step(StepType.FINISHED, 0));
        steps = List.copyOf(list);
    }

    public Step get(int index) {
        return steps.get(index);
    }
}
