/** Số có dấu để người xem thấy ngay là được cộng hay bị trừ. */
export const signed = (value) => (value > 0 ? `+${value}` : value < 0 ? `−${-value}` : '0');

export const tone = (value) => (value > 0 ? 'plus' : value < 0 ? 'minus' : 'zero');
