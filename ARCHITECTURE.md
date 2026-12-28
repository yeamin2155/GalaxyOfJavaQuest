# Architecture

```
Browser  http://localhost:5173
   │  REST /api        WebSocket /ws/rooms
   ▼
GameController  +  RoomSocketHandler
   │
ExpeditionService          RoomService
   │                        │
GameEngine  (original package GalaxyOfJavaQuest)
   │  Starship, Planet, Alien, CrewMember, Resource
   ▼
H2 file  ./data/galaxy
   players, expeditions, leaderboard, rooms, seats
```

`GameEngine` is the only place that mutates an expedition. The service layer does not reimplement survey, cargo, crew capacity, or alien contact. It loads an engine, calls one method, and writes `GameEngine.export()` as JSON.

The JSON is a `SavedExpedition`. On the next request, if the engine is not in memory, `GameEngine.resume` rebuilds the same `Starship`, `Planet`, `Alien`, `CrewMember`, and `Resource` objects. Restarting the backend takes that path. The API test clears the registry and reads the expedition back to prove it.

Multiplayer rooms share a `seed`. Each ready seat gets its own `GameEngine.begin(ship, seed, 5)`, so the planets match and the ships do not. Room actions go through the same `ExpeditionService.apply` switch as single player. Scores are filed with mode `MULTI`.

The browser never receives resource or alien details for a world that is still unexplored. Those details exist in the save because the planet already generated them, which is how the original `Planet` constructor works. The mapper hides them until `explored` is true.

Answer checks and score changes happen in Java. The interface only shows the `ActionResult` message and the snapshot the engine exported after the call.
