package galaxy.app.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<SeatEntity, Long> {
    List<SeatEntity> findByRoomCodeOrderByIdAsc(String roomCode);

    Optional<SeatEntity> findByRoomCodeAndPlayerId(String roomCode, Long playerId);

    long countByRoomCode(String roomCode);

    void deleteByPlayerId(Long playerId);
}
