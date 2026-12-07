import { Client, ReconnectionTimeMode } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

/** Tạo kết nối STOMP, tự nối lại sau 1s, 2s, 4s, rồi tối đa 5s. */
export function createStompClient(token) {
  return new Client({
    webSocketFactory: () => new SockJS(`/ws?token=${encodeURIComponent(token)}`),
    reconnectDelay: 1000,
    maxReconnectDelay: 5000,
    reconnectTimeMode: ReconnectionTimeMode.EXPONENTIAL,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
  });
}
