import { useEffect, useMemo, useState, type ReactNode } from "react";
import { api } from "./api";
import { tone } from "./sound";
import type { Game, Player, Room, Screen, Settings } from "./types";

const AVATARS = [
  ["nova", "Nova"],
  ["keel", "Keel"],
  ["ion", "Ion"],
  ["rust", "Rust"],
  ["moss", "Moss"],
  ["quartz", "Quartz"]
] as const;

const ROLES = [
  ["CAPTAIN", "Captain"],
  ["ENGINEER", "Engineer"],
  ["SCIENTIST", "Scientist"],
  ["SECURITY_OFFICER", "Security"]
] as const;

const emptySettings: Settings = { sound: true, motion: true };

function loadPlayer(): Player | null {
  const raw = localStorage.getItem("galaxy-player");
  return raw ? JSON.parse(raw) as Player : null;
}

export function App() {
  const [screen, setScreen] = useState<Screen>("welcome");
  const [player, setPlayer] = useState<Player | null>(loadPlayer);
  const [settings, setSettings] = useState<Settings>(() => {
    const raw = localStorage.getItem("galaxy-settings");
    return raw ? JSON.parse(raw) as Settings : emptySettings;
  });
  const [game, setGame] = useState<Game | null>(null);
  const [room, setRoom] = useState<Room | null>(null);
  const [roomCode, setRoomCode] = useState<string | null>(null);
  const [notice, setNotice] = useState<{ ok: boolean; text: string } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    document.body.classList.toggle("still", !settings.motion);
    localStorage.setItem("galaxy-settings", JSON.stringify(settings));
  }, [settings]);

  useEffect(() => {
    if (player) localStorage.setItem("galaxy-player", JSON.stringify(player));
  }, [player]);

  useEffect(() => {
    if (!roomCode || !player) return;
    let cancelled = false;
    const pull = async () => {
      try {
        const latest = await api.room(roomCode);
        if (cancelled) return;
        setRoom(latest);
        const mine = latest.seats.find((seat) => seat.playerId === player.id);
        if (mine?.game) setGame(mine.game);
      } catch {
        // The next poll retries. The player can still leave the room.
      }
    };
    const timer = window.setInterval(pull, 2000);
    let socket: WebSocket | null = null;
    try {
      const protocol = location.protocol === "https:" ? "wss" : "ws";
      socket = new WebSocket(`${protocol}://${location.host}/ws/rooms`);
      socket.onopen = () => socket?.send(JSON.stringify({ type: "subscribe", code: roomCode }));
      socket.onmessage = (event) => {
        const data = JSON.parse(event.data);
        if (!data.seats || cancelled) return;
        setRoom(data as Room);
        const mine = (data as Room).seats.find((seat) => seat.playerId === player.id);
        if (mine?.game) setGame(mine.game);
      };
    } catch {
      socket = null;
    }
    return () => {
      cancelled = true;
      window.clearInterval(timer);
      socket?.close();
    };
  }, [roomCode, player]);

  function flash(ok: boolean, text: string) {
    setNotice({ ok, text });
    setError(null);
    tone(ok, settings.sound);
  }

  async function guard(work: () => Promise<void>) {
    setBusy(true);
    try {
      await work();
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "The order failed.");
    } finally {
      setBusy(false);
    }
  }

  async function act(body: Record<string, unknown>) {
    if (!player) return;
    await guard(async () => {
      if (roomCode && room && room.status !== "LOBBY") {
        const turn = await api.roomAct(roomCode, { playerId: player.id, ...body });
        setRoom(turn.room);
        const mine = turn.room.seats.find((seat) => seat.playerId === player.id);
        setGame(mine?.game ?? null);
        flash(turn.ok, turn.message);
        return;
      }
      if (!game) return;
      const turn = await api.act(game.expeditionId, body);
      setGame(turn.game);
      flash(turn.ok, turn.message);
    });
  }

  const mine = room?.seats.find((seat) => seat.playerId === player?.id) ?? null;

  return (
    <>
      <Starfield motion={settings.motion} />
      <div className="app">
        {screen !== "welcome" && (
          <header className="topbar">
            <div className="brand">
              <strong>Galaxy of JavaQuest</strong>
              <span>{player ? `${player.name} · ${player.avatar}` : "No commander"}{roomCode ? ` · room ${roomCode}` : ""}</span>
            </div>
            <nav className="nav">
              <button className="ghost" onClick={() => setScreen("setup")}>Commanders</button>
              <button className="ghost" onClick={() => game && setScreen("bridge")} disabled={!game}>Bridge</button>
              <button className="ghost" onClick={() => setScreen("room")}>Multiplayer</button>
              <button className="ghost" onClick={() => setScreen("board")}>Leaderboard</button>
              <button className="ghost" onClick={() => setScreen("manual")}>How to fly</button>
              <button className="ghost" onClick={() => setScreen("settings")}>Settings</button>
            </nav>
          </header>
        )}
        {error && <p className="banner bad" style={{ margin: "0 16px 12px" }}>{error}</p>}
        {screen === "welcome" && <Welcome onPlay={() => setScreen(player ? "setup" : "setup")} onBoard={() => setScreen("board")} onManual={() => setScreen("manual")} />}
        {screen === "setup" && (
          <Setup
            busy={busy}
            current={player}
            onReady={(next, ship, resume) => guard(async () => {
              const saved = next.id ? next : await api.createPlayer(next.name, next.avatar);
              setPlayer(saved);
              if (resume) {
                try {
                  setGame(await api.active(saved.id));
                  setRoom(null);
                  setRoomCode(null);
                  setScreen("bridge");
                  return;
                } catch {
                  flash(false, "No open expedition. Launch a new ship.");
                }
              }
              const turn = await api.start(saved.id, ship);
              setGame(turn.game);
              setRoom(null);
              setRoomCode(null);
              flash(true, turn.message);
              setScreen("bridge");
            })}
          />
        )}
        {screen === "bridge" && game && (
          <Bridge game={game} notice={notice} busy={busy} room={room} onAct={act} onFinish={() => guard(async () => {
            if (!player) return;
            if (roomCode) {
              const turn = await api.finishRoom(roomCode, player.id);
              setRoom(turn.room);
              flash(turn.ok, turn.message);
            } else {
              const turn = await api.finish(game.expeditionId);
              setGame(turn.game);
              flash(turn.ok, turn.message);
            }
            setPlayer(await api.player(player.id));
          })} />
        )}
        {screen === "board" && <Board />}
        {screen === "manual" && <Manual />}
        {screen === "settings" && player && (
          <SettingsScreen
            settings={settings}
            player={player}
            onChange={setSettings}
            onReset={() => guard(async () => {
              if (!window.confirm("Clear every expedition, room seat, and score for this commander?")) return;
              await api.reset(player.id);
              setGame(null);
              setRoom(null);
              setRoomCode(null);
              setPlayer(await api.player(player.id));
              flash(true, "Progress cleared.");
            })}
          />
        )}
        {screen === "settings" && !player && <Sheet title="Settings"><p>Choose a commander first.</p></Sheet>}
        {screen === "room" && (
          <Multiplayer
            busy={busy}
            player={player}
            room={room}
            mineReady={mine?.ready ?? false}
            onCreate={(ship) => guard(async () => {
              if (!player) return;
              const turn = await api.createRoom(player.id, ship);
              setRoom(turn.room);
              setRoomCode(turn.room.code);
              flash(turn.ok, turn.message);
            })}
            onJoin={(code, ship) => guard(async () => {
              if (!player) return;
              const turn = await api.joinRoom(code, player.id, ship);
              setRoom(turn.room);
              setRoomCode(turn.room.code);
              flash(turn.ok, turn.message);
            })}
            onReady={(ready) => guard(async () => {
              if (!player || !roomCode) return;
              const turn = await api.ready(roomCode, player.id, ready);
              setRoom(turn.room);
              flash(turn.ok, turn.message);
            })}
            onStart={() => guard(async () => {
              if (!player || !roomCode) return;
              const turn = await api.startRoom(roomCode, player.id);
              setRoom(turn.room);
              const seat = turn.room.seats.find((item) => item.playerId === player.id);
              setGame(seat?.game ?? null);
              flash(turn.ok, turn.message);
              setScreen("bridge");
            })}
            onNeedPlayer={() => setScreen("setup")}
          />
        )}
      </div>
    </>
  );
}

