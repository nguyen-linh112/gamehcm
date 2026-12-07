import { useEffect } from 'react';
import HistoryList from '../../HistoryList.jsx';
import { playSound } from '../../../sound/sound.js';
import { signed } from '../../format.js';

/** Kết quả riêng của mình, chỉ có sau khi màn chiếu đã lật Đức và xếp hạng. */
export default function MyResult({ result }) {
  useEffect(() => playSound('win'), []);
  const debt = result.loan + result.interest;
  const team = result.members.length > 1;
  const rows = [
    ['Xu công khai', result.publicXu],
    ['Sổ ẩn', signed(result.hiddenXu)],
    ['Chốt cuối ván', signed(result.closingXu)],
    ...(debt > 0 ? [[`Trả nợ (gốc ${result.loan}, lãi ${result.interest})`, signed(-debt)]] : []),
    ['Xu ròng', result.net],
    [`Điểm Đức ${signed(result.duc)}`, `×${result.coefficient.toFixed(2)}`],
    ['Điểm cá nhân', result.personalScore],
  ];

  return (
    <>
      <section className="stamp center">
        <p className="result-title">{result.title}</p>
        <p className="result-score">{result.finalXu} Xu</p>
        <p>
          Hạng <strong>{result.rank}</strong> / {result.boardSize}
          {!result.finished && ' (bảng Chưa hoàn thành)'}
        </p>
      </section>

      <section className="stamp">
        <h2>Cách tính</h2>
        <dl className="breakdown">
          {rows.map(([label, value]) => (
            <div key={label}>
              <dt>{label}</dt>
              <dd>{value}</dd>
            </div>
          ))}
        </dl>
        {team && (
          <>
            <p className="muted">
              Đội gộp điểm cá nhân, chia đều rồi trừ {result.teamFee} Xu phí quỹ đội, mỗi người {result.finalXu} Xu.
            </p>
            <dl className="breakdown">
              {result.members.map((member, index) => (
                <div key={index}>
                  <dt>{member.name}</dt>
                  <dd>{member.personalScore}</dd>
                </div>
              ))}
            </dl>
          </>
        )}
      </section>

      <section className="stamp">
        <h2>Bạn đã làm gì</h2>
        <HistoryList history={result.history} startingXu={result.startingXu} />
      </section>
    </>
  );
}
