import { useEffect } from 'react';

/**
 * Giữ màn hình không tự tắt. Cần thiết vì điện thoại tự khóa màn hình sẽ bị tính là rời màn chơi.
 * Trình duyệt chỉ cho dùng trên https (link Cloudflare) hoặc localhost; nơi khác thì bỏ qua.
 */
export default function useWakeLock(active) {
  useEffect(() => {
    if (!active || !navigator.wakeLock) return undefined;
    let lock = null;
    let stopped = false;

    const request = async () => {
      if (document.visibilityState !== 'visible') return;
      try {
        const next = await navigator.wakeLock.request('screen');
        if (stopped) next.release();
        else lock = next;
      } catch {
        // máy đang tiết kiệm pin thì có thể từ chối, game vẫn chơi bình thường
      }
    };

    request();
    // rời trang là mất khóa, quay lại phải xin lại
    document.addEventListener('visibilitychange', request);
    return () => {
      stopped = true;
      document.removeEventListener('visibilitychange', request);
      lock?.release().catch(() => {});
    };
  }, [active]);
}
