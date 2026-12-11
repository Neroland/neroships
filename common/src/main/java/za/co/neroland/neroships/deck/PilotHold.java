package za.co.neroland.neroships.deck;

import java.util.function.Predicate;

import net.minecraft.world.entity.player.Player;

/**
 * Whether a player's own walking is held because they are at a ship's wheel. While a player steers, the movement keys
 * steer the ship, so they must not also walk the player off the helm. Only the client knows which keys are held, so
 * the client installs the test (its own player, while it pilots); on a server nothing is installed and nobody is held.
 * The hold stops walking and jumping only: the ship still carries the player, and gravity and the deck still apply.
 */
public final class PilotHold {

    private static volatile Predicate<Player> test = player -> false;

    private PilotHold() {
    }

    /** Installs the client's test (client init only). */
    public static void install(Predicate<Player> clientTest) {
        test = clientTest;
    }

    /** True while this player's own movement input is held (asked by {@code PlayerMixin}). */
    public static boolean holds(Player player) {
        return test.test(player);
    }
}
