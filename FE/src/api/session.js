// Lưu token để tải lại trang vẫn đúng người. Host và người chơi dùng khóa riêng.
const key = (kind, code) => `${kind === 'host' ? 'ddhost' : 'ddgame'}:${code}`;

export const loadToken = (kind, code) => localStorage.getItem(key(kind, code));
export const saveToken = (kind, code, token) => localStorage.setItem(key(kind, code), token);
export const clearToken = (kind, code) => localStorage.removeItem(key(kind, code));
