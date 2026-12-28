package GalaxyOfJavaQuest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;

/**
 * Runs one expedition. The original class read every command from {@link System#in}
 * inside its constructor, so a web client could not drive it. The same actions
 * (explore, collect, recruit, dismiss, negotiate, trade, fight, status) are now
 * methods. {@link #playConsole()} still offers the text menu.
 */
public class GameEngine {
    private static final int EXPLORE_FUEL = 6;
    private static final int ENCOUNTER_FUEL = 3;

    private Starship playerShip;
    private final List<Planet> planets = new ArrayList<>();
    private Integer currentPlanet;
    private final long seed;
    private int score;
    private int successes;
    private int failures;
    private int negotiateWins;
    private int tradeWins;
    private int fightWins;
    private boolean completionBonusAwarded;
    private final Set<String> resolved = new HashSet<>();
    private final Set<Integer> specialAwarded = new HashSet<>();
    private final List<String> log = new ArrayList<>();

    private GameEngine(long seed) {
        this.seed = seed;
    }

    public static GameEngine begin(String shipName, long seed, int planetCount) {
        if (shipName == null || shipName.isBlank()) {
            throw new IllegalArgumentException("The starship needs a name.");
        }
        GameEngine engine = new GameEngine(seed);
        engine.generate(Math.max(1, planetCount));
        engine.playerShip = new Starship(shipName.trim());
        engine.note("Starship " + engine.playerShip.getName() + " leaves spacedock.");
        return engine;
    }

    public static GameEngine resume(SavedExpedition saved) {
        if (saved == null || saved.version() != SavedExpedition.CURRENT_VERSION) {
            throw new IllegalArgumentException("This saved expedition cannot be read.");
        }
        GameEngine engine = new GameEngine(saved.seed());
        List<CrewMember> crew = new ArrayList<>();
        if (saved.crew() != null) {
            for (SavedExpedition.SavedCrew member : saved.crew()) {
                crew.add(new CrewMember(member.name(), CrewRole.valueOf(member.role())));
            }
        }
        Map<ResourceType, Integer> cargo = new EnumMap<>(ResourceType.class);
        if (saved.cargo() != null) {
            saved.cargo().forEach((type, amount) -> cargo.put(ResourceType.valueOf(type), amount));
        }
        Starship ship = new Starship(saved.shipName());
        ship.restoreState(saved.fuel(), saved.maxFuel(), saved.maxCargo(), cargo, crew);
        engine.playerShip = ship;
        if (saved.planets() != null) {
            for (SavedExpedition.SavedPlanet planet : saved.planets()) {
                List<Resource> resources = new ArrayList<>();
                if (planet.resources() != null) {
                    for (SavedExpedition.SavedResource resource : planet.resources()) {
                        resources.add(new Resource(resource.name(), ResourceType.valueOf(resource.type()), resource.quantity(), resource.value()));
                    }
                }
                List<Alien> aliens = new ArrayList<>();
                if (planet.aliens() != null) {
                    for (SavedExpedition.SavedAlien alien : planet.aliens()) {
                        aliens.add(new Alien(alien.name(), AlienType.valueOf(alien.type()), alien.hostile(), alien.homeWorld()));
                    }
                }
                engine.planets.add(Planet.restore(planet.name(), PlanetType.valueOf(planet.type()), planet.explored(), resources, aliens));
            }
        }
        engine.currentPlanet = saved.currentPlanet();
        engine.score = saved.score();
        engine.successes = saved.successes();
        engine.failures = saved.failures();
        engine.negotiateWins = saved.negotiateWins();
        engine.tradeWins = saved.tradeWins();
        engine.fightWins = saved.fightWins();
        engine.completionBonusAwarded = saved.completionBonusAwarded();
        if (saved.resolved() != null) {
            engine.resolved.addAll(saved.resolved());
        }
        if (saved.specialAwarded() != null) {
            engine.specialAwarded.addAll(saved.specialAwarded());
        }
        if (saved.log() != null) {
            engine.log.addAll(saved.log());
        }
        return engine;
    }

    private void generate(int count) {
        Random random = new Random(seed);
        PlanetType[] types = PlanetType.values();
        for (int i = 0; i < count; i++) {
            PlanetType type = types[random.nextInt(types.length)];
            planets.add(new Planet("Planet-" + (i + 1), type, random));
        }
    }

