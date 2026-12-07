/** Ghép tiến độ với tên người và đội, xếp theo Xu công khai. */
export function buildBoard(room, game) {
  const players = new Map(room.players.map((p) => [p.id, p]));
  const teams = new Map(room.teams.map((t) => [t.id, t]));
  return game.rows
    .filter((row) => players.has(row.playerId))
    .map((row) => {
      const player = players.get(row.playerId);
      return { ...row, ...player, teamName: teams.get(player.teamId)?.name };
    })
    .sort((a, b) => b.xu - a.xu);
}

export function formatClock(ms) {
  const total = Math.floor(ms / 1000);
  return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`;
}
