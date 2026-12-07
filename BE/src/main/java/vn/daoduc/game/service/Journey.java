package vn.daoduc.game.service;

import org.springframework.stereotype.Component;
import vn.daoduc.game.model.Step;
import vn.daoduc.game.model.StepType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static vn.daoduc.game.model.StepType.ACCUSE;
import static vn.daoduc.game.model.StepType.CHAPTER_INTRO;
import static vn.daoduc.game.model.StepType.FUND;
import static vn.daoduc.game.model.StepType.LUCK;
import static vn.daoduc.game.model.StepType.PLEDGE;
import static vn.daoduc.game.model.StepType.QUESTIONS;
import static vn.daoduc.game.model.StepType.RELIEF;
import static vn.daoduc.game.model.StepType.REPENT;
import static vn.daoduc.game.model.StepType.REVIEW;
import static vn.daoduc.game.model.StepType.SHOP;
import static vn.daoduc.game.model.StepType.SITUATION;
import static vn.daoduc.game.model.StepType.STEAL;

/** Đường đi chung: mọi người đi qua cùng danh sách màn này, mỗi người một tốc độ. Xem SPEC.md mục 2. */
@Component
public class Journey {

    private static final Map<Integer, List<StepType>> CHAPTERS = Map.of(
            1, List.of(CHAPTER_INTRO, QUESTIONS, REVIEW, LUCK),
            2, List.of(CHAPTER_INTRO, PLEDGE, QUESTIONS, REVIEW, SITUATION, FUND, STEAL),
            3, List.of(CHAPTER_INTRO, PLEDGE, QUESTIONS, REVIEW, LUCK, FUND, SHOP, ACCUSE),
            4, List.of(CHAPTER_INTRO, PLEDGE, QUESTIONS, REVIEW, SITUATION, RELIEF, ACCUSE, STEAL),
            5, List.of(CHAPTER_INTRO, PLEDGE, QUESTIONS, REVIEW, LUCK, SITUATION, ACCUSE, REPENT));

    private final List<Step> steps;

    public Journey(QuestionBank bank) {
        List<Step> list = new ArrayList<>();
        list.add(new Step(StepType.RULES, 0));
        for (int chapter = 1; chapter <= bank.chapterCount(); chapter++) {
            for (StepType type : CHAPTERS.get(chapter)) {
                list.add(new Step(type, chapter));
            }
        }
        list.add(new Step(StepType.FINISHED, 0));
        steps = List.copyOf(list);
    }

    public Step get(int index) {
        return steps.get(index);
    }

    public int size() {
        return steps.size();
    }
}
