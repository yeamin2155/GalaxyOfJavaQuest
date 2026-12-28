package galaxy.app.session;

import GalaxyOfJavaQuest.AlienType;
import GalaxyOfJavaQuest.CrewRole;
import GalaxyOfJavaQuest.SavedExpedition;
import galaxy.app.api.ApiModels.AlienView;
import galaxy.app.api.ApiModels.CrewView;
import galaxy.app.api.ApiModels.GameView;
import galaxy.app.api.ApiModels.PlanetView;
import galaxy.app.api.ApiModels.ResourceView;
import java.util.ArrayList;
import java.util.List;

public final class StateMapper {
    private StateMapper() {
    }

    public static GameView toView(long expeditionId, long playerId, SavedExpedition saved) {
        List<String> cargo = new ArrayList<>();
        int cargoLoad = 0;
        if (saved.cargo() != null) {
            for (var entry : saved.cargo().entrySet()) {
                cargo.add(entry.getKey() + " × " + entry.getValue());
                cargoLoad += entry.getValue();
            }
        }
        List<CrewView> crew = new ArrayList<>();
        if (saved.crew() != null) {
            for (SavedExpedition.SavedCrew member : saved.crew()) {
                CrewRole role = CrewRole.valueOf(member.role());
                var live = new GalaxyOfJavaQuest.CrewMember(member.name(), role);
                crew.add(new CrewView(
                        member.name(),
                        role.name(),
                        role.getDescription(),
                        live.getStrength(),
                        live.getIntelligence(),
                        live.getAgility(),
                        live.getTechnicalSkill()));
            }
        }
        List<PlanetView> planets = new ArrayList<>();
        int explored = 0;
        List<SavedExpedition.SavedPlanet> savedPlanets = saved.planets() == null ? List.of() : saved.planets();
        for (int i = 0; i < savedPlanets.size(); i++) {
            SavedExpedition.SavedPlanet planet = savedPlanets.get(i);
            if (planet.explored()) {
                explored++;
            }
            List<ResourceView> resources = new ArrayList<>();
            List<AlienView> aliens = new ArrayList<>();
            int resourceCount = planet.resources() == null ? 0 : planet.resources().size();
            int alienCount = planet.aliens() == null ? 0 : planet.aliens().size();
            if (planet.explored() && planet.resources() != null) {
                for (SavedExpedition.SavedResource resource : planet.resources()) {
                    resources.add(new ResourceView(resource.name(), resource.type(), resource.quantity(), resource.value()));
                }
            }
            if (planet.explored() && planet.aliens() != null) {
                for (SavedExpedition.SavedAlien alien : planet.aliens()) {
                    AlienType type = AlienType.valueOf(alien.type());
                    aliens.add(new AlienView(
                            alien.name(),
                            type.name(),
                            type.getDescription(),
                            alien.hostile(),
                            alien.homeWorld(),
                            alien.name() + " · " + type + " · " + (alien.hostile() ? "Hostile" : "Peaceful")));
                }
            }
            String description = "Planet " + planet.name() + " - Type: " + planet.type()
                    + ", Status: " + (planet.explored() ? "Explored" : "Unexplored")
                    + ", Resources: " + resourceCount + ", Inhabitants: " + alienCount;
            planets.add(new PlanetView(
                    i,
                    planet.name(),
                    planet.type(),
                    planet.explored(),
                    description,
                    resourceCount,
                    alienCount,
                    resources,
                    aliens));
        }
        return new GameView(
                expeditionId,
                playerId,
                saved.shipName(),
                saved.fuel(),
                saved.maxFuel(),
                cargoLoad,
                saved.maxCargo(),
                saved.score(),
                !savedPlanets.isEmpty() && explored == savedPlanets.size(),
                saved.successes(),
                saved.failures(),
                explored,
                savedPlanets.size(),
                saved.currentPlanet(),
                cargo,
                crew,
                planets,
                saved.log() == null ? List.of() : saved.log(),
                achievements(saved));
    }

    public static List<String> achievements(SavedExpedition saved) {
        List<String> found = new ArrayList<>();
        long explored = saved.planets() == null ? 0 : saved.planets().stream().filter(SavedExpedition.SavedPlanet::explored).count();
        if (explored >= 1) {
            found.add("First Landing");
        }
        if (saved.planets() != null && !saved.planets().isEmpty() && explored == saved.planets().size()) {
            found.add("Cartographer");
        }
        if (saved.crew() != null && saved.crew().size() >= 4) {
            found.add("Full Complement");
        }
        int cargo = 0;
        if (saved.cargo() != null) {
            for (int amount : saved.cargo().values()) {
                cargo += amount;
            }
        }
        if (cargo >= 80) {
            found.add("Quartermaster");
        }
        if (saved.negotiateWins() > 0) {
            found.add("Diplomat");
        }
        if (saved.tradeWins() > 0) {
            found.add("Merchant");
        }
        if (saved.fightWins() > 0) {
            found.add("Defender");
        }
        if (saved.score() >= 1000) {
            found.add("Legend of the Sector");
        }
        return found;
    }
}