    public synchronized ActionResult explore(int planetIndex) {
        Planet planet = planetAt(planetIndex);
        currentPlanet = planetIndex;
        if (planet.isExplored()) {
            return ok("Holding orbit over " + planet.getName() + ". The survey is already filed.");
        }
        if (!spendFuel(EXPLORE_FUEL)) {
            return fail("Not enough fuel to break orbit. Collect fuel or ask an engineer to repair the cells.");
        }
        planet.explore();
        score += 100;
        StringBuilder detail = new StringBuilder("Surveyed " + planet.getName() + ". +100");
        if (planet.getResources().isEmpty()) {
            detail.append(". The surface is bare.");
        } else {
            detail.append(". Resources: ");
            List<Resource> resources = planet.getResources();
            for (int i = 0; i < resources.size(); i++) {
                if (i > 0) {
                    detail.append(", ");
                }
                detail.append(resources.get(i).getName());
            }
        }
        awardCharted();
        return ok(detail.toString());
    }

    public synchronized ActionResult collect(int resourceIndex) {
        Planet planet;
        try {
            planet = selectedPlanet();
        } catch (IllegalStateException ex) {
            return fail("Choose a planet and survey it first.");
        }
        if (!planet.isExplored()) {
            return fail("Survey the planet before the crew leaves the ship.");
        }
        Resource resource = planet.takeResource(resourceIndex);
        if (resource == null) {
            return fail("That deposit is gone.");
        }
        try {
            playerShip.addResource(resource);
        } catch (IllegalStateException ex) {
            planet.insertResource(resourceIndex, resource);
            return fail("The hold is full. " + ex.getMessage());
        }
        if (resource.getType() == ResourceType.FUEL) {
            playerShip.refuel(Math.min(resource.getQuantity(), 40));
        }
        int gained = (int) Math.round(resource.getValue());
        score += gained;
        return ok("Stowed " + resource.getName() + " (" + resource.getQuantity() + " " + resource.getType() + "). +" + gained);
    }

    public synchronized ActionResult recruit(String name, CrewRole role) {
        if (name == null || name.isBlank()) {
            return fail("A crew member needs a name.");
        }
        if (role == null) {
            return fail("Choose a role.");
        }
        String cleaned = name.trim();
        if (cleaned.length() > 40) {
            return fail("That name is too long for the ship's log.");
        }
        try {
            playerShip.addCrewMember(new CrewMember(cleaned, role));
        } catch (IllegalStateException ex) {
            return fail(ex.getMessage());
        }
        return ok(cleaned + " comes aboard as " + role + ".");
    }

    public synchronized ActionResult dismiss(int crewIndex) {
        try {
            CrewMember member = playerShip.getCrew().get(crewIndex);
            playerShip.removeCrewMemberAt(crewIndex);
            Set<Integer> shifted = new HashSet<>();
            for (Integer awarded : specialAwarded) {
                if (awarded < crewIndex) {
                    shifted.add(awarded);
                } else if (awarded > crewIndex) {
                    shifted.add(awarded - 1);
                }
            }
            specialAwarded.clear();
            specialAwarded.addAll(shifted);
            return ok(member.getName() + " has left the ship.");
        } catch (IndexOutOfBoundsException | IllegalArgumentException ex) {
            return fail("No crew member in that bunk.");
        }
    }

    public synchronized ActionResult encounter(int alienIndex, int action, int crewIndex) {
        Planet planet;
        try {
            planet = selectedPlanet();
        } catch (IllegalStateException ex) {
            return fail("Choose a planet and survey it first.");
        }
        if (!planet.isExplored()) {
            return fail("Survey the planet before making contact.");
        }
        List<Alien> aliens = planet.getInhabitants();
        if (alienIndex < 0 || alienIndex >= aliens.size()) {
            return fail("No alien on that channel.");
        }
        List<CrewMember> crew = playerShip.getCrew();
        if (crew.isEmpty()) {
            return fail("You need crew aboard before anyone leaves the airlock.");
        }
        if (crewIndex < 0 || crewIndex >= crew.size()) {
            return fail("Pick a crew member to lead the contact.");
        }
        if (action < 1 || action > 3) {
            return fail("Choose negotiate, trade, or fight.");
        }
        String key = currentPlanet + ":" + alienIndex + ":" + action;
        if (resolved.contains(key)) {
            return fail("That contact is already settled.");
        }
        if (!spendFuel(ENCOUNTER_FUEL)) {
            return fail("Not enough fuel to send a team down.");
        }
        Alien alien = aliens.get(alienIndex);
        CrewMember leader = crew.get(crewIndex);
        boolean success;
        String verb;
        int points;
        switch (action) {
            case 1 -> {
                success = alien.negotiate(leader);
                verb = "Negotiation";
                points = 140;
            }
            case 2 -> {
                success = alien.trade(offeredCargo());
                verb = "Trade";
                points = 120;
            }
            case 3 -> {
                success = alien.fight(leader);
                verb = "Combat";
                points = 180;
            }
            default -> throw new IllegalStateException("Unknown action");
        }
        if (!success) {
            failures++;
            if (action == 3) {
                spendFuel(8);
            }
            return fail(verb + " with " + alien.getName() + " failed. " + leader.getName() + " brings the team back.");
        }
        resolved.add(key);
        successes++;
        if (action == 1) {
            negotiateWins++;
        } else if (action == 2) {
            tradeWins++;
            settleTrade();
        } else {
            fightWins++;
        }
        score += points;
        return ok(verb + " with " + alien.getName() + " succeeded. +" + points);
    }

