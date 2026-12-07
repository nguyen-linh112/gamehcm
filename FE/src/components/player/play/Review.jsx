import { Button } from 'antd';

export default function Review({ play, ms, onNext }) {
  return (
    <section className="stamp">
      <h2>Xong chặng {play.chapter}!</h2>
      {/* gained = Xu của câu đúng cuối cùng cộng thưởng xong chặng */}
      {play.lastResult && (
        <p className="verdict-right">+{play.lastResult.gained} Xu (câu cuối và thưởng xong chặng)</p>
      )}
      <Button type="primary" size="large" onClick={onNext} block>
        Đi tiếp{ms != null && ` (${Math.ceil(ms / 1000)})`}
      </Button>
      <ul className="review">
        {play.review?.map((item) => (
          <li key={item.question} className={item.correct ? 'right' : 'wrong'}>
            <p className="review-question">{item.question}</p>
            {!item.correct && <p className="muted">Bạn chọn: {item.yourAnswer ?? 'không kịp chọn'}</p>}
            <p>
              <strong>Đáp án đúng: {item.correctAnswer}</strong>
            </p>
            <p>{item.explanation}</p>
            <p className="muted">{item.source}</p>
          </li>
        ))}
      </ul>
    </section>
  );
}
