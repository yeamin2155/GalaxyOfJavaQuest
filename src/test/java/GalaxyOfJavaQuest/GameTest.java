package GalaxyOfJavaQuest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class GameTest {

    @Test
    public void testCrewMemberCreation() {
        CrewMember captain = new CrewMember("Kirk", CrewRole.CAPTAIN);
        assertEquals("Kirk", captain.getName());
        assertEquals(CrewRole.CAPTAIN, captain.getRole());
    }

    @Test
    public void testAlienCreation() {
        Alien alien = new Alien("Zorg", AlienType.HUMANOID, true, "Nebula-5");
        assertEquals("Zorg", alien.getName());
        assertEquals(AlienType.HUMANOID, alien.getType());
        assertTrue(alien.isHostile());
        assertEquals("Nebula-5", alien.getHomeWorld());
    }

    @Test
    public void testResourceCreation() {
        Resource fuel = new Resource("Starship Fuel", ResourceType.FUEL, 100, 50.0);
        assertEquals("Starship Fuel", fuel.getName());
        assertEquals(ResourceType.FUEL, fuel.getType());
        assertEquals(100, fuel.getQuantity());
        assertEquals(50.0, fuel.getValue());
    }

    @Test
    public void testStarshipCreationAndCargo() {
        Starship voyager = new Starship("Voyager");
        voyager.addResource(ResourceType.FUEL, 50);
        voyager.addResource(ResourceType.MINERALS, 20);
        assertEquals(50, voyager.getResourceQuantity(ResourceType.FUEL));
        assertEquals(20, voyager.getResourceQuantity(ResourceType.MINERALS));
        assertThrows(IllegalStateException.class, () -> voyager.addResource(ResourceType.FUEL, 500));
    }

    @Test
    public void testCrewMemberSpecialAction() {
        CrewMember engineer = new CrewMember("Scotty", CrewRole.ENGINEER);
        boolean repaired = false;
        for (int attempt = 0; attempt < 40; attempt++) {
            repaired = engineer.performSpecialAction(engineer) || repaired;
        }
        assertTrue(repaired);
    }

    @Test
    public void testAlienNegotiation() {
        Alien hostile = new Alien("Kazon", AlienType.ROBOTIC, true, "Delta Quadrant");
        CrewMember diplomat = new CrewMember("Spock", CrewRole.SCIENTIST);
        assertFalse(hostile.negotiate(diplomat));

        boolean peacefulSuccess = false;
        for (int attempt = 0; attempt < 40; attempt++) {
            Alien peaceful = new Alien("Zara", AlienType.HUMANOID, false, "Mars");
            peacefulSuccess = peaceful.negotiate(diplomat) || peacefulSuccess;
        }
        assertTrue(peacefulSuccess);
    }

    @Test
    public void testAlienCombat() {
        Alien peaceful = new Alien("Zara", AlienType.HUMANOID, false, "Mars");
        CrewMember security = new CrewMember("Tuvok", CrewRole.SECURITY_OFFICER);
        assertFalse(peaceful.fight(security));

        Alien hostile = new Alien("Kazon", AlienType.ROBOTIC, true, "Delta Quadrant");
        boolean either = false;
        for (int attempt = 0; attempt < 30; attempt++) {
            either = hostile.fight(security) || either;
        }
        assertTrue(either);
    }

    @Test
    public void testStarshipFuel() {
        Starship voyager = new Starship("Voyager");
        voyager.consumeFuel(30);
        assertEquals(70, voyager.getFuelLevel());
        voyager.refuel(50);
        assertEquals(120, voyager.getFuelLevel());
        voyager.refuel(100);
        assertEquals(200, voyager.getFuelLevel());
    }

    @Test
    public void collectsAResourceObjectAndDismissesByIndex() {
        Starship ship = new Starship("Surveyor", 80, 100);
        ship.addResource(new Resource("Crystal Formation", ResourceType.MINERALS, 12, 40));
        assertEquals(12, ship.getResourceQuantity(ResourceType.MINERALS));
        ship.addCrewMember(new CrewMember("Kirk", CrewRole.CAPTAIN));
        ship.removeCrewMemberAt(0);
        assertTrue(ship.getCrew().isEmpty());
    }
}
