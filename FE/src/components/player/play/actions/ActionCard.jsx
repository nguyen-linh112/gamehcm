import { useEffect, useRef, useState } from 'react';
import TimeBar from '../TimeBar.jsx';

/** Khung chung của một màn đặc biệt: tiêu đề, đồng hồ, nội dung. */
export default function ActionCard({ title, hint, ms, turn, children }) {
  return (
    <section className="stamp action">
      <h2>{title}</h2>
      {hint && <p className="muted">{hint}</p>}
      <TimeBar ms={ms} turn={turn} />
      <div className="stack">{children}</div>
    </section>
  );
}

/** Chặn bấm đúp. Nếu server từ chối (ví dụ không đủ Xu) thì sau 1 giây bấm lại được. */
export function useSubmit(submit) {
  const [busy, setBusy] = useState(false);
  const timer = useRef(null);
  useEffect(() => () => clearTimeout(timer.current), []);
  const run = (payload) => {
    setBusy(true);
    clearTimeout(timer.current);
    timer.current = setTimeout(() => setBusy(false), 1000);
    submit(payload);
  };
  return [busy, run];
}

/** Danh sách chọn một, dùng nút to cho dễ bấm trên điện thoại. */
export function Choices({ items, value, onChange }) {
  return (
    <div className="choices" role="radiogroup">
      {items.map((item) => (
        <button
          key={item.value}
          type="button"
          role="radio"
          aria-checked={value === item.value}
          className={`choice${value === item.value ? ' selected' : ''}`}
          disabled={item.disabled}
          onClick={() => onChange(item.value)}
        >
          {item.color && <span className="dot" style={{ background: item.color }} />}
          <span className="choice-label">{item.label}</span>
          {item.extra != null && <span className="choice-extra">{item.extra}</span>}
        </button>
      ))}
    </div>
  );
}
