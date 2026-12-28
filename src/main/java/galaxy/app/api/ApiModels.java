package galaxy.app.api;

import java.util.List;

public final class ApiModels {
    private ApiModels() {
    }

    public record PlayerRequest(String name, String avatar) {
    }

    public record PlayerView(
            long id,
            String name,
            String avatar,
            int bestScore,
            int expeditions,
            List<String> achievements
    ) {
    }

    public record StartRequest(long playerId, String shipName) {
    }

    public record ActRequest(
            String type,
            Integer planetIndex,
            Integer resourceIndex,
            Integer crewIndex,
            Integer action,
            String name,
            String role
    ) {
    }

    public record CrewView(
            String name,
            String role,
            String roleDescription,
            int strength,
            int intelligence,
            int agility,
            int technicalSkill
    ) {
    }

    public record ResourceView(String name, String type, int quantity, double value) {
    }

    public record AlienView(
            String name,
            String type,
            String typeDescription,
            boolean hostile,
            String homeWorld,
            String description
    ) {
    }

    public record PlanetView(
            int index,
            String name,
            String type,
            boolean explored,
            String description,
            int resourceCount,
            int inhabitantCount,
            List<ResourceView> resources,
            List<AlienView> aliens
    ) {
    }

    public record GameView(
            long expeditionId,
            long playerId,
            String shipName,
            int fuel,
            int maxFuel,
            int cargoLoad,
            int maxCargo,
            int score,
            boolean complete,
            int successes,
            int failures,
            int explored,
            int planetCount,
            Integer currentPlanet,
            List<String> cargo,
            List<CrewView> crew,
            List<PlanetView> planets,
            List<String> log,
            List<String> achievements
    ) {
    }

    public record TurnResponse(boolean ok, String message, GameView game) {
    }

    public record ScoreView(
            String playerName,
            String shipName,
            int score,
            int planetsExplored,
            int successes,
            String mode,
            String finishedAt
    ) {
    }

    public record RoomRequest(long playerId, String shipName) {
    }

    public record ReadyRequest(long playerId, boolean ready) {
    }

    public record RoomActRequest(
            long playerId,
            String type,
            Integer planetIndex,
            Integer resourceIndex,
            Integer crewIndex,
            Integer action,
            String name,
            String role
    ) {
    }

    public record SeatView(
            long playerId,
            String playerName,
            String shipName,
            String avatar,
            boolean ready,
            boolean host,
            boolean filed,
            int score,
            boolean complete,
            GameView game
    ) {
    }

    public record RoomView(String code, String status, List<SeatView> seats) {
    }

    public record RoomResponse(boolean ok, String message, RoomView room) {
    }
}
