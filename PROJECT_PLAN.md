# Project plan

The repository that was found is [GalaxyOfJavaQuest](https://github.com/yeamin2155/GalaxyOfJavaQuest). Its README and classes describe a space expedition. There is no question bank. The plan follows the code that is actually there.

1. Read every original Java type and record what compiled, what did not, and what nothing called.
2. Repair the compile breaks without replacing the domain model: package of `Encounter`, empty `CrewAbility`, and the `Starship` operations `GameEngine` already tried to call.
3. Turn `GameEngine` into something both a console and a web client can drive. Keep `negotiate`, `trade`, `fight`, crew roles, planet generation, and cargo rules as the rules of the game.
4. Save expeditions, players, and scores in a local H2 file so a restart does not wipe a flight.
5. Build the chart, crew panel, leaderboard, settings, and a two-ship room on top of those APIs.
6. Prove a flight with unit tests, an API test that clears the in-memory engines and reads the database again, and a browser pass.

Out of scope for this pass: a quiz mode. Adding one would invent a game the Java model does not play. The original `main` and `main` branch history stay intact. Work is on `feature/galaxy-of-java-full-game`.
