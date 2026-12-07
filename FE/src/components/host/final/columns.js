/** Chia danh sách dài thành nhiều cột đọc từ trên xuống, để cả lớp vừa một màn chiếu. */
export function columnStyle(count, perColumn = 12, maxColumns = 3) {
  const columns = Math.min(maxColumns, Math.max(1, Math.ceil(count / perColumn)));
  return {
    gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))`,
    gridTemplateRows: `repeat(${Math.max(1, Math.ceil(count / columns))}, auto)`,
  };
}
