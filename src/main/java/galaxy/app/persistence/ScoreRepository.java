package galaxy.app.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreRepository extends JpaRepository<ScoreEntity, Long> {
    List<ScoreEntity> findTop20ByOrderByScoreDescFinishedAtAsc();

    void deleteByPlayerId(Long playerId);
}
