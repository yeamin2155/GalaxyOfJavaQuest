package galaxy.app.session;

import GalaxyOfJavaQuest.GameEngine;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

@Component
public class ExpeditionRegistry {
    private final ConcurrentHashMap<Long, GameEngine> live = new ConcurrentHashMap<>();

    public GameEngine getOrLoad(long id, Supplier<GameEngine> loader) {
        return live.computeIfAbsent(id, key -> loader.get());
    }

    public void drop(long id) {
        live.remove(id);
    }

    public void evictAll() {
        live.clear();
    }
}
