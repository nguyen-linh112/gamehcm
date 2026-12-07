import { useEffect } from 'react';
import { Button, Popconfirm } from 'antd';
import useNow from '../../hooks/useNow.js';
import { buildBoard, formatClock } from './board.js';

const STEP_TEXT = {
  RULES: () => 'Đang đọc luật',
  CHAPTER_INTRO: (r) => `Chặng ${r.chapter}`,
  QUESTIONS: (r) => `Chặng ${r.chapter} · ${r.correct}/${r.needed} câu`,
  REVIEW: (r) => `Chặng ${r.chapter} · xem đáp án`,
  FINISHED: () => 'Đã xong',
};

/** 5 ô ứng với 5 chặng: đã qua thì đầy, đang làm thì viền. */
function ChapterTrack({ row }) {
  return (
    <span className="track" aria-hidden="true">
      {[1, 2, 3, 4, 5].map((n) => {
        const passed = row.finished || n < row.chapter || (n === row.chapter && row.step === 'REVIEW');
        const current = !passed && n === row.chapter;
        return <i key={n} className={passed ? 'passed' : current ? 'current' : ''} />;
      })}
    </span>
  );
}

export default function HostPlaying({ room, game, send }) {
  const paused = room.status === 'PAUSED';
  const now = useNow(game.running, 500);
  const elapsed = game.elapsedMs + (game.running ? Math.max(0, now - game.receivedAt) : 0);
  const board = buildBoard(room, game);
  const finished = board.filter((r) => r.finished).length;
  const unfinished = board.length - finished;
  const togglePause = () => send(paused ? '/host/resume' : '/host/pause');

  // Phím P: tạm dừng / tiếp tục
  useEffect(() => {
    const onKey = (event) => {
      if (event.key.toLowerCase() === 'p' && !event.repeat && !event.ctrlKey && !event.metaKey) {
        send(paused ? '/host/resume' : '/host/pause');
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [paused, send]);

  return (
    <div className="host-game">
      <div className="host-bar">
        <span className="host-clock">{formatClock(elapsed)}</span>
        <span className="host-finished">
          {finished}/{board.length} người đã xong
        </span>
        {paused && <strong className="host-paused">ĐANG TẠM DỪNG</strong>}
        <span className="host-actions">
          <Button size="large" onClick={togglePause}>
            {paused ? 'Tiếp tục (P)' : 'Tạm dừng (P)'}
          </Button>
          <Popconfirm
            title="Kết thúc trò chơi?"
            description={unfinished > 0 ? `Còn ${unfinished} người chưa xong.` : 'Mọi người đã xong.'}
            okText="Kết thúc"
            cancelText="Chơi tiếp"
            onConfirm={() => send('/host/end')}
          >
            <Button size="large" type="primary">
              Kết thúc trò chơi
            </Button>
          </Popconfirm>
        </span>
      </div>

      {/* Đông người thì thu nhỏ từng dòng để cả lớp (35 người) vừa một màn chiếu */}
      <ol className={board.length > 12 ? 'board compact' : 'board'}>
        {board.map((row, index) => (
          <li key={row.id} className={`board-row${row.online ? '' : ' offline'}`}>
            <span className="rank">{index + 1}</span>
            <span className="dot" style={{ background: row.color }} />
            <span className="player-name">
              {row.name}
              {row.teamName && <small>Đội {row.teamName}</small>}
            </span>
            <span className="board-progress">
              <ChapterTrack row={row} />
              <small>{STEP_TEXT[row.step](row)}</small>
            </span>
            <span className="board-xu">{row.xu}</span>
          </li>
        ))}
      </ol>
    </div>
  );
}
