import { useCallback, useEffect, useRef, useState } from 'react';
import { createStompClient } from '../api/stomp.js';
import { getRole } from '../api/http.js';

/**
 * Nối WebSocket cho một phòng.
 * onError: câu lỗi server trả về. onInvalid: token không còn dùng được (phòng đã mất, bị mời ra).
 */
export default function useRoomSocket(code, token, { onError, onInvalid } = {}) {
  const [publicState, setPublicState] = useState(null);
  const [privateState, setPrivateState] = useState(null);
  const [hostState, setHostState] = useState(null);
  const [connected, setConnected] = useState(false);
  const clientRef = useRef(null);
  const handlers = useRef({});
  handlers.current = { onError, onInvalid };

  useEffect(() => {
    setPublicState(null);
    setPrivateState(null);
    setHostState(null);
    if (!token) return undefined;

    let stopped = false;
    const client = createStompClient(token);
    clientRef.current = client;
    const body = (frame) => JSON.parse(frame.body);
    // receivedAt: mốc theo đồng hồ máy này, dùng để bù lệch giờ với server
    const stamped = (frame) => ({ ...body(frame), receivedAt: Date.now() });

    client.onConnect = () => {
      setConnected(true);
      client.subscribe(`/topic/room/${code}/public`, (f) => setPublicState(body(f)));
      client.subscribe('/user/queue/private', (f) => setPrivateState(stamped(f)));
      client.subscribe('/user/queue/host', (f) => setHostState(stamped(f)));
      client.subscribe('/user/queue/errors', (f) => handlers.current.onError?.(body(f).message));
      client.publish({ destination: `/app/room/${code}/sync` });
    };

    client.onWebSocketClose = () => {
      if (stopped) return;
      setConnected(false);
      // Mất mạng thì cứ thử lại; chỉ bỏ cuộc khi server nói token không còn hiệu lực
      getRole(code, token).catch((error) => {
        const status = error?.response?.status;
        if (!stopped && (status === 401 || status === 404)) {
          client.deactivate();
          handlers.current.onInvalid?.();
        }
      });
    };

    client.activate();
    return () => {
      stopped = true;
      setConnected(false);
      client.deactivate();
    };
  }, [code, token]);

  // quiet = true: gửi ngầm (báo rời màn hình), mất mạng thì không hiện lỗi
  const send = useCallback(
    (path, payload, quiet) => {
      const client = clientRef.current;
      if (!client?.connected) {
        if (!quiet) handlers.current.onError?.('Đang mất kết nối, thử lại sau.');
        return;
      }
      client.publish({
        destination: `/app/room/${code}${path}`,
        body: payload ? JSON.stringify(payload) : undefined,
        headers: { 'content-type': 'application/json' },
      });
    },
    [code],
  );

  return { publicState, privateState, hostState, connected, send };
}
