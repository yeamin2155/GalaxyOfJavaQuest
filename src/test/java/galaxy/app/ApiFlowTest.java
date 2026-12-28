package galaxy.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import galaxy.app.api.ApiModels.GameView;
import galaxy.app.api.ApiModels.PlayerView;
import galaxy.app.api.ApiModels.RoomResponse;
import galaxy.app.api.ApiModels.RoomView;
import galaxy.app.api.ApiModels.ScoreView;
import galaxy.app.api.ApiModels.TurnResponse;
import galaxy.app.session.ExpeditionRegistry;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiFlowTest {
    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate http;

    @Autowired
    ExpeditionRegistry registry;

    @Test
    void singlePlayerSurvivesRestartAndFilesAScore() {
        PlayerView player = http.postForObject("/api/players", Map.of("name", "Yeamin", "avatar", "nova"), PlayerView.class);
        TurnResponse started = http.postForObject("/api/games", Map.of("playerId", player.id(), "shipName", "Endeavour"), TurnResponse.class);
        long gameId = started.game().expeditionId();

        TurnResponse recruited = http.postForObject("/api/games/" + gameId + "/act",
                Map.of("type", "recruit", "name", "Spock", "role", "SCIENTIST"), TurnResponse.class);
        assertTrue(recruited.ok());

        TurnResponse explored = http.postForObject("/api/games/" + gameId + "/act",
                Map.of("type", "explore", "planetIndex", 0), TurnResponse.class);
        assertTrue(explored.ok());
        assertTrue(explored.game().planets().get(0).explored());
        assertFalse(explored.game().planets().get(0).resources().isEmpty() && explored.game().planets().get(0).resourceCount() == 0);

        if (explored.game().planets().get(0).resourceCount() > 0) {
            TurnResponse collected = http.postForObject("/api/games/" + gameId + "/act",
                    Map.of("type", "collect", "resourceIndex", 0), TurnResponse.class);
            assertTrue(collected.ok());
            assertFalse(collected.game().cargo().isEmpty());
        }

        if (!explored.game().planets().get(0).aliens().isEmpty()) {
            http.postForObject("/api/games/" + gameId + "/act",
                    Map.of("type", "encounter", "planetIndex", 0, "action", 1, "crewIndex", 0), TurnResponse.class);
        }

        registry.evictAll();
        GameView restored = http.getForObject("/api/games/" + gameId, GameView.class);
        assertEquals("Endeavour", restored.shipName());
        assertEquals("Spock", restored.crew().get(0).name());
        assertTrue(restored.planets().get(0).explored());

        TurnResponse filed = http.postForObject("/api/games/" + gameId + "/finish", Map.of(), TurnResponse.class);
        assertTrue(filed.ok());
        ResponseEntity<java.util.List<ScoreView>> board = http.exchange(
                "/api/leaderboard", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});
        assertTrue(board.getBody().stream().anyMatch(row -> "Endeavour".equals(row.shipName()) && "Yeamin".equals(row.playerName())));
    }

    @Test
    void twoCommandersShareASector() {
        PlayerView host = http.postForObject("/api/players", Map.of("name", "Host", "avatar", "keel"), PlayerView.class);
        PlayerView guest = http.postForObject("/api/players", Map.of("name", "Guest", "avatar", "ion"), PlayerView.class);
        RoomResponse created = http.postForObject("/api/rooms", Map.of("playerId", host.id(), "shipName", "Keel"), RoomResponse.class);
        String code = created.room().code();
        http.postForObject("/api/rooms/" + code + "/join", Map.of("playerId", guest.id(), "shipName", "Ion"), RoomResponse.class);
        http.postForObject("/api/rooms/" + code + "/ready", Map.of("playerId", guest.id(), "ready", true), RoomResponse.class);
        RoomResponse live = http.postForObject("/api/rooms/" + code + "/start", Map.of("playerId", host.id(), "ready", true), RoomResponse.class);
        assertEquals("LIVE", live.room().status());
        assertEquals(live.room().seats().get(0).game().planets().get(0).description(),
                live.room().seats().get(1).game().planets().get(0).description());

        http.postForObject("/api/rooms/" + code + "/act",
                Map.of("playerId", host.id(), "type", "explore", "planetIndex", 0), RoomResponse.class);
        RoomView after = http.getForObject("/api/rooms/" + code, RoomView.class);
        assertTrue(after.seats().get(0).score() > after.seats().get(1).score());

        http.postForObject("/api/rooms/" + code + "/finish", Map.of("playerId", host.id()), RoomResponse.class);
        http.postForObject("/api/rooms/" + code + "/finish", Map.of("playerId", guest.id()), RoomResponse.class);
        RoomView done = http.getForObject("/api/rooms/" + code, RoomView.class);
        assertEquals("DONE", done.status());
    }
}
