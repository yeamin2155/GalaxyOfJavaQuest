package GalaxyOfJavaQuest;

/**
 * Original entry point. With no arguments it still builds the sample crew and fuel
 * from the academic project. Pass {@code --console} to play the text menu.
 * The full game is the local web application started with {@code ./start.sh}.
 */
public class GalaxyOfJavaQuestGame {

    public static void main(String[] args) {
        if (args.length > 0 && "--console".equals(args[0])) {
            String ship = args.length > 1 ? args[1] : "Enterprise";
            GameEngine.begin(ship, System.nanoTime(), 5).playConsole();
            return;
        }

        CrewMember captain = createCrewMember("Kirk", CrewRole.CAPTAIN);
        CrewMember engineer = createCrewMember("Scotty", CrewRole.ENGINEER);
        System.out.println(captain);
        System.out.println(engineer);

        Resource fuel = createResource("Starship Fuel", ResourceType.FUEL, 100, 50.0);
        System.out.println(fuel);
        System.out.println("Launch the playable game with ./start.sh");
    }

    private static CrewMember createCrewMember(String name, CrewRole role) {
        return new CrewMember(name, role);
    }

    private static Resource createResource(String name, ResourceType type, int quantity, double value) {
        return new Resource(name, type, quantity, value);
    }
}
