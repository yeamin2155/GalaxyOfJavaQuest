import type { Game, Player, Room, RoomTurn, ScoreRow, Turn } from "./types";

async function read<T>(response: Response): Promise<T> {
  const text = await response.text();
  const data = text ? JSON.parse(text) : {};
  if (!response.ok) {
    throw new Error(data.message || "The ship could not complete that order.");
  }
  return data as T;
}

async function post<T>(url: string, body: unknown): Promise<T> {
  const response = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body)
  });
  return read<T>(response);
}

export const api = {
  players: () => fetch("/api/players").then((response) => read<Player[]>(response)),
  createPlayer: (name: string, avatar: string) => post<Player>("/api/players", { name, avatar }),
  player: (id: number) => fetch(`/api/players/${id}`).then((response) => read<Player>(response)),
  reset: (id: number) => fetch(`/api/players/${id}/progress`, { method: "DELETE" }).then((response) => read<{ message: string }>(response)),
  start: (playerId: number, shipName: string) => post<Turn>("/api/games", { playerId, shipName }),
  game: (id: number) => fetch(`/api/games/${id}`).then((response) => read<Game>(response)),
  active: (playerId: number) => fetch(`/api/players/${playerId}/active`).then((response) => read<Game>(response)),
  act: (id: number, body: unknown) => post<Turn>(`/api/games/${id}/act`, body),
  finish: (id: number) => post<Turn>(`/api/games/${id}/finish`, {}),
  leaderboard: () => fetch("/api/leaderboard").then((response) => read<ScoreRow[]>(response)),
  createRoom: (playerId: number, shipName: string) => post<RoomTurn>("/api/rooms", { playerId, shipName }),
  joinRoom: (code: string, playerId: number, shipName: string) => post<RoomTurn>(`/api/rooms/${code}/join`, { playerId, shipName }),
  ready: (code: string, playerId: number, ready: boolean) => post<RoomTurn>(`/api/rooms/${code}/ready`, { playerId, ready }),
  startRoom: (code: string, playerId: number) => post<RoomTurn>(`/api/rooms/${code}/start`, { playerId, ready: true }),
  roomAct: (code: string, body: unknown) => post<RoomTurn>(`/api/rooms/${code}/act`, body),
  finishRoom: (code: string, playerId: number) => post<RoomTurn>(`/api/rooms/${code}/finish`, { playerId }),
  room: (code: string) => fetch(`/api/rooms/${code}`).then((response) => read<Room>(response))
};
