package GalaxyOfJavaQuest;

/**
 * Outcome of one command issued to {@link GameEngine}.
 */
public record ActionResult(boolean ok, String message) {
}
