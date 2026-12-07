import axios from 'axios';

const http = axios.create({ baseURL: '/api', timeout: 10000 });

export const errorMessage = (error) =>
  error?.response?.data?.message ?? 'Không kết nối được máy chủ.';

export const createRoom = () => http.post('/rooms', {}).then((r) => r.data);
export const joinRoom = (code, body) => http.post(`/rooms/${code}/join`, body).then((r) => r.data);
export const getRoom = (code) => http.get(`/rooms/${code}`).then((r) => r.data);
export const getRole = (code, token) =>
  http.get(`/rooms/${code}/me`, { headers: { 'X-Token': token } }).then((r) => r.data.role);
export const getServerInfo = () => http.get('/server-info').then((r) => r.data);