function Starfield({ motion }: { motion: boolean }) {
  const stars = useMemo(() => Array.from({ length: 80 }, (_, index) => ({
    left: (index * 47) % 100,
    top: (index * 29) % 100,
    delay: (index % 9) * 0.4
  })), []);
  return (
    <div className="sky" aria-hidden="true">
      {stars.map((star, index) => (
        <span key={index} style={{
          position: "absolute",
          left: `${star.left}%`,
          top: `${star.top}%`,
          width: 2,
          height: 2,
          borderRadius: 2,
          background: index % 5 === 0 ? "#f0c36a" : "#d5e2df",
          opacity: motion ? 0.75 : 0.45
        }} />
      ))}
    </div>
  );
}

function Welcome({ onPlay, onBoard, onManual }: { onPlay: () => void; onBoard: () => void; onManual: () => void }) {
  return (
    <section className="welcome">
      <div className="hero">
        <div>
          <p className="tag">St. Edward's University · original Java expedition</p>
          <h1>Galaxy of JavaQuest</h1>
          <p className="lede">Name a starship, hire a crew, survey five worlds, and bring the cargo home. The Java objects from the original project decide every outcome.</p>
          <div className="actions">
            <button className="btn" onClick={onPlay}>Board the ship</button>
            <button className="ghost" onClick={onManual}>How to fly</button>
            <button className="ghost" onClick={onBoard}>Leaderboard</button>
          </div>
        </div>
        <div className="crest"><b>GoJ</b></div>
      </div>
    </section>
  );
}

