package vn.daoduc.game.model;

/** Các loại màn trên đường đi của một người chơi. */
public enum StepType {
    RULES,
    CHAPTER_INTRO,
    PLEDGE,      // cam kết
    QUESTIONS,
    REVIEW,
    SITUATION,   // tình huống
    LUCK,        // vận may
    FUND,        // quỹ xây cầu
    SHOP,        // cửa hàng hào nhoáng
    RELIEF,      // cứu trợ
    ACCUSE,      // tố cáo
    STEAL,       // cướp / chia sẻ
    REPENT,      // tự kiểm điểm
    FINISHED
}
