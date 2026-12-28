package GalaxyOfJavaQuest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GameEngineTest {

    @Test
    void sameSeedBuildsTheSameSector() {
        SavedExpedition left = GameEngine.begin("A", 42L, 5).export();
        SavedExpedition right = GameEngine.begin("B", 42L, 5).export();
        assertEquals(left.planets(), right.planets());
    }

    @Test
    void refusesTravelWithoutFuel() {
        GameEngine engine = GameEngine.begin("A", 7L, 3);
        engine.getPlayerShip().consumeFuel(engine.getPlayerShip().getFuelLevel());
        ActionResult result = engine.explore(0);
        assertFalse(result.ok());
        assertEquals(0, engine.exploredCount());
    }

    @Test
    void roundTripKeepsTheExpedition() {
        GameEngine engine = GameEngine.begin("Endeavour", 9L, 4);
        assertTrue(engine.recruit("Spock", CrewRole.SCIENTIST).ok());
        assertTrue(engine.explore(0).ok());
        SavedExpedition saved = engine.export();
        assertEquals(saved, GameEngine.resume(saved).export());
        assertEquals(1, GameEngine.resume(saved).exploredCount());
        assertEquals(100, GameEngine.resume(saved).getScore());
    }
}
