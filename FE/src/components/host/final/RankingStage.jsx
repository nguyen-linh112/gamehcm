import { useEffect, useState } from 'react';
import { motion, useReducedMotion } from 'framer-motion';
import confetti from 'canvas-confetti';
import { ArrowDownOutlined, ArrowUpOutlined } from '@ant-design/icons';
import { columnStyle } from './columns.js';
import PlayerDetail from './PlayerDetail.jsx';
import { playSound } from '../../../sound/sound.js';

const SHUFFLE_AFTER_MS = 1500;

function Board({ title, entries, byId, sorted, onOpen, reduced }) {
  if (!entries?.length) return null;
  // Lúc đầu xếp như bảng Tài, sau đó đổi chỗ theo điểm cuối
  const rows = [...entries].sort((a, b) => (sorted ? a.rank - b.rank : a.publicRank - b.publicRank));
  return (
    <section className="ranking">
      <h2>{title}</h2>
      <ol style={columnStyle(rows.length, 10)}>
        {rows.map((entry) => {
          const members = entry.playerIds.map((id) => byId.get(id)).filter(Boolean);
          const moved = entry.publicRank - entry.rank;
          const big = Math.abs(moved) >= 3 ? (moved > 0 ? ' up-big' : ' down-big') : '';
          return (
            <motion.li
              key={entry.playerIds[0]}
              layout={!reduced}
              transition={{ duration: 0.9, ease: [0.77, 0, 0.175, 1] }}
            >
              <button
                type="button"
                className={`rank-row${sorted ? big : ''}${sorted && entry.rank === 1 ? ' winner' : ''}`}
                onClick={() => onOpen(entry)}
              >
                <span className="rank">{sorted ? entry.rank : entry.publicRank}</span>
                <span className="dot" style={{ background: members[0]?.color }} />
                <span className="player-name">
                  {entry.teamName ? `Đội ${entry.teamName}` : members[0]?.name}
                  {entry.teamName && <small>{members.map((m) => m.name).join(', ')}</small>}
                </span>
                {sorted && moved !== 0 && (
                  <span className={`moved ${moved > 0 ? 'plus' : 'minus'}`}>
                    {moved > 0 ? <ArrowUpOutlined aria-label="lên" /> : <ArrowDownOutlined aria-label="tụt" />}
                    {Math.abs(moved)}
                  </span>
                )}
                <span className="board-xu">{sorted ? entry.finalXu : entry.publicXu}</span>
              </button>
            </motion.li>
          );
        })}
      </ol>
    </section>
  );
}

export default function RankingStage({ finale, byId }) {
  const [sorted, setSorted] = useState(false);
  const [open, setOpen] = useState(null);
  const reduced = useReducedMotion();

  useEffect(() => {
    const timers = [
      setTimeout(() => setSorted(true), SHUFFLE_AFTER_MS),
      setTimeout(() => {
        confetti({ particleCount: 220, spread: 110, origin: { y: 0.5 }, disableForReducedMotion: true });
        playSound('win');
      }, SHUFFLE_AFTER_MS + 1000),
    ];
    return () => timers.forEach(clearTimeout);
  }, []);

  const shared = { byId, sorted, reduced, onOpen: setOpen };

  return (
    <>
      <p className="muted ranking-hint">
        {sorted
          ? 'Xu sau khi nhân hệ số Đức và chia đội. Bấm vào một dòng để xem chi tiết.'
          : 'Thứ hạng nếu chỉ nhìn Xu…'}
      </p>
      <Board title="Bảng xếp hạng" entries={finale.finished} {...shared} />
      <Board title="Chưa hoàn thành" entries={finale.unfinished} {...shared} />
      <PlayerDetail entry={open} byId={byId} finale={finale} onClose={() => setOpen(null)} />
    </>
  );
}
