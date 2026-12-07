import { useEffect } from 'react';
import confetti from 'canvas-confetti';
import { columnStyle } from './columns.js';

/** Bảng Tài: các thanh Xu mọc lần lượt từ thấp lên cao. */
export default function XuStage({ people }) {
  const ranked = [...people].sort((a, b) => b.publicXu - a.publicXu);
  const max = Math.max(1, ...ranked.map((p) => p.publicXu));
  const step = Math.min(0.3, 4 / ranked.length); // giây giữa hai dòng
  const totalSeconds = step * ranked.length + 0.6;

  useEffect(() => {
    const timer = setTimeout(
      () => confetti({ particleCount: 60, spread: 60, origin: { y: 0.8 }, disableForReducedMotion: true }),
      totalSeconds * 1000,
    );
    return () => clearTimeout(timer);
  }, [totalSeconds]);

  return (
    <>
      <ol className="xu-board" style={columnStyle(ranked.length)}>
        {ranked.map((person, index) => (
          <li key={person.id} style={{ '--delay': `${(ranked.length - 1 - index) * step}s` }}>
            <span className="rank">{index + 1}</span>
            <span className="dot" style={{ background: person.color }} />
            <span className="player-name">{person.name}</span>
            <span className="xu-bar">
              <i style={{ width: `${(Math.max(0, person.publicXu) / max) * 100}%` }} />
            </span>
            <span className="board-xu">{person.publicXu}</span>
          </li>
        ))}
      </ol>
      {ranked[0] && (
        <p className="leader" style={{ '--delay': `${totalSeconds}s` }}>
          Dẫn đầu về Tài: <strong>{ranked[0].name}</strong>
        </p>
      )}
    </>
  );
}
