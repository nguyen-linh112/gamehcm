import { useEffect, useRef } from 'react';

/**
 * Gọi onChange khi value đổi. Không gọi ở lần đầu có giá trị, để mở lại trang không kêu lại chuyện cũ.
 * undefined nghĩa là chưa có dữ liệu.
 */
export default function useOnChange(value, onChange) {
  const previous = useRef(value);
  useEffect(() => {
    const before = previous.current;
    previous.current = value;
    if (before !== undefined && value !== undefined && before !== value) onChange(value, before);
  }, [value]); // eslint-disable-line react-hooks/exhaustive-deps
}
