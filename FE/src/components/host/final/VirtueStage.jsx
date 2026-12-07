import { signed } from '../../format.js';
import { titleClass } from './titles.js';

/** Lật từng thẻ: mặt trước là Xu ròng, mặt sau là điểm Đức, danh hiệu, hệ số. */
export default function VirtueStage({ people }) {
  const ranked = [...people].sort((a, b) => b.publicXu - a.publicXu);
  const count = ranked.length;
  const columns = count <= 3 ? count : count <= 8 ? 4 : count <= 18 ? 6 : 7;
  const step = Math.min(0.45, 5 / count);

  return (
    <ul
      className={`cards${count > 18 ? ' dense' : ''}`}
      style={{ gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))` }}
    >
      {ranked.map((p, index) => (
        <li key={p.id} className="card" style={{ '--delay': `${0.8 + index * step}s` }}>
          <div className="card-inner">
            <div className="card-face card-front">
              <span className="card-name">{p.name}</span>
              <span className="card-big">{p.net}</span>
              <span>Xu ròng</span>
            </div>
            <div className={`card-face card-back ${titleClass(p.duc)}`}>
              <span className="card-name">{p.name}</span>
              <strong>{p.title}</strong>
              <span>
                Đức {signed(p.duc)} · ×{p.coefficient.toFixed(2)}
              </span>
              <span className="card-big">{p.personalScore}</span>
            </div>
          </div>
        </li>
      ))}
    </ul>
  );
}