function Setup({ busy, current, onReady }: { busy: boolean; current: Player | null; onReady: (player: Player, ship: string, resume: boolean) => void }) {
  const [name, setName] = useState(current?.name ?? "");
  const [avatar, setAvatar] = useState(current?.avatar ?? "nova");
  const [ship, setShip] = useState("Endeavour");
  const [selectedId, setSelectedId] = useState(current?.id ?? 0);
  const [roster, setRoster] = useState<Player[]>([]);
  useEffect(() => { api.players().then(setRoster).catch(() => setRoster([])); }, []);
  const known = roster.find((person) => person.id === selectedId) ?? (current?.id === selectedId ? current : null);
  const draft: Player = known && known.name === name && known.avatar === avatar
    ? known
    : { id: 0, name, avatar, bestScore: 0, expeditions: 0, achievements: [] };
  return (
    <section className="sheet">
      <div className="grid-two">
        <form onSubmit={(event) => { event.preventDefault(); onReady(draft, ship, false); }}>
          <h2>Commander</h2>
          <label>Name<input value={name} onChange={(event) => setName(event.target.value)} maxLength={40} required /></label>
          <div className="avatars">
            {AVATARS.map(([id, label]) => (
              <button type="button" key={id} className={avatar === id ? "ghost avatar-on" : "ghost"} onClick={() => setAvatar(id)}>{label}</button>
            ))}
          </div>
          <label>Starship<input value={ship} onChange={(event) => setShip(event.target.value)} maxLength={40} required /></label>
          <div className="row">
            <button className="btn" disabled={busy}>Launch expedition</button>
            <button type="button" className="ghost" disabled={busy || draft.id === 0} onClick={() => onReady(draft, ship, true)}>Resume open expedition</button>
          </div>
        </form>
        <div>
          <h2>Known commanders</h2>
          <div className="roster">
            {roster.map((person) => (
              <button type="button" key={person.id} onClick={() => { setSelectedId(person.id); setName(person.name); setAvatar(person.avatar); }} className="choice">
                <strong>{person.name}</strong>
                <span className="muted"> · best {person.bestScore} · {person.expeditions} filed</span>
              </button>
            ))}
            {roster.length === 0 && <p className="muted">No one has flown yet.</p>}
          </div>
        </div>
      </div>
    </section>
  );
}

