package galaxy.app.api;

import galaxy.app.api.ApiModels.ActRequest;
import galaxy.app.api.ApiModels.GameView;
import galaxy.app.api.ApiModels.PlayerRequest;
import galaxy.app.api.ApiModels.PlayerView;
import galaxy.app.api.ApiModels.ReadyRequest;
import galaxy.app.api.ApiModels.RoomActRequest;
import galaxy.app.api.ApiModels.RoomRequest;
import galaxy.app.api.ApiModels.RoomResponse;
import galaxy.app.api.ApiModels.RoomView;
import galaxy.app.api.ApiModels.ScoreView;
import galaxy.app.api.ApiModels.StartRequest;
import galaxy.app.api.ApiModels.TurnResponse;
import galaxy.app.multiplayer.RoomService;
import galaxy.app.session.ExpeditionService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GameController {
    private final ExpeditionService expeditions;
    private final RoomService rooms;

    public GameController(ExpeditionService expeditions, RoomService rooms) {
        this.expeditions = expeditions;
        this.rooms = rooms;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @PostMapping("/api/players")
    public PlayerView createPlayer(@RequestBody PlayerRequest request) {
        return expeditions.createPlayer(request);
    }

    @GetMapping("/api/players")
    public List<PlayerView> players() {
        return expeditions.listPlayers();
    }

    @GetMapping("/api/players/{id}")
    public PlayerView player(@PathVariable long id) {
        return expeditions.player(id);
    }

    @DeleteMapping("/api/players/{id}/progress")
    public Map<String, String> reset(@PathVariable long id) {
        expeditions.reset(id);
        return Map.of("message", "Progress cleared.");
    }

    @PostMapping("/api/games")
    public TurnResponse start(@RequestBody StartRequest request) {
        return expeditions.start(request.playerId(), request.shipName());
    }

    @GetMapping("/api/games/{id}")
    public GameView game(@PathVariable long id) {
        return expeditions.open(id);
    }

    @GetMapping("/api/players/{id}/active")
    public GameView active(@PathVariable long id) {
        return expeditions.active(id);
    }

    @PostMapping("/api/games/{id}/act")
    public TurnResponse act(@PathVariable long id, @RequestBody ActRequest request) {
        return expeditions.act(id, request);
    }

    @PostMapping("/api/games/{id}/finish")
    public TurnResponse finish(@PathVariable long id) {
        return expeditions.finish(id);
    }

    @GetMapping("/api/leaderboard")
    public List<ScoreView> leaderboard() {
        return expeditions.leaderboard();
    }

    @PostMapping("/api/rooms")
    public RoomResponse createRoom(@RequestBody RoomRequest request) {
        return rooms.create(request.playerId(), request.shipName());
    }

    @PostMapping("/api/rooms/{code}/join")
    public RoomResponse join(@PathVariable String code, @RequestBody RoomRequest request) {
        return rooms.join(code, request.playerId(), request.shipName());
    }

    @PostMapping("/api/rooms/{code}/ready")
    public RoomResponse ready(@PathVariable String code, @RequestBody ReadyRequest request) {
        return rooms.ready(code, request.playerId(), request.ready());
    }

    @PostMapping("/api/rooms/{code}/start")
    public RoomResponse startRoom(@PathVariable String code, @RequestBody ReadyRequest request) {
        return rooms.start(code, request.playerId());
    }

    @PostMapping("/api/rooms/{code}/act")
    public RoomResponse actRoom(@PathVariable String code, @RequestBody RoomActRequest request) {
        return rooms.act(code, request.playerId(), new ActRequest(
                request.type(),
                request.planetIndex(),
                request.resourceIndex(),
                request.crewIndex(),
                request.action(),
                request.name(),
                request.role()));
    }

    @PostMapping("/api/rooms/{code}/finish")
    public RoomResponse finishRoom(@PathVariable String code, @RequestBody ReadyRequest request) {
        return rooms.finish(code, request.playerId());
    }

    @GetMapping("/api/rooms/{code}")
    public RoomView room(@PathVariable String code) {
        return rooms.view(code);
    }
}
