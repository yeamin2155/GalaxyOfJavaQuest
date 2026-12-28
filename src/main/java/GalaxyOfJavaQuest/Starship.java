package GalaxyOfJavaQuest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents the starship in the Galaxy of JavaQuest game.
 */
public class Starship {
    private String name;
    private int fuelLevel;
    private int maxFuelCapacity;
    private List<CrewMember> crew;
    private Map<ResourceType, Integer> cargo;
    private int maxCargoCapacity;

    public Starship(String name) {
        this(name, 100, 500);
    }

    /**
     * Fuel is capped at {@code maxFuelCapacity}. Cargo capacity comes from the caller.
     * {@link GameEngine} originally called a constructor with this shape, but the class
     * only defined {@link #Starship(String)}.
     */
    public Starship(String name, int fuelLevel, int maxCargoCapacity) {
        this.name = name;
        this.maxFuelCapacity = 200;
        this.fuelLevel = Math.min(Math.max(fuelLevel, 0), this.maxFuelCapacity);
        this.crew = new ArrayList<>();
        this.cargo = new HashMap<>();
        this.maxCargoCapacity = maxCargoCapacity;
    }

    public void addCrewMember(CrewMember member) {
        if (crew.size() < 4) {
            crew.add(member);
        } else {
            throw new IllegalStateException("Maximum crew capacity reached");
        }
    }

    public List<CrewMember> getCrew() {
        return new ArrayList<>(crew);
    }

    public void addResource(Resource resource) {
        if (resource == null) {
            throw new IllegalArgumentException("Resource is required");
        }
        addResource(resource.getType(), resource.getQuantity());
    }

    public void removeResource(ResourceType type, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        int current = getResourceQuantity(type);
        if (current < amount) {
            throw new IllegalStateException("Not enough " + type);
        }
        int left = current - amount;
        if (left == 0) {
            cargo.remove(type);
        } else {
            cargo.put(type, left);
        }
    }

    public void removeCrewMemberAt(int index) {
        if (index < 0 || index >= crew.size()) {
            throw new IllegalArgumentException("No such crew member");
        }
        crew.remove(index);
    }

    public Map<ResourceType, Integer> getCargo() {
        return Map.copyOf(cargo);
    }

    /**
     * Rebuilds ship stores from a saved expedition. Bypasses the four-person recruit check
     * so a saved crew comes back intact.
     */
    public void restoreState(int fuel, int maxFuel, int maxCargo, Map<ResourceType, Integer> storedCargo, List<CrewMember> members) {
        this.maxFuelCapacity = maxFuel > 0 ? maxFuel : this.maxFuelCapacity;
        this.fuelLevel = Math.min(Math.max(fuel, 0), this.maxFuelCapacity);
        this.maxCargoCapacity = maxCargo;
        this.cargo = new HashMap<>();
        if (storedCargo != null) {
            this.cargo.putAll(storedCargo);
        }
        this.crew = new ArrayList<>();
        if (members != null) {
            this.crew.addAll(members);
        }
    }

    public void addResource(ResourceType type, int amount) {
        int currentAmount = cargo.getOrDefault(type, 0);
        if (getTotalCargoLoad() + amount <= maxCargoCapacity) {
            cargo.put(type, currentAmount + amount);
        } else {
            throw new IllegalStateException("Cargo capacity exceeded");
        }
    }

    public int getResourceQuantity(ResourceType type) {
        return cargo.getOrDefault(type, 0);
    }

    public int getTotalCargoLoad() {
        return cargo.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void consumeFuel(int amount) {
        if (fuelLevel - amount >= 0) {
            fuelLevel -= amount;
        } else {
            throw new IllegalStateException("Insufficient fuel");
        }
    }

    public void refuel(int amount) {
        fuelLevel = Math.min(fuelLevel + amount, maxFuelCapacity);
    }

    public void upgradeCargoCapacity(int additionalCapacity) {
        maxCargoCapacity += additionalCapacity;
    }

    public String getName() {
        return name;
    }

    public int getFuelLevel() {
        return fuelLevel;
    }

    public int getMaxFuelCapacity() {
        return maxFuelCapacity;
    }

    public int getMaxCargoCapacity() {
        return maxCargoCapacity;
    }

    @Override
    public String toString() {
        return "Starship: " + name + 
               " (Fuel: " + fuelLevel + "/" + maxFuelCapacity + 
               ", Crew: " + crew.size() + 
               ", Cargo: " + getTotalCargoLoad() + "/" + maxCargoCapacity + ")";
    }
}