    public synchronized ActionResult special(int crewIndex) {
        List<CrewMember> crew = playerShip.getCrew();
        if (crewIndex < 0 || crewIndex >= crew.size()) {
            return fail("That bunk is empty.");
        }
        CrewMember member = crew.get(crewIndex);
        boolean success = member.performSpecialAction(member);
        if (!success) {
            failures++;
            return fail(member.getName() + " could not complete the " + member.getRole() + " action.");
        }
        successes++;
        String effect = switch (member.getRole()) {
            case CAPTAIN -> "The next report will carry the captain's authority.";
            case ENGINEER -> {
                playerShip.refuel(25);
                yield "Power cells recovered. Fuel is now " + playerShip.getFuelLevel() + ".";
            }
            case SCIENTIST -> "Sensors finish a full reading of the current sector.";
            case SECURITY_OFFICER -> "The security team is ready if the next contact turns violent.";
        };
        if (specialAwarded.add(crewIndex)) {
            score += 40;
            return ok(member.getName() + " succeeds. " + effect + " +40");
        }
        return ok(member.getName() + " succeeds. " + effect);
    }

    private void settleTrade() {
        Map<ResourceType, Integer> cargo = playerShip.getCargo();
        for (Map.Entry<ResourceType, Integer> entry : cargo.entrySet()) {
            if (entry.getValue() > 0 && entry.getKey() != ResourceType.RARE_ARTIFACT) {
                int given = Math.min(5, entry.getValue());
                playerShip.removeResource(entry.getKey(), given);
                try {
                    playerShip.addResource(ResourceType.RARE_ARTIFACT, 4);
                } catch (IllegalStateException ex) {
                    playerShip.addResource(entry.getKey(), given);
                    note("The hold could not take the artifact, so the trade goods stayed aboard.");
                }
                return;
            }
        }
        try {
            playerShip.addResource(ResourceType.FOOD, 8);
        } catch (IllegalStateException ex) {
            note("The visitors offered provisions, but the hold was full.");
        }
    }

    private Resource offeredCargo() {
        for (Map.Entry<ResourceType, Integer> entry : playerShip.getCargo().entrySet()) {
            if (entry.getValue() > 0) {
                return new Resource(entry.getKey().getDescription(), entry.getKey(), Math.min(5, entry.getValue()), 10);
            }
        }
        return null;
    }

    private boolean spendFuel(int amount) {
        try {
            playerShip.consumeFuel(amount);
            return true;
        } catch (IllegalStateException ex) {
            return false;
        }
    }

    private void awardCharted() {
        if (completionBonusAwarded || planets.isEmpty()) {
            return;
        }
        for (Planet planet : planets) {
            if (!planet.isExplored()) {
                return;
            }
        }
        completionBonusAwarded = true;
        score += 400;
        note("Every world in this sector is charted. +400");
    }

    private Planet selectedPlanet() {
        if (currentPlanet == null) {
            throw new IllegalStateException("No planet selected");
        }
        return planetAt(currentPlanet);
    }

    private Planet planetAt(int index) {
        if (index < 0 || index >= planets.size()) {
            throw new IllegalArgumentException("No planet at that position.");
        }
        return planets.get(index);
    }

    private ActionResult ok(String message) {
        note(message);
        return new ActionResult(true, message);
    }

    private ActionResult fail(String message) {
        note(message);
        return new ActionResult(false, message);
    }

    private void note(String message) {
        log.add(message);
        if (log.size() > 40) {
            log.remove(0);
        }
    }

