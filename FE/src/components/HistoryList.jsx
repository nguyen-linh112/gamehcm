import { signed, tone } from './format.js';

/** Lịch sử từng việc đã làm: được bao nhiêu Xu, bao nhiêu Đức. Chỉ dùng ở màn kết. */
export default function HistoryList({ history, startingXu }) {
  const chapters = [...new Set(history.map((h) => h.chapter))].sort((a, b) => a - b);
  return (
    <div className="history">
      <p className="history-start">Vốn ban đầu: {startingXu} Xu</p>
      {chapters.map((chapter) => (
        <section key={chapter}>
          <h3>Chặng {chapter}</h3>
          <ul>
            {history
              .filter((h) => h.chapter === chapter)
              .map((line, index) => (
                <li key={index}>
                  <span className="history-text">
                    {line.text}
                    {line.note && <small>{line.note}</small>}
                  </span>
                  {line.xu !== 0 && <span className={`chip ${tone(line.xu)}`}>{signed(line.xu)} Xu</span>}
                  {line.duc !== 0 && <span className={`chip ${tone(line.duc)}`}>{signed(line.duc)} Đức</span>}
                </li>
              ))}
          </ul>
        </section>
      ))}
    </div>
  );
}
