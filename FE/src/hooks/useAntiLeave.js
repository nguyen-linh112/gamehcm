import { useCallback, useEffect, useRef, useState } from 'react';

/*
 * Chống rời màn hình. Máy chỉ BÁO cho server "vừa rời" hay "đã quay lại";
 * phạt và đếm giờ đều do server làm.
 */

const root = () => document.documentElement;
const fullscreenElement = () => document.fullscreenElement ?? document.webkitFullscreenElement ?? null;

// Safari trên iPhone không cho trang web bật toàn màn hình, nên không bắt buộc
const supportsFullscreen = () =>
  !/iPhone|iPod/.test(navigator.userAgent) &&
  Boolean(document.fullscreenEnabled || document.webkitFullscreenEnabled);

const pageInFront = () => document.visibilityState === 'visible' && document.hasFocus();

/** active: đang trong lúc phải ở lại màn hình. violating: server đang đếm ngược. */
export default function useAntiLeave({ active, violating, send }) {
  const [needed, setNeeded] = useState(supportsFullscreen);
  const [full, setFull] = useState(() => Boolean(fullscreenElement()));
  const [front, setFront] = useState(pageInFront);
  const wasFull = useRef(Boolean(fullscreenElement()));
  const latest = useRef({});
  latest.current = { active, send, needed };

  useEffect(() => {
    const away = (fullscreen) => {
      if (latest.current.active) latest.current.send('/away', { fullscreen }, true);
    };
    // Báo ngay trong sự kiện: rời rồi quay lại thật nhanh thì state React có thể không kịp đổi
    const backIfReady = () => {
      if (pageInFront() && (!latest.current.needed || fullscreenElement())) {
        latest.current.send('/back', undefined, true);
      }
    };
    const onFullscreen = () => {
      const now = Boolean(fullscreenElement());
      if (wasFull.current && !now && latest.current.needed) away(true);
      wasFull.current = now;
      setFull(now);
      if (now) backIfReady();
    };
    const onFront = () => {
      const now = pageInFront();
      if (now) backIfReady();
      else away(false);
      setFront(now);
    };
    const onHide = () => away(false);

    const events = [
      [document, 'fullscreenchange', onFullscreen],
      [document, 'webkitfullscreenchange', onFullscreen],
      [document, 'visibilitychange', onFront],
      [window, 'blur', onFront],
      [window, 'focus', onFront],
      [window, 'pagehide', onHide],
    ];
    events.forEach(([target, name, handler]) => target.addEventListener(name, handler));
    return () => events.forEach(([target, name, handler]) => target.removeEventListener(name, handler));
  }, []);

  const ok = front && (!needed || full);

  // Đã đủ điều kiện chơi (quay lại trang, bật lại toàn màn hình, hoặc vừa tải lại) thì báo server
  useEffect(() => {
    if (ok && (violating || active)) send('/back', undefined, true);
  }, [ok, violating, active, send]);

  const enter = useCallback(async () => {
    const element = root();
    const request = async () =>
      element.requestFullscreen
        ? element.requestFullscreen({ navigationUI: 'hide' })
        : element.webkitRequestFullscreen();
    // Vài trình duyệt trong ứng dụng không báo lỗi mà cũng không bật: chờ tối đa 1,5 giây
    const giveUp = new Promise((resolve) => setTimeout(resolve, 1500));
    await Promise.race([request(), giveUp]).catch(() => {});
    await new Promise((resolve) => setTimeout(resolve, 100));
    // Máy không bật được thì không chặn người chơi
    if (!fullscreenElement()) setNeeded(false);
    setFront(true);
  }, []);

  return { needFullscreen: needed && !full, enter };
}
