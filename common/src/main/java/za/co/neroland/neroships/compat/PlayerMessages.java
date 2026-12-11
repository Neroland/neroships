package za.co.neroland.neroships.compat;

// Before 26.1 a player has one displayClientMessage(Component, boolean) (true = the action bar) instead of 26.1's
// sendOverlayMessage and the client player's sendSystemMessage. On older lines the build points those calls here
// (see the renames in stonecutter.gradle.kts). Compiled only below 26.1.
//? if <26.1 {
/*import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class PlayerMessages {

    private PlayerMessages() {
    }

    // The action bar line.
    public static void overlay(Player player, Component message) {
        player.displayClientMessage(message, true);
    }

    // A chat line for this player only.
    public static void chat(Player player, Component message) {
        player.displayClientMessage(message, false);
    }
}
*///?}
