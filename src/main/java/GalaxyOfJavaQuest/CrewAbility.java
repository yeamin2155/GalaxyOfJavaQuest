package GalaxyOfJavaQuest;

/**
 * A crew member can attempt the action that belongs to their role.
 * The original source file was empty even though {@link CrewMember} implements it.
 */
public interface CrewAbility {
    boolean performSpecialAction(CrewMember member);
}
