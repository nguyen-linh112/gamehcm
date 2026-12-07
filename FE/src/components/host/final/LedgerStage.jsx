import { signed, tone } from '../../format.js';

const HEADS = ['Công khai', 'Sổ ẩn', 'Chốt ván', 'Trả nợ', 'Xu ròng'];

/** Mở sổ ẩn, chốt quỹ cầu và tố cáo, trả nợ ngân hàng. */
export default function LedgerStage({ people, notes }) {
  const ranked = [...people].sort((a, b) => b.publicXu - a.publicXu);
  const half = ranked.length > 12 ? Math.ceil(ranked.length / 2) : ranked.length;
  const tables = [ranked.slice(0, half), ranked.slice(half)].filter((t) => t.length > 0);

  return (
    <>
      {notes.length > 0 && (
        <ul className="notes">
          {notes.map((note, index) => (
            <li key={index} className={note.good ? 'good' : 'bad'}>
              {note.text}
            </li>
          ))}
        </ul>
      )}
      <div className={`ledgers${ranked.length > 12 ? ' dense' : ''}`}>
        {tables.map((rows, index) => (
          <table key={index} className="ledger">
            <thead>
              <tr>
                <th>Người chơi</th>
                {HEADS.map((head) => (
                  <th key={head}>{head}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.map((p) => {
                const debt = p.loan + p.interest;
                return (
                  <tr key={p.id}>
                    <th scope="row">
                      <span className="dot" style={{ background: p.color }} />
                      {p.name}
                    </th>
                    <td>{p.publicXu}</td>
                    <td className={tone(p.hiddenXu)}>{signed(p.hiddenXu)}</td>
                    <td className={tone(p.closingXu)}>{signed(p.closingXu)}</td>
                    <td className={tone(-debt)}>{signed(-debt)}</td>
                    <td className="net">{p.net}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        ))}
      </div>
    </>
  );
}
