import { useRef } from 'react';

/** Thanh thời gian co dần. total lấy theo giá trị đầu tiên thấy được của lượt này. */
export default function TimeBar({ ms, turn }) {
  const total = useRef({ turn: null, ms: 1 });
  if (ms == null) return null;
  if (total.current.turn !== turn) total.current = { turn, ms: Math.max(ms, 1) };
  const ratio = Math.min(1, ms / total.current.ms);

  return (
    <div className="timebar" role="timer" aria-label={`Còn ${Math.ceil(ms / 1000)} giây`}>
      <div className="timebar-track">
        <div className="timebar-fill" style={{ transform: `scaleX(${ratio})` }} />
      </div>
      <span className="timebar-number">{Math.ceil(ms / 1000)}</span>
    </div>
  );
}
