# Blockers

None for launching and playing the expedition locally.

The request also described quiz screens, a question bank, and trivia categories. Those screens are not in this build. The cloned repository has no question type, no answer key, and no quiz loop to connect. Building that game would have meant ignoring `GameEngine`, `Planet`, `Alien`, and `Starship`. The expedition is what those classes do.

`AlienDisposition`, `FOOD`, and `MEDICINAL` remain unused by planet generation, as they were in the original sources.

Room membership is stored in H2, and each seat's `GameEngine` snapshot is stored on the seat. A backend restart reloads that snapshot when the room is opened again. A WebSocket subscription does not survive the restart by itself. The page polls `GET /api/rooms/{code}` every two seconds while a room code is open.
