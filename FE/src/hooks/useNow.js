import { useEffect, useState } from 'react';

/** Giờ hiện tại, cập nhật đều khi đang cần đếm. */
export default function useNow(active, interval = 200) {
  const [now, setNow] = useState(() => Date.now());

  useEffect(() => {
    if (!active) return undefined;
    setNow(Date.now());
    const id = setInterval(() => setNow(Date.now()), interval);
    return () => clearInterval(id);
  }, [active, interval]);

  return now;
}
