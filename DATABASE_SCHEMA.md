# Database

Local file: `./data/galaxy` (H2). Tests use an in-memory database.

The original classes are not JPA entities. Their fields include `Random` and identity that is regenerated in constructors. An expedition is stored as the JSON from `GameEngine.export()` and rebuilt with `GameEngine.resume`.

| Table | Columns | Notes |
| --- | --- | --- |
| `players` | id, name, avatar, created_at, best_score, expeditions, achievements | Achievements are a comma-separated list |
| `expeditions` | id, player_id, ship_name, seed, state_json, score, status, updated_at | `status` is `ACTIVE` or `FILED` |
| `leaderboard` | id, player_id, player_name, ship_name, score, planets_explored, successes, mode, finished_at | `mode` is `SINGLE` or `MULTI` |
| `rooms` | code, seed, status, updated_at | `LOBBY`, `LIVE`, or `DONE` |
| `seats` | id, room_code, player_id, ship_name, ready, host, filed, state_json | `state_json` is null until launch |

Schema updates are Hibernate `ddl-auto=update` for the local file and `create-drop` in tests. No external database is required.

Deleting a player's progress removes their expeditions, leaderboard rows, and seats, and resets their best score.
