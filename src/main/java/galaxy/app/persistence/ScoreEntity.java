package galaxy.app.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "leaderboard")
public class ScoreEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long playerId;

    @Column(nullable = false, length = 40)
    private String playerName;

    @Column(nullable = false, length = 40)
    private String shipName;

    private int score;
    private int planetsExplored;
    private int successes;

    @Column(nullable = false, length = 16)
    private String mode;

    @Column(nullable = false)
    private Instant finishedAt = Instant.now();

    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public String getShipName() {
        return shipName;
    }

    public void setShipName(String shipName) {
        this.shipName = shipName;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getPlanetsExplored() {
        return planetsExplored;
    }

    public void setPlanetsExplored(int planetsExplored) {
        this.planetsExplored = planetsExplored;
    }

    public int getSuccesses() {
        return successes;
    }

    public void setSuccesses (int successes) {
        this.successes = successes;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }
}
