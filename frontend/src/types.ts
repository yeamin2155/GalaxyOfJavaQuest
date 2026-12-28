export type Player = {
  id: number;
  name: string;
  avatar: string;
  bestScore: number;
  expeditions: number;
  achievements: string[];
};

export type Crew = {
  name: string;
  role: string;
  roleDescription: string;
  strength: number;
  intelligence: number;
  agility: number;
  technicalSkill: number;
};

export type Resource = { name: string; type: string; quantity: number; value: number };
export type Alien = {
  name: string;
  type: string;
  typeDescription: string;
  hostile: boolean;
  homeWorld: string;
  description: string;
};

export type Planet = {
  index: number;
  name: string;
  type: string;
  explored: boolean;
  description: string;
  resourceCount: number;
  inhabitantCount: number;
  resources: Resource[];
  aliens: Alien[];
};

export type Game = {
  expeditionId: number;
  playerId: number;
  shipName: string;
  fuel: number;
  maxFuel: number;
  cargoLoad: number;
  maxCargo: number;
  score: number;
  complete: boolean;
  successes: number;
  failures: number;
  explored: number;
  planetCount: number;
  currentPlanet: number | null;
  cargo: string[];
  crew: Crew[];
  planets: Planet[];
  log: string[];
  achievements: string[];
};

export type Turn = { ok: boolean; message: string; game: Game };
export type ScoreRow = {
  playerName: string;
  shipName: string;
  score: number;
  planetsExplored: number;
  successes: number;
  mode: string;
  finishedAt: string;
};

export type Seat = {
  playerId: number;
  playerName: string;
  shipName: string;
  avatar: string;
  ready: boolean;
  host: boolean;
  filed: boolean;
  score: number;
  complete: boolean;
  game: Game | null;
};

export type Room = { code: string; status: string; seats: Seat[] };
export type RoomTurn = { ok: boolean; message: string; room: Room };

export type Screen = "welcome" | "setup" | "bridge" | "board" | "manual" | "settings" | "room";
export type Settings = { sound: boolean; motion: boolean };
