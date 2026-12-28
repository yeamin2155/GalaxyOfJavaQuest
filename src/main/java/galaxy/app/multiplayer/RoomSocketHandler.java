package galaxy.app.multiplayer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import galaxy.app.api.ApiModels.ActRequest;
import galaxy.app.api.ApiModels.RoomView;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class RoomSocketHandler extends TextWebSocketHandler {
    private final RoomService rooms;
    private final ObjectMapper mapper;
    private final Map<String, Set<WebSocketSession>> sessionsByRoom = new ConcurrentHashMap<>();
    private final Map<String, String> roomBySession = new ConcurrentHashMap<>();

    public RoomSocketHandler(RoomService rooms, ObjectMapper mapper) {
        this.rooms = rooms;
        this.mapper = mapper;
        rooms.onChange(this::broadcast);
    }

    @Override
    public void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        JsonNode node = mapper.readTree(message.getPayload());
        String type = node.path("type").asText("");
        if ("subscribe".equals(type)) {
            subscribe(session, node.path("code").asText(""));
            return;
        }
        String code = roomBySession.get(session.getId());
        if (code == null) {
            send(session, Map.of("ok", false, "message", "Subscribe to a room first."));
            return;
        }
        long playerId = node.path("playerId").asLong();
        try {
            switch (type) {
                case "ready" -> rooms.ready(code, playerId, node.path("ready").asBoolean());
                case "start" -> rooms.start(code, playerId);
                case "finish" -> rooms.finish(code, playerId);
                case "act" -> rooms.act(code, playerId, new ActRequest(
                        node.path("actionType").asText(node.path("type").asText()),
                        node.hasNonNull("planetIndex") ? node.get("planetIndex").asInt() : null,
                        node.hasNonNull("resourceIndex") ? node.get("resourceIndex").asInt() : null,
                        node.hasNonNull("crewIndex") ? node.get("crewIndex").asInt() : null,
                        node.hasNonNull("action") ? node.get("action").asInt() : null,
                        node.path("name").asText(null),
                        node.path("role").asText(null)));
                default -> send(session, Map.of("ok", false, "message", "Unknown room message."));
            }
        } catch (RuntimeException ex) {
            send(session, Map.of("ok", false, "message", ex.getMessage() == null ? "Room action failed." : ex.getMessage()));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String code = roomBySession.remove(session.getId());
        if (code != null) {
            Set<WebSocketSession> sessions = sessionsByRoom.get(code);
            if (sessions != null) {
                sessions.remove(session);
            }
        }
    }

    private void subscribe(WebSocketSession session, String code) throws IOException {
        String previous = roomBySession.put(session.getId(), code.toUpperCase());
        if (previous != null) {
            Set<WebSocketSession> old = sessionsByRoom.get(previous);
            if (old != null) {
                old.remove(session);
            }
        }
        sessionsByRoom.computeIfAbsent(code.toUpperCase(), key -> new CopyOnWriteArraySet<>()).add(session);
        send(session, rooms.view(code));
    }

    private void broadcast(String code) {
        Set<WebSocketSession> sessions = sessionsByRoom.get(code);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        try {
            RoomView view = rooms.view(code);
            String payload = mapper.writeValueAsString(view);
            for (WebSocketSession session : sessions) {
                send(session, payload);
            }
        } catch (Exception ignored) {
            // A closed socket is dropped on the next send.
        }
    }

    private void send(WebSocketSession session, Object body) throws IOException {
        if (!session.isOpen()) {
            return;
        }
        String payload = body instanceof String text ? text : mapper.writeValueAsString(body);
        synchronized (session) {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(payload));
            }
        }
    }
}
