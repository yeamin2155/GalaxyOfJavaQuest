# Galaxy of JavaQuest

A local, playable expedition game built on the original Java classes from St. Edward's University Computer Science Concepts II.

The academic project is a text-based space game: name a starship, survey planets, collect resources, hire crew, and contact aliens. It is not a quiz. This application keeps that Java model as the authority for every action and adds the missing layers around it: a Spring Boot API, an H2 database, and a galaxy chart you can fly in the browser.

## Play

From this directory:

```bash
./start.sh
```

Then open http://localhost:5173

- Backend: http://localhost:8080
- Health: http://localhost:8080/api/health
- H2 console: http://localhost:8080/h2 (JDBC URL `jdbc:h2:file:./data/galaxy`, user `sa`, empty password)

`./start.sh` checks for Java and Node, creates the local database directory, starts the backend, waits until it is healthy, and starts the interface.

Run the two processes yourself when you want the logs:

```bash
./mvnw spring-boot:run
cd frontend && npm install && npm run dev
```

The text menu is still available:

```bash
./mvnw -q -DskipTests compile exec:java -Dexec.mainClass=GalaxyOfJavaQuest.GalaxyOfJavaQuestGame -Dexec.args="--console Endeavour"
```

With no arguments, the original `main` still constructs the sample captain, engineer, and fuel and prints them.

## Tests

```bash
./mvnw test
cd frontend && npm run build
```

## What the ship can do

- Survey five generated worlds. The first visit spends 6 fuel.
- Collect the resources those worlds generated. Fuel also refills the cells.
- Recruit up to four crew. Skills still come from the original role tables.
- Negotiate, trade, or fight. Those calls go to `Alien`, which implements `Encounter`.
- Run a crew member's original special action.
- File a score. It remains after a restart.
- Open a room, join it from a second browser window, and fly the same seeded sector in separate ships.

Saved games live in `data/`. That folder is local and is not committed.