    public synchronized SavedExpedition export() {
        Map<String, Integer> cargo = new LinkedHashMap<>();
        playerShip.getCargo().forEach((type, amount) -> cargo.put(type.name(), amount));
        List<SavedExpedition.SavedCrew> crew = new ArrayList<>();
        for (CrewMember member : playerShip.getCrew()) {
            crew.add(new SavedExpedition.SavedCrew(member.getName(), member.getRole().name()));
        }
        List<SavedExpedition.SavedPlanet> savedPlanets = new ArrayList<>();
        for (Planet planet : planets) {
            List<SavedExpedition.SavedResource> resources = new ArrayList<>();
            for (Resource resource : planet.getResources()) {
                resources.add(new SavedExpedition.SavedResource(resource.getName(), resource.getType().name(), resource.getQuantity(), resource.getValue()));
            }
            List<SavedExpedition.SavedAlien> aliens = new ArrayList<>();
            for (Alien alien : planet.getInhabitants()) {
                aliens.add(new SavedExpedition.SavedAlien(alien.getName(), alien.getType().name(), alien.isHostile(), alien.getHomeWorld()));
            }
            savedPlanets.add(new SavedExpedition.SavedPlanet(planet.getName(), planet.getType().name(), planet.isExplored(), resources, aliens));
        }
        return new SavedExpedition(
                SavedExpedition.CURRENT_VERSION,
                seed,
                playerShip.getName(),
                playerShip.getFuelLevel(),
                playerShip.getMaxFuelCapacity(),
                playerShip.getMaxCargoCapacity(),
                cargo,
                crew,
                savedPlanets,
                currentPlanet,
                score,
                successes,
                failures,
                negotiateWins,
                tradeWins,
                fightWins,
                completionBonusAwarded,
                sortedResolved(),
                sortedSpecials(),
                new ArrayList<>(log)
        );
    }

    private List<String> sortedResolved() {
        List<String> values = new ArrayList<>(resolved);
        Collections.sort(values);
        return values;
    }

    private List<Integer> sortedSpecials() {
        List<Integer> values = new ArrayList<>(specialAwarded);
        Collections.sort(values);
        return values;
    }

    public void playConsole() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("\n=== Galaxy of JavaQuest ===");
        System.out.println(playerShip);
        boolean running = true;
        while (running) {
            System.out.println("\n1 Explore  2 Collect  3 Recruit  4 Dismiss  5 Encounter  6 Special  7 Status  8 Exit");
            System.out.print("> ");
            String line = scanner.nextLine().trim();
            ActionResult result = switch (line) {
                case "1" -> explore(readIndex(scanner, "Planet number: ", planets.size()));
                case "2" -> collect(readIndex(scanner, "Resource number: ", 20));
                case "3" -> recruit(readLine(scanner, "Name: "), readRole(scanner));
                case "4" -> dismiss(readIndex(scanner, "Crew number: ", 4));
                case "5" -> encounter(
                        readIndex(scanner, "Alien number: ", 4),
                        readInt(scanner, "1 negotiate, 2 trade, 3 fight: ", 1, 3),
                        readIndex(scanner, "Crew number: ", 4));
                case "6" -> special(readIndex(scanner, "Crew number: ", 4));
                case "7" -> {
                    System.out.println(playerShip);
                    playerShip.getCrew().forEach(member -> System.out.println("- " + member));
                    yield new ActionResult(true, "Score: " + score);
                }
                case "8" -> {
                    running = false;
                    yield new ActionResult(true, "The ship stands down.");
                }
                default -> new ActionResult(false, "Enter a number from 1 to 8.");
            };
            System.out.println(result.message());
        }
    }

    private static int readIndex(Scanner scanner, String prompt, int size) {
        return readInt(scanner, prompt, 1, Math.max(1, size)) - 1;
    }

    private static int readInt(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int value = Integer.parseInt(scanner.nextLine().trim());
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // ask again
            }
            System.out.println("Enter a number from " + min + " to " + max + ".");
        }
    }

    private static String readLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    private static CrewRole readRole(Scanner scanner) {
        CrewRole[] roles = CrewRole.values();
        for (int i = 0; i < roles.length; i++) {
            System.out.println((i + 1) + " " + roles[i]);
        }
        return roles[readInt(scanner, "Role: ", 1, roles.length) - 1];
    }

    public Starship getPlayerShip() {
        return playerShip;
    }

    public List<Planet> getPlanets() {
        return List.copyOf(planets);
    }

    public int getScore() {
        return score;
    }

    public long getSeed() {
        return seed;
    }

    public int exploredCount() {
        int count = 0;
        for (Planet planet : planets) {
            if (planet.isExplored()) {
                count++;
            }
        }
        return count;
    }

    public boolean isComplete() {
        return !planets.isEmpty() && exploredCount() == planets.size();
    }
}
