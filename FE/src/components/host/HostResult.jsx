import { Button } from 'antd';
import { Link } from 'react-router-dom';
import { buildBoard, formatClock } from './board.js';

function Board({ title, rows }) {
  if (rows.length === 0) return null;
  return (
    <section>
      <h2>{title}</h2>
      <ol className="board">
        {rows.map((row, index) => (
          <li key={row.id} className="board-row">
            <span className="rank">{index + 1}</span>
            <span className="dot" style={{ background: row.color }} />
            <span className="player-name">
              {row.name}
              {row.teamName && <small>Đội {row.teamName}</small>}
            </span>
            <span className="board-progress">
              <small>{row.finished ? 'Đã xong' : `Dừng ở chặng ${Math.max(row.chapter, 1)}`}</small>
            </span>
            <span className="board-xu">{row.xu}</span>
          </li>
        ))}
      </ol>
    </section>
  );
}

export default function HostResult({ room, game }) {
  const board = buildBoard(room, game);
  // Đội có bất kỳ ai chưa xong thì cả đội vào bảng "Chưa hoàn thành"
  const lateTeams = new Set(board.filter((r) => !r.finished && r.teamId).map((r) => r.teamId));
  const isLate = (row) => !row.finished || lateTeams.has(row.teamId);

  return (
    <div className="host-game">
      <div className="host-bar">
        <h2>Trò chơi đã kết thúc sau {formatClock(game.elapsedMs)}</h2>
        <span className="host-actions">
          <Link to="/">
            <Button size="large">Về trang chủ</Button>
          </Link>
        </span>
      </div>
      <p className="muted">Đây là bảng Xu công khai. Màn kết đầy đủ được làm ở mốc 4.</p>
      <ul className="news">
        {game.news.slice(-4).map((item) => (
          <li key={item.seq}>{item.text}</li>
        ))}
      </ul>
      <Board title="Bảng xếp hạng" rows={board.filter((r) => !isLate(r))} />
      <Board title="Chưa hoàn thành" rows={board.filter(isLate)} />
    </div>
  );
}
