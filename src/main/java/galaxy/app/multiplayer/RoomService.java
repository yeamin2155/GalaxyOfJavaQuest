package galaxy.app.multiplayer;

import GalaxyOfJavaQuest.ActionResult;
import GalaxyOfJavaQuest.GameEngine;
import GalaxyOfJavaQuest.SavedExpedition;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import galaxy.app.api.ApiModels.ActRequest;
import galaxy.app.api.ApiModels.GameView;
import galaxy.app.api.ApiModels.RoomResponse;
import galaxy.app.api.ApiModels.RoomView;
import galaxy.app.api.ApiModels.SeatView;
import galaxy.app.persistence.PlayerEntity;
import galaxy.app.persistence.PlayerRepository;
import galaxy.app.persistence.RoomEntity;
import galaxy.app.persistence.RoomRepository;
import galaxy.app.persistence.SeatEntity;
import galaxy.app.persistence.SeatRepository;
import galaxy.app.session.ExpeditionService;
import galaxy.app.session.ScoreBook;
import galaxy.app.session.StateMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomService {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final RoomRepository rooms;
    private final SeatRepository seats;
    private final PlayerRepository players;
    private final ExpeditionService expeditions;
    private final ScoreBook scoreBook;
    private final ObjectMapper mapper;
    private final Random random = new Random();
    private final ConcurrentHashMap<Long, GameEngine> engines = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();
    private final List<Consumer<String>> listeners = new CopyOnWriteArrayList<>();

    public RoomService(
            RoomRepository rooms,
            SeatRepository seats,
            PlayerRepository players,
            ExpeditionService expeditions,
            ScoreBook scoreBook,
            ObjectMapper mapper
    ) {
        this.rooms = rooms;
        this.seats = seats;
        this.players = players;
        this.expeditions = expeditions;
        this.scoreBook = scoreBook;
        this.mapper = mapper;
    }

    public void onChange(Consumer<String> listener) {
        listeners.add(listener);
    }

    @Transactional
    public RoomResponse create(long playerId, String shipName) {
        PlayerEntity player = requirePlayer(playerId);
        String ship = cleanShip(shipName);
        RoomEntity room = new RoomEntity();
        room.setCode(newCode());
        room.setSeed(random.nextLong());
        room.setStatus("LOBBY");
        room.setUpdatedAt(Instant.now());
        rooms.save(room);
        saveSeat(room.getCode(), player, ship, true);
        changed(room.getCode());
        return new RoomResponse(true, "Room " + room.getCode() + " is open.", view(room.getCode()));
    }

    @Transactional
    public RoomResponse join(String code, long playerId, String shipName) {
        String roomCode = normalize(code);
        synchronized (lock(roomCode)) {
            RoomEntity room = requireRoom(roomCode);
            if (!"LOBBY".equals(room.getStatus())) {
                throw new IllegalArgumentException("That room has already launched.");
            }
            if (seats.findByRoomCodeAndPlayerId(roomCode, playerId).isPresent()) {
                throw new IllegalArgumentException("You are already in this room.");
            }
            if (seats.countByRoomCode(roomCode) >= 4) {
                throw new IllegalArgumentException("This room is full.");
            }
            saveSeat (roomCode, requirePlayer(playerId), cleanShip(shipName), false);
            touch(room);
            changed(roomCode);
            return new RoomResponse(true, "Joined room " + roomCode + ".", view(roomCode));
        }
    }

    @Transactional
    public RoomResponse ready(String code, long playerId, boolean ready) {
        String roomCode = normalize(code);
        synchronized (lock(roomCode)) {
            RoomEntity room = requireRoom(roomCode);
            if (!"LOBBY".equals(room.getStatus())) {
                throw new IllegalArgumentException("The crew is already underway.");
            }
            SeatEntity seat = seat(roomCode, playerId);
            seat.setReady(ready);
            seats.save(seat);
            touch(room);
            changed(roomCode);
            return new RoomResponse(true, ready ? "Ready." : "Standing by.", view(roomCode));
        }
    }

    @Transactional
    public RoomResponse start(String code, long playerId) {
        String roomCode = normalize(code);
        synchronized (lock(roomCode)) {
            RoomEntity room = requireRoom(roomCode);
            SeatEntity host = seat(roomCode, playerId);
            if (!host.isHost()) {
                throw new IllegalArgumentException("Only the host can launch.");
            }
            List<SeatEntity> roster = seats.findByRoomCodeOrderByIdAsc(roomCode);
            long readyCount = roster.stream().filter(SeatEntity::isReady).count();
            if (readyCount < 2) {
                throw new IllegalArgumentException("Two ready commanders are required.");
            }
            for (SeatEntity seat : roster) {
                if (!seat.isReady()) {
                    continue;
                }
                GameEngine engine = GameEngine.begin(seat.getShipName(), room.getSeed(), 5);
                engines.put(seat.getId(), engine);
                seat.setStateJson(write(engine.export()));
                seats.save(seat);
            }
            room.setStatus("LIVE");
            touch(room);
            changed(roomCode);
            return new RoomResponse(true, "The sector is open. Same stars for every ship.", view(roomCode));
        }
    }

    @Transactional
    public RoomResponse act(String code, long playerId, ActRequest request) {
        String roomCode = normalize(code);
        synchronized (lock(roomCode)) {
            RoomEntity room = requireRoom(roomCode);
            if (!"LIVE".equals(room.getStatus())) {
                throw new IllegalArgumentException("The room is not in flight.");
            }
            SeatEntity seat = seat(roomCode, playerId);
            if (seat.getStateJson() == null) {
                throw new IllegalArgumentException("You were not ready at launch.");
            }
            GameEngine engine = engineFor(seat, room.getSeed());
            ActionResult result;
            SavedExpedition saved;
            synchronized (engine) {
                result = expeditions.apply(engine, request);
                saved = engine.export();
            }
            seat.setStateJson(write(saved));
            seats.save(seat);
            touch(room);
            changed(roomCode);
            return new RoomResponse(result.ok(), result.message(), view(roomCode));
        }
    }

    @Transactional
    public RoomResponse finish(String code, long playerId) {
        String roomCode = normalize(code);
        synchronized (lock(roomCode)) {
            RoomEntity room = requireRoom(roomCode);
            SeatEntity seat = seat(roomCode, playerId);
            if (seat.getStateJson() == null) {
                throw new IllegalArgumentException("This ship never launched.");
            }
            if (!seat.isFiled()) {
                SavedExpedition saved = expeditions.read(seat.getStateJson());
                scoreBook.file(requirePlayer(playerId), saved, "MULTI");
                seat.setFiled(true);
                seats.save(seat);
            }
            boolean allFiled = seats.findByRoomCodeOrderByIdAsc(roomCode).stream()
                    .filter(candidate -> candidate.getStateJson() != null)
                    .allMatch(SeatEntity::isFiled);
            if (allFiled) {
                room.setStatus("DONE");
            }
            touch(room);
            changed(roomCode);
            return new RoomResponse(true, "Score filed.", view(roomCode));
        }
    }

    @Transactional(readOnly = true)
    public RoomView view(String code) {
        String roomCode = normalize(code);
        RoomEntity room = requireRoom(roomCode);
        List<SeatView> seatViews = new ArrayList<>();
        for (SeatEntity seat : seats.findByRoomCodeOrderByIdAsc(roomCode)) {
            PlayerEntity player = requirePlayer(seat.getPlayerId());
            GameView game = null;
            int score = 0;
            boolean complete = false;
            if (seat.getStateJson() != null) {
                SavedExpedition saved = expeditions.read(seat.getStateJson());
                game = StateMapper.toView(seat.getId(), seat.getPlayerId(), saved);
                score = saved.score();
                complete = game.complete();
            }
            seatViews.add(new SeatView(
                    player.getId(),
                    player.getName(),
                    seat.getShipName(),
                    player.getAvatar(),
                    seat.isReady(),
                    seat.isHost(),
                    seat.isFiled(),
                    score,
                    complete,
                    game));
        }
        return new RoomView(room.getCode(), room.getStatus(), seatViews);
    }

    private GameEngine engineFor(SeatEntity seat, long seed) {
        return engines.computeIfAbsent(seat.getId(), id -> {
            if (seat.getStateJson() == null) {
                return GameEngine.begin(seat.getShipName(), seed, 5);
            }
            return GameEngine.resume(expeditions.read(seat.getStateJson()));
        });
    }

    private void saveSeat(String roomCode, PlayerEntity player, String shipName, boolean host) {
        SeatEntity seat = new SeatEntity();
        seat.setRoomCode(roomCode);
        seat.setPlayerId(player.getId());
        seat.setShipName(shipName);
        seat.setHost(host);
        seat.setReady(host);
        seats.save(seat);
    }

    private SeatEntity seat(String roomCode, long playerId) {
        return seats.findByRoomCodeAndPlayerId(roomCode, playerId)
                .orElseThrow(() -> new NoSuchElementException("You are not in this room."));
    }

    private RoomEntity requireRoom(String code) {
        return rooms.findById(code).orElseThrow(() -> new NoSuchElementException("No room " + code + "."));
    }

    private PlayerEntity requirePlayer(long id) {
        return players.findById(id).orElseThrow(() -> new NoSuchElementException("No commander with that id."));
    }

    private void touch(RoomEntity room) {
        room.setUpdatedAt(Instant.now());
        rooms.save(room);
    }

    private String newCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder code = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            if (!rooms.existsById(code.toString())) {
                return code.toString();
            }
        }
        throw new IllegalStateException("Could not open a room code. Try again.");
    }

    private String normalize(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Enter a room code.");
        }
        return code.trim().toUpperCase();
    }

    private String cleanShip(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Give the starship a name.");
        }
        String cleaned = name.trim();
        if (cleaned.length() > 40) {
            throw new IllegalArgumentException("Use a shorter ship name.");
        }
        return cleaned;
    }

    private String write(SavedExpedition saved) {
        try {
            return mapper.writeValueAsString(saved);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not store the ship.");
        }
    }

    private Object lock(String code) {
        return locks.computeIfAbsent(code, key -> new Object());
    }

    private void changed(String code) {
        for (Consumer<String> listener : listeners) {
            listener.accept(code);
        }
    }
}
