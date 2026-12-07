import { useState } from 'react';
import { Switch } from 'antd';

/** Điền tên vào chỗ trống {a}, {b}; tắt tên thì nói chung chung. */
const fill = (line, showNames) =>
  line.text
    .replace('{a}', showNames ? line.a : 'Một người chơi')
    .replace('{b}', showNames ? (line.b ?? '') : 'một người khác');

export default function RecapStage({ recap }) {
  const [showNames, setShowNames] = useState(true);
  return (
    <>
      <label className="recap-toggle">
        <Switch checked={showNames} onChange={setShowNames} /> Hiện tên
      </label>
      {recap.length === 0 && <p className="center">Ván này không có sự việc nào nổi bật.</p>}
      <ol className="recap">
        {recap.map((line, index) => (
          <li key={index} className={line.good ? 'good' : 'bad'} style={{ '--delay': `${index * 0.45}s` }}>
            <span className="recap-chapter">{line.chapter > 0 ? `Chặng ${line.chapter}` : 'Cả ván'}</span>
            <span>{fill(line, showNames)}</span>
          </li>
        ))}
      </ol>
    </>
  );
}
