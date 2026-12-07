import { useEffect, useState } from 'react';
import { Spin } from 'antd';
import TimeBar from './TimeBar.jsx';

export default function QuestionScreen({ play, ms, onAnswer, onHint }) {
  const { question, locked, lastResult } = play;
  const [picked, setPicked] = useState(null);

  // Có trạng thái mới từ server thì mở khóa nút (kể cả khi lựa chọn vừa rồi bị từ chối)
  useEffect(() => setPicked(null), [play]);

  const dots = (
    <div className="answer-dots" aria-label={`Đã đúng ${play.correct} trên ${play.needed} câu`}>
      {Array.from({ length: play.needed }, (_, i) => (
        <span key={i} className={i < play.correct ? 'done' : ''} />
      ))}
    </div>
  );

  if (locked) {
    return (
      <section className="stamp center verdict-wrong" role="status">
        {dots}
        <h2>{lastResult?.timedOut ? 'Hết giờ' : 'Chưa đúng'}</h2>
        <p>Câu mới sau {ms == null ? '…' : Math.ceil(ms / 1000)} giây</p>
        <TimeBar ms={ms} turn={`lock-${lastResult?.seq}`} />
      </section>
    );
  }

  if (!question) {
    return (
      <section className="stamp center">
        <Spin />
        <p>Đang lấy câu hỏi…</p>
      </section>
    );
  }

  const choose = (key) => {
    setPicked(key);
    onAnswer(question.seq, key);
  };

  return (
    <section className="question">
      {dots}
      {lastResult?.correct && play.correct > 0 && (
        <p className="verdict-right" key={lastResult.seq} role="status">
          Đúng! +{lastResult.gained} Xu
        </p>
      )}
      <TimeBar ms={ms} turn={`q-${question.seq}`} />
      <h2 className="question-text">{question.text}</h2>
      <div className="options">
        {question.options.map((option) => (
          <button
            key={`${question.seq}-${option.key}`}
            type="button"
            className={`option option-${option.key}${picked === option.key ? ' picked' : ''}`}
            disabled={picked != null || ms === 0}
            onClick={() => choose(option.key)}
          >
            <span className="option-key">{option.key}</span>
            <span>{option.text}</span>
          </button>
        ))}
      </div>
      <button
        type="button"
        className="hint-button"
        disabled={question.hintUsed || picked != null || ms === 0}
        onClick={() => onHint(question.seq)}
      >
        {question.hintUsed ? 'Đã hỏi người quen' : `Hỏi người quen (${question.hintCost} Xu)`}
      </button>
    </section>
  );
}
