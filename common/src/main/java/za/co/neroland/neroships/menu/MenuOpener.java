package za.co.neroland.neroships.menu;

import java.util.OptionalInt;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.telemetry.NeroShipsTelemetry;

/**
 * The single door every NeroShips GUI goes through: {@code openMenu}, but one that cannot take the server thread with
 * it when the host platform misbehaves (a hybrid server's inventory-open event, a plugin walking modded items). Only
 * {@link RuntimeException} and {@link LinkageError} are caught; the player is put back in a clean state and told why.
 * The log line and the telemetry report name the menu by its translation key or class, never the player and never a
 * rendered title (a ship's name is player text).
 */
public final class MenuOpener {

    private MenuOpener() {
    }

    /** Opens {@code provider} for {@code player}; empty when the open was refused. */
    public static OptionalInt open(Player player, MenuProvider provider) {
        try {
            return player.openMenu(provider);
        } catch (RuntimeException | LinkageError e) {
            recover(player, provider, e);
            return OptionalInt.empty();
        }
    }

    private static void recover(Player player, MenuProvider provider, Throwable cause) {
        String menu = describe(provider);
        NeroShipsCommon.LOGGER.warn("[NeroShips] The server platform refused to open menu '{}'; the interaction was "
                + "cancelled instead of being allowed to crash the server thread.", menu, cause);
        try {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.closeContainer();
                serverPlayer.sendSystemMessage(Component.translatable("neroships.menu.open_failed"));
            }
        } catch (RuntimeException | LinkageError ignored) {
            // The platform is already misbehaving; the client resyncs on its own.
        }
        NeroShipsTelemetry.captureHandledException(cause, "menu_open", menu);
    }

    private static String describe(MenuProvider provider) {
        try {
            Component title = provider.getDisplayName();
            if (title != null && title.getContents() instanceof TranslatableContents translatable) {
                return translatable.getKey();
            }
        } catch (RuntimeException | LinkageError ignored) {
            // Fall through to the class name.
        }
        return provider.getClass().getName();
    }
}