function Bridge({ game, notice, busy, room, onAct, onFinish }: {
  game: Game;
  notice: { ok: boolean; text: string } | null;
  busy: boolean;
  room: Room | null;
  onAct: (body: Record<string, unknown>) => void;
  onFinish: () => void;
}) {
  const [role, setRole] = useState<string>("SCIENTIST");
  const [recruit, setRecruit] = useState("");
  const [crewIndex, setCrewIndex] = useState(0);
  const selected = game.currentPlanet == null ? null : game.planets[game.currentPlanet];
  return (
    <section className="bridge">
      <div className="orbit-wrap">
        <div className="sun" />
        <div className="ring ring-a" />
        <div className="ring ring-b" />
        {game.planets.map((planet) => {
          const angle = (planet.index / game.planets.length) * Math.PI * 2 - Math.PI / 2;
          const radius = planet.index % 2 === 0 ? 31 : 43;
          return (
            <button
              key={planet.name}
              className={`planet-btn${planet.explored ? " seen" : ""}${game.currentPlanet === planet.index ? " here" : ""}`}
              data-type={planet.type}
              style={{ left: `${50 + Math.cos(angle) * radius}%`, top: `${50 + Math.sin(angle) * radius}%` }}
              onClick={() => onAct({ type: "explore", planetIndex: planet.index })}
              disabled={busy}
              title={planet.description}
            >
              <small>{planet.name.replace("Planet-", "P")}</small>
            </button>
          );
        })}
      </div>
      <div>
        <div className="meters">
          <div className="meter"><span>Fuel</span><b>{game.fuel}</b><div className="bar"><span style={{ width: `${Math.min(100, (game.fuel / game.maxFuel) * 100)}%` }} /></div></div>
          <div className="meter"><span>Score</span><b>{game.score}</b></div>
          <div className="meter"><span>Charted</span><b>{game.explored}/{game.planetCount}</b></div>
        </div>
        {notice && <div className={notice.ok ? "banner" : "banner bad"}>{notice.text}</div>}
        <p className="muted">{game.shipName} · cargo {game.cargoLoad}/{game.maxCargo} · {game.cargo.join(", ") || "hold empty"}</p>
        {room && (
          <div className="row" style={{ margin: "8px 0" }}>
            {room.seats.map((seat) => <span key={seat.playerId} className="tag">{seat.shipName} {seat.score}</span>)}
          </div>
        )}
        <div className="stack">
          <h2>{selected ? selected.name : "Pick a world"}</h2>
          <p>{selected ? selected.description : "Each world costs 6 fuel to survey the first time. Holding orbit after that is free."}</p>
          {selected?.explored && selected.resources.map((resource, index) => (
            <button key={`${resource.name}-${index}`} className="ghost choice" disabled={busy} onClick={() => onAct({ type: "collect", resourceIndex: index })}>
              Collect {resource.name} · {resource.quantity} {resource.type} · value {Math.round(resource.value)}
            </button>
          ))}
          {selected?.explored && selected.aliens.map((alien, index) => (
            <div key={alien.name} className="list-card">
              <strong>{alien.description}</strong>
              <p className="muted">{alien.typeDescription}. Hostile crews will not negotiate or trade. Peaceful crews will not fight.</p>
              <div className="row">
                <button className="ghost" disabled={busy} onClick={() => onAct({ type: "encounter", planetIndex: index, action: 1, crewIndex })}>Negotiate</button>
                <button className="ghost" disabled={busy} onClick={() => onAct({ type: "encounter", planetIndex: index, action: 2, crewIndex })}>Trade</button>
                <button className="ghost" disabled={busy} onClick={() => onAct({ type: "encounter", planetIndex: index, action: 3, crewIndex })}>Fight</button>
              </div>
            </div>
          ))}
          {selected?.explored && selected.aliens.length === 0 && <p className="muted">No one answers the hailing channel.</p>}
        </div>
        <form className="stack" style={{ marginTop: 14 }} onSubmit={(event) => { event.preventDefault(); onAct({ type: "recruit", name: recruit, role }); setRecruit(""); }}>
          <h2>Crew</h2>
          <div className="roles">
            {ROLES.map(([id, label]) => (
              <button type="button" key={id} className={role === id ? "ghost role-on" : "ghost"} onClick={() => setRole(id)}>{label}</button>
            ))}
          </div>
          <div className="row">
            <input value={recruit} onChange={(event) => setRecruit(event.target.value)} placeholder="Crew name" maxLength={40} />
            <button className="btn" disabled={busy || game.crew.length >= 4}>Recruit</button>
          </div>
          {game.crew.map((member, index) => (
            <div key={`${member.name}-${index}`} className="list-card">
              <strong>{member.name}</strong> · {member.role.replaceAll("_", " ")}
              <p className="muted">{member.roleDescription}. STR {member.strength} · INT {member.intelligence} · AGI {member.agility} · TEC {member.technicalSkill}</p>
              <div className="row">
                <button type="button" className="ghost" disabled={busy} onClick={() => { setCrewIndex(index); onAct({ type: "special", crewIndex: index }); }}>Special action</button>
                <button type="button" className="danger" disabled={busy} onClick={() => onAct({ type: "dismiss", crewIndex: index })}>Dismiss</button>
                <button type="button" className={crewIndex === index ? "ghost role-on" : "ghost"} onClick={() => setCrewIndex(index)}>Lead contact</button>
              </div>
            </div>
          ))}
        </form>
        {game.achievements.length > 0 && <p>Badges: {game.achievements.join(" · ")}</p>}
        <div className="log">
          {[...game.log].reverse().map((line, index) => <p key={`${line}-${index}`}>{line}</p>)}
        </div>
        <div className="actions">
          <button className="btn" disabled={busy} onClick={onFinish}>{game.complete ? "File the completed log" : "File log early"}</button>
        </div>
      </div>
    </section>
  );
}

