# API

Base URL `http://localhost:8080`. The dev server at `http://localhost:5173` proxies `/api` and `/ws`.

| Method | Path | Body | Result |
| --- | --- | --- | --- |
| GET | `/api/health` | | `{status:"ok"}` |
| POST | `/api/players` | `{name, avatar}` | Player |
| GET | `/api/players` | | Players, newest first |
| GET | `/api/players/{id}` | | Player |
| DELETE | `/api/players/{id}/progress` | | Clears expeditions, scores, and room seats for that player |
| POST | `/api/games` | `{playerId, shipName}` | `{ok, message, game}` |
| GET | `/api/games/{id}` | | Game snapshot |
| GET | `/api/players/{id}/active` | | Open expedition, or 404 |
| POST | `/api/games/{id}/act` | action | `{ok, message, game}` |
| POST | `/api/games/{id}/finish` | | Files the score if it is still open |
| GET | `/api/leaderboard` | | Top 20 scores |
| POST | `/api/rooms` | `{playerId, shipName}` | Creates a lobby and seats the host |
| POST | `/api/rooms/{code}/join` | `{playerId, shipName}` | |
| POST | `/api/rooms/{code}/ready` | `{playerId, ready}` | |
| POST | `/api/rooms/{code}/start` | `{playerId}` | Host only. At least two ready ships. |
| POST | `/api/rooms/{code}/act` | action plus `playerId` | |
| POST | `/api/rooms/{code}/finish` | `{playerId}` | Files that ship's score |
| GET | `/api/rooms/{code}` | | Room, including each ship's snapshot |

Actions:

| `type` | Fields |
| --- | --- |
| `explore` | `planetIndex` |
| `collect` | `resourceIndex` |
| `recruit` | `name`, `role` (`CAPTAIN`, `ENGINEER`, `SCIENTIST`, `SECURITY_OFFICER`) |
| `dismiss` | `crewIndex` |
| `encounter` | `planetIndex` is the alien index, `action` is 1 negotiate, 2 trade, 3 fight, `crewIndex` |
| `special` | `crewIndex` |

Errors are `{message}` with status 400 or 404.

WebSocket `ws://localhost:5173/ws/rooms` (proxied to port 8080):

- Send `{"type":"subscribe","code":"ABCD"}` and the server replies with the room.
- Later room changes are pushed to subscribers as the same room JSON.
- The interface uses the REST actions and treats the socket as a live update. Polling every two seconds covers a dropped socket.

Unexplored worlds omit `resources` and `aliens` in the JSON. Counts stay visible because the original planet description already included them.
