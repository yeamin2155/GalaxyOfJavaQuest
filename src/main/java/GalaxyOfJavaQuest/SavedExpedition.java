package GalaxyOfJavaQuest;

import java.util.List;
import java.util.Map;

/**
 * Plain snapshot of a {@link GameEngine} so an expedition can be stored and restored
 * without turning the original game objects into database entities.
 */
public record SavedExpedition(
        int version,
        long seed,
        String shipName,
        int fuel,
        int maxFuel,
        int maxCargo,
        Map<String, Integer> cargo,
        List<SavedCrew> crew,
        List<SavedPlanet> planets,
        Integer currentPlanet,
        int score,
        int successes,
        int failures,
        int negotiateWins,
        int tradeWins,
        int fightWins,
        boolean completionBonusAwarded,
        List<String> resolved,
        List<Integer> specialAwarded,
        List<String> log
) {
    public static final int CURRENT_VERSION = 1;

    public record SavedCrew(String name, String role) {
    }

    public record SavedPlanet(
            String name,
            String type,
            boolean explored,
            List<SavedResource> resources,
            List<SavedAlien> aliens
    ) {
    }

    public record SavedResource(String name, String type, int quantity, double value) {
    }

    public record SavedAlien(String name, String type, boolean hostile, String homeWorld) {
    }
}
