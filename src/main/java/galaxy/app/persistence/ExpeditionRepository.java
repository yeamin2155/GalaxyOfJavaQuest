package galaxy.app.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpeditionRepository extends JpaRepository<ExpeditionEntity, Long> {
    Optional<ExpeditionEntity> findFirstByPlayerIdAndStatusOrderByUpdatedAtDesc(Long playerId, String status);

    List<ExpeditionEntity> findByPlayerId(Long playerId);

    void deleteByPlayerId(Long playerId);
}