function Board() {
  const [rows, setRows] = useState<Awaited<ReturnType<typeof api.leaderboard>>>([]);
  useEffect(() => { api.leaderboard().then(setRows).catch(() => setRows([])); }, []);
  return (
    <section className="sheet">
      <h2>Leaderboard</h2>
      <table className="table">
        <thead><tr><th>Commander</th><th>Ship</th><th>Score</th><th>Worlds</th><th>Mode</th></tr></thead>
        <tbody>
          {rows.map((row, index) => (
            <tr key={`${row.shipName}-${row.finishedAt}-${index}`}>
              <td>{row.playerName}</td><td>{row.shipName}</td><td>{row.score}</td><td>{row.planetsExplored}</td><td>{row.mode}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {rows.length === 0 && <p className="muted">No filed expeditions yet.</p>}
    </section>
  );
}

function Manual() {
  return (
    <section className="sheet manual">
      <h2>How to fly</h2>
      <p>Survey a world from the chart. The first visit spends 6 fuel and scores 100. After that, the Java planet is marked explored and you can collect what it generated.</p>
      <p>Fuel taken from a world also refills the cells, up to 40 units. The engineer special action calls the original repair roll and, on success, refuels 25.</p>
      <p>Recruit up to four crew. Their strength, intelligence, agility, and technical skill still come from the original role tables. A special action calls <code>CrewMember.performSpecialAction</code>.</p>
      <p>Alien contact calls the original <code>negotiate</code>, <code>trade</code>, or <code>fight</code> method. Hostile aliens never negotiate or trade. Peaceful aliens never lose a fight. A successful contact can be settled only once. Trade moves five units of cargo and tries to bring back a rare artifact.</p>
      <p>Chart every world for a 400 point bonus. File the log to save the score. In a room, two ready ships launch into the same seeded sector and keep their own crews.</p>
    </section>
  );
}

function SettingsScreen({ settings, player, onChange, onReset }: { settings: Settings; player: Player; onChange: (next: Settings) => void; onReset: () => void }) {
  return (
    <section className="sheet">
      <h2>Settings</h2>
      <div className="row">
        <button className={settings.sound ? "btn" : "ghost"} onClick={() => onChange({ ...settings, sound: !settings.sound })}>{settings.sound ? "Sound on" : "Sound off"}</button>
        <button className={settings.motion ? "btn" : "ghost"} onClick={() => onChange({ ...settings, motion: !settings.motion })}>{settings.motion ? "Motion on" : "Motion off"}</button>
        <button className="danger" onClick={onReset}>Reset progress</button>
      </div>
      <p>{player.name} · best {player.bestScore} · {player.achievements.join(" · ") || "no badges yet"}</p>
    </section>
  );
}

function Multiplayer({ busy, player, room, mineReady, onCreate, onJoin, onReady, onStart, onNeedPlayer }: {
  busy: boolean;
  player: Player | null;
  room: Room | null;
  mineReady: boolean;
  onCreate: (ship: string) => void;
  onJoin: (code: string, ship: string) => void;
  onReady: (ready: boolean) => void;
  onStart: () => void;
  onNeedPlayer: () => void;
}) {
  const [ship, setShip] = useState("Relay");
  const [code, setCode] = useState("");
  if (!player) {
    return <Sheet title="Multiplayer"><button className="btn" onClick={onNeedPlayer}>Choose a commander first</button></Sheet>;
  }
  return (
    <section className="sheet">
      <h2>Shared sector</h2>
      <p className="muted">Two browser windows. Same room code. Each ship is a separate Java game with the same planet seed.</p>
      {!room && (
        <form className="grid-two" onSubmit={(event) => event.preventDefault()}>
          <div>
            <label>Your ship<input value={ship} onChange={(event) => setShip(event.target.value)} /></label>
            <button className="btn" disabled={busy} onClick={() => onCreate(ship)}>Open a room</button>
          </div>
          <div>
            <label>Room code<input value={code} onChange={(event) => setCode(event.target.value.toUpperCase())} maxLength={4} /></label>
            <button className="ghost" disabled={busy} onClick={() => onJoin(code, ship)}>Join</button>
          </div>
        </form>
      )}
      {room && (
        <div>
          <p>Room <strong>{room.code}</strong> · {room.status}</p>
          <div className="roster">
            {room.seats.map((seat) => (
              <div key={seat.playerId} className="list-card">{seat.playerName} · {seat.shipName} · {seat.ready ? "ready" : "waiting"} · score {seat.score}{seat.host ? " · host" : ""}</div>
            ))}
          </div>
          <div className="actions">
            {room.status === "LOBBY" && <button className="ghost" disabled={busy} onClick={() => onReady(!mineReady)}>{mineReady ? "Stand down" : "Ready"}</button>}
            {room.status === "LOBBY" && <button className="btn" disabled={busy} onClick={onStart}>Launch sector</button>}
          </div>
        </div>
      )}
    </section>
  );
}

function Sheet({ title, children }: { title: string; children: ReactNode }) {
  return <section className="sheet"><h2>{title}</h2>{children}</section>;
}
