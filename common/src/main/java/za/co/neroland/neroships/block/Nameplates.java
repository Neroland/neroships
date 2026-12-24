package za.co.neroland.neroships.block;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
//?}

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.neroships.server.ShipAccess;
import za.co.neroland.neroships.server.ShipNotices;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.fitting.NameplateText;

/**
 * The uses of a nameplate (the Pier Nameboard and the Ship Plaque), on the server. A use with a renamed item or a Name
 * Tag copies the item's name onto the plate (nothing is consumed); a sneak-use with an empty hand clears it. Aboard a
 * ship only its owner and captains may letter a plate; on land Core's claim protection decides. A Ship Plaque aboard an
 * afloat ship shows the ship's own name and keeps no line of its own. Nothing here is logged.
 */
public final class Nameplates {

    private Nameplates() {
    }

    /** The custom name of {@code stack}, or null when it has none. */
    public static Component customName(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.get(DataComponents.CUSTOM_NAME);
        //?} else {
        /*return stack.hasCustomHoverName() ? stack.getHoverName() : null;
        *///?}
    }

    /**
     * A use with {@code stack} in hand; returns whether the plate answered (the item had a name, or the plate shows a
     * ship's name). Server side.
     */
    public static boolean useWith(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack stack,
            boolean showsShipName) {
        Optional<ShipRecord> ship = ShipAccess.shipAt(level, pos);
        if (showsShipName && ship.isPresent()) {
            ShipNotices.info(player, title(), Component.translatable("neroships.nameplate.shows_ship"));
            return true;
        }
        Component name = customName(stack);
        if (name == null) {
            return false;
        }
        if (!mayLetter(level, pos, player, ship)) {
            ShipNotices.refused(player, "neroships.refuse.nameplate");
            return true;
        }
        String line = NameplateText.clean(name.getString());
        if (level.getBlockEntity(pos) instanceof NameplateBlockEntity plate) {
            plate.setText(line);
            player.sendOverlayMessage(Component.translatable(line.isEmpty() ? "neroships.nameplate.cleared"
                    : "neroships.nameplate.lettered"));
        }
        return true;
    }

    /**
     * A use with an empty hand: a sneak-use clears the plate. Returns whether the plate answered. Server side.
     */
    public static boolean useEmpty(ServerLevel level, BlockPos pos, ServerPlayer player, boolean showsShipName) {
        Optional<ShipRecord> ship = ShipAccess.shipAt(level, pos);
        if (showsShipName && ship.isPresent()) {
            ShipNotices.info(player, title(), Component.translatable("neroships.nameplate.shows_ship"));
            return true;
        }
        if (!player.isShiftKeyDown()) {
            return false;
        }
        if (!mayLetter(level, pos, player, ship)) {
            ShipNotices.refused(player, "neroships.refuse.nameplate");
            return true;
        }
        if (level.getBlockEntity(pos) instanceof NameplateBlockEntity plate) {
            plate.setText("");
            player.sendOverlayMessage(Component.translatable("neroships.nameplate.cleared"));
        }
        return true;
    }

    /** Whether a use on the client side would be answered (so the hand swings): a named item or a sneak. */
    public static boolean answersOnClient(Player player, ItemStack stack) {
        return stack.isEmpty() ? player.isShiftKeyDown() : customName(stack) != null;
    }

    /** Whether {@code player} may letter, name or set the block at {@code pos}. */
    public static boolean mayLetter(ServerLevel level, BlockPos pos, ServerPlayer player) {
        return mayLetter(level, pos, player, ShipAccess.shipAt(level, pos));
    }

    private static boolean mayLetter(ServerLevel level, BlockPos pos, ServerPlayer player,
            Optional<ShipRecord> ship) {
        if (ship.isPresent()) {
            return ShipAccess.mayEdit(player, ship.get());
        }
        if (ShipAccess.isOperator(player) || !ClaimChecks.active()) {
            return true;
        }
        return ClaimChecks.mayInteract(player, level, pos);
    }

    private static Component title() {
        return Component.translatable("neroships.nameplate.title");
    }
}
