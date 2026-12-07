/** Màu thẻ theo mức Đức (cùng các ngưỡng danh hiệu trong game-config.json). */
export const titleClass = (duc) => (duc >= 15 ? 'bright' : duc >= 5 ? 'polishing' : duc >= -5 ? 'raw' : 'cloudy');
