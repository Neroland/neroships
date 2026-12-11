package za.co.neroland.neroships.ship.crew;

import java.util.UUID;

/**
 * Who may do what with a ship: the one rule every command, the helm, pilot input and the use hooks ask. Pure.
 *
 * <p>An operator (game-master level) passes every check in game. An unowned ship behaves like ordinary blocks in the
 * world: anyone may sail, anchor, moor, change and use it, and claim it; only its lists and name wait for an owner. On
 * an owned ship the owner and captains sail, anchor, moor and change blocks; crew also open containers; anyone may use
 * the other blocks while public boarding is on. Only the owner manages the lists, the name and public boarding.
 */
public final class CrewRules {

    private CrewRules() {
    }

    private static boolean commands(ShipCrew crew, UUID player) {
        Role r = crew.roleOf(player);
        return r == Role.OWNER || r == Role.CAPTAIN;
    }

    /** Take the wheel and steer. */
    public static boolean mayPilot(ShipCrew crew, UUID player, boolean operator) {
        return operator || !crew.owned() || commands(crew, player);
    }

    /** Drop or weigh anchor. */
    public static boolean mayAnchor(ShipCrew crew, UUID player, boolean operator) {
        return mayPilot(crew, player, operator);
    }

    /** Moor the ship back into the world. */
    public static boolean mayMoor(ShipCrew crew, UUID player, boolean operator) {
        return mayPilot(crew, player, operator);
    }

    /** Break or place blocks aboard. */
    public static boolean mayEdit(ShipCrew crew, UUID player, boolean operator) {
        return mayPilot(crew, player, operator);
    }

    /** Open a container aboard (anything that holds items). */
    public static boolean mayOpenContainers(ShipCrew crew, UUID player, boolean operator) {
        return operator || !crew.owned() || crew.roleOf(player) != Role.NONE;
    }

    /** Use a block aboard that is not a container (a lever, a door, a bed). */
    public static boolean mayUseBlocks(ShipCrew crew, UUID player, boolean operator) {
        return crew.publicBoarding() || mayOpenContainers(crew, player, operator);
    }

    /** Add or remove captains and crew, rename the ship, switch public boarding. Needs an owned ship. */
    public static boolean mayManageRoles(ShipCrew crew, UUID player, boolean operator) {
        return crew.owned() && (operator || crew.roleOf(player) == Role.OWNER);
    }

    /** Claim an unowned ship (the caller also asks the land's claim protection). */
    public static boolean mayClaim(ShipCrew crew) {
        return !crew.owned();
    }
}
