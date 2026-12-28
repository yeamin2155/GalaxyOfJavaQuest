package galaxy.app.session;

import GalaxyOfJavaQuest.SavedExpedition;
import galaxy.app.persistence.PlayerEntity;
import galaxy.app.persistence.PlayerRepository;
import galaxy.app.persistence.ScoreEntity;
import galaxy.app.persistence.ScoreRepository;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScoreBook {
    private final ScoreRepository scores;
    private final PlayerRepository players;

    public ScoreBook(ScoreRepository scores, PlayerRepository players) {
        this.scores = scores;
        this.players = players;
    }

    @Transactional
    public void file(PlayerEntity player, SavedExpedition saved, String mode) {
        ScoreEntity row = new ScoreEntity();
        row.setPlayerId(player.getId());
        row.setPlayerName(player.getName());
        row.setShipName(saved.shipName());
        row.setScore(saved.score());
        int explored = 0;
        if (saved.planets() != null) {
            for (SavedExpedition.SavedPlanet planet : saved.planets()) {
                if (planet.explored()) {
                    explored++;
                }
            }
        }
        row.setPlanetsExplored(explored);
        row.setSuccesses(saved.successes());
        row.setMode(mode);
        row.setFinishedAt(Instant.now());
        scores.save(row);

        player.setExpeditions(player.getExpeditions() + 1);
        player.setBestScore(Math.max(player.getBestScore(), saved.score()));
        Set<String> badges = new LinkedHashSet<>();
        if (player.getAchievements() != null && !player.getAchievements().isBlank()) {
            for (String badge : player.getAchievements().split(",")) {
                if (!badge.isBlank()) {
                    badges.add(badge);
                }
            }
        }
        badges.addAll(StateMapper.achievements(saved));
        player.setAchievements(String.join(",", badges));
        players.save(player);
    }
}
