package galaxy.app.session;

import GalaxyOfJavaQuest.ActionResult;
import GalaxyOfJavaQuest.CrewRole;
import GalaxyOfJavaQuest.GameEngine;
import GalaxyOfJavaQuest.SavedExpedition;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import galaxy.app.api.ApiModels.ActRequest;
import galaxy.app.api.ApiModels.GameView;
import galaxy.app.api.ApiModels.PlayerRequest;
import galaxy.app.api.ApiModels.PlayerView;
import galaxy.app.api.ApiModels.ScoreView;
import galaxy.app.api.ApiModels.TurnResponse;
import galaxy.app.persistence.ExpeditionEntity;
import galaxy.app.persistence.ExpeditionRepository;
import galaxy.app.persistence.PlayerEntity;
import galaxy.app.persistence.PlayerRepository;
import galaxy.app.persistence.ScoreRepository;
import galaxy.app.persistence.SeatRepository;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExpeditionService {
    private static final Set<String> AVATARS = Set.of("nova", "keel", "ion", "rust", "moss", "quartz");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ISO_INSTANT;

    private final PlayerRepository players;
    private final ExpeditionRepository expeditions;
    private final ScoreRepository scores;
    private final SeatRepository seats;
    private final ExpeditionRegistry registry;
    private final ScoreBook scoreBook;
    private final ObjectMapper mapper;
    private final Random random = new Random();

    public ExpeditionService(
            PlayerRepository players,
            ExpeditionRepository expeditions,
            ScoreRepository scores,
            SeatRepository seats,
            ExpeditionRegistry registry,
            ScoreBook scoreBook,
            ObjectMapper mapper
    ) {
        this.players = players;
        this.expeditions = expeditions;
        this.scores = scores;
        this.seats = seats;
        this.registry = registry;
        this.scoreBook = scoreBook;
        this.mapper = mapper;
    }

    @Transactional
    public PlayerView createPlayer(PlayerRequest request) {
        String name = cleanName(request == null ? null : request.name());
        String avatar = request == null ? "" : String.valueOf(request.avatar());
        if (!AVATARS.contains(avatar)) {
            avatar = "nova";
        }
        PlayerEntity player = new PlayerEntity();
        player.setName(name);
        player.setAvatar(avatar);
        players.save(player);
        return toPlayer(player);
    }

    @Transactional(readOnly = true)
    public List<PlayerView> listPlayers() {
        return players.findAllByOrderByCreatedAtDesc().stream().map(this::toPlayer).toList();
    }

    @Transactional(readOnly = true)
    public PlayerView player(long id) {
        return toPlayer(requirePlayer(id));
    }

    @Transactional
    public TurnResponse start(long playerId, String shipName) {
        PlayerEntity player = requirePlayer(playerId);
        String ship = cleanShip(shipName);
        GameEngine engine = GameEngine.begin(ship, random.nextLong(), 5);
        ExpeditionEntity row = new ExpeditionEntity();
        row.setPlayerId(player.getId());
        row.setShipName(ship);
        row.setSeed(engine.getSeed());
        row.setStatus("ACTIVE");
        row.setScore(engine.getScore());
        row.setUpdatedAt(Instant.now());
        row.setStateJson(write(engine.export()));
        expeditions.save(row);
        registry.getOrLoad(row.getId(), () -> engine);
        return new TurnResponse(true, "Expedition launched.", view(row, engine.export()));
    }

    @Transactional
    public GameView open(long expeditionId) {
        ExpeditionEntity row = requireExpedition(expeditionId);
        GameEngine engine = engineFor(row);
        return view(row, engine.export());
    }

    @Transactional
    public GameView active(long playerId) {
        requirePlayer(playerId);
        ExpeditionEntity row = expeditions.findFirstByPlayerIdAndStatusOrderByUpdatedAtDesc(playerId, "ACTIVE")
                .orElseThrow(() -> new NoSuchElementException("No expedition is underway."));
        return view(row, engineFor(row).export());
    }

    @Transactional
    public TurnResponse act(long expeditionId, ActRequest request) {
        if (request == null || request.type() == null) {
            throw new IllegalArgumentException("Choose an action.");
        }
        ExpeditionEntity row = requireExpedition(expeditionId);
        if (!"ACTIVE".equals(row.getStatus())) {
            throw new IllegalArgumentException("This expedition is already filed.");
        }
        GameEngine engine = engineFor(row);
        ActionResult result;
        SavedExpedition saved;
        synchronized (engine) {
            result = dispatch(engine, request);
            saved = engine.export();
        }
        row.setStateJson(write(saved));
        row.setScore(saved.score());
        row.setUpdatedAt(Instant.now());
        if (engine.isComplete()) {
            file(row, saved);
        }
        expeditions.save(row);
        return new TurnResponse(result.ok(), result.message(), view(row, saved));
    }

    @Transactional
    public TurnResponse finish(long expeditionId) {
        ExpeditionEntity row = requireExpedition(expeditionId);
        GameEngine engine = engineFor(row);
        SavedExpedition saved = engine.export();
        if ("ACTIVE".equals(row.getStatus())) {
            file(row, saved);
            expeditions.save(row);
            return new TurnResponse(true, "Log filed. Score " + saved.score() + ".", view(row, saved));
        }
        return new TurnResponse(true, "This log is already filed.", view(row, saved));
    }

    @Transactional
    public void reset(long playerId) {
        PlayerEntity player = requirePlayer(playerId);
        for (ExpeditionEntity row : expeditions.findByPlayerId(playerId)) {
            registry.drop(row.getId());
        }
        expeditions.deleteByPlayerId(playerId);
        scores.deleteByPlayerId(playerId);
        seats.deleteByPlayerId(playerId);
        player.setBestScore(0);
        player.setExpeditions(0);
        player.setAchievements("");
        players.save(player);
    }

    @Transactional(readOnly = true)
    public List<ScoreView> leaderboard() {
        return scores.findTop20ByOrderByScoreDescFinishedAtAsc().stream()
                .map(row -> new ScoreView(
                        row.getPlayerName(),
                        row.getShipName(),
                        row.getScore(),
                        row.getPlanetsExplored(),
                        row.getSuccesses(),
                        row.getMode(),
                        STAMP.format(row.getFinishedAt())))
                .toList();
    }

    private void file(ExpeditionEntity row, SavedExpedition saved) {
        if (!"ACTIVE".equals(row.getStatus())) {
            return;
        }
        scoreBook.file(requirePlayer(row.getPlayerId()), saved, "SINGLE");
        row.setStatus("FILED");
        row.setScore(saved.score());
        row.setUpdatedAt(Instant.now());
    }

    public ActionResult apply(GameEngine engine, ActRequest request) {
        return dispatch(engine, request);
    }

    private ActionResult dispatch(GameEngine engine, ActRequest request) {
        String type = request.type().trim().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "explore" -> engine.explore(orZero(request.planetIndex()));
            case "collect" -> engine.collect(orZero(request.resourceIndex()));
            case "recruit" -> engine.recruit(request.name(), role(request.role()));
            case "dismiss" -> engine.dismiss(orZero(request.crewIndex()));
            case "encounter" -> engine.encounter(
                    orZero(request.planetIndex()),
                    request.action() == null ? 0 : request.action(),
                    orZero(request.crewIndex()));
            case "special" -> engine.special(orZero(request.crewIndex()));
            default -> throw new IllegalArgumentException("Unknown action.");
        };
    }

    private GameEngine engineFor(ExpeditionEntity row) {
        return registry.getOrLoad(row.getId(), () -> GameEngine.resume(read(row.getStateJson())));
    }

    private GameView view(ExpeditionEntity row, SavedExpedition saved) {
        return StateMapper.toView(row.getId(), row.getPlayerId(), saved);
    }

    private PlayerView toPlayer(PlayerEntity player) {
        List<String> badges = player.getAchievements() == null || player.getAchievements().isBlank()
                ? List.of()
                : Arrays.stream(player.getAchievements().split(",")).filter(badge -> !badge.isBlank()).toList();
        return new PlayerView(
                player.getId(),
                player.getName(),
                player.getAvatar(),
                player.getBestScore(),
                player.getExpeditions(),
                badges);
    }

    private PlayerEntity requirePlayer(long id) {
        return players.findById(id).orElseThrow(() -> new NoSuchElementException("No commander with that id."));
    }

    private ExpeditionEntity requireExpedition(long id) {
        return expeditions.findById(id).orElseThrow(() -> new NoSuchElementException("No expedition with that id."));
    }

    private String cleanName(String name) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter your name.");
        }
        String cleaned = name.trim();
        if (cleaned.length() > 40) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a shorter name.");
        }
        return cleaned;
    }

    private String cleanShip(String name) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Give the starship a name.");
        }
        String cleaned = name.trim();
        if (cleaned.length() > 40) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a shorter ship name.");
        }
        return cleaned;
    }

    private CrewRole role(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Choose a crew role.");
        }
        try {
            return CrewRole.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown crew role.");
        }
    }

    private int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String write(SavedExpedition saved) {
        try {
            return mapper.writeValueAsString(saved);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not store the expedition.");
        }
    }

    public SavedExpedition read(String json) {
        try {
            return mapper.readValue(json, SavedExpedition.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not read the saved expedition.");
        }
    }
}
