package za.co.neroland.neroships.server;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21.11 {
import net.minecraft.server.permissions.Permissions;
//?}

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.CrewRules;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * The world side of {@link CrewRules}: which afloat ship a plot block belongs to, whether a player is an operator, and
 * each permission for a live player and a ship. Every path that changes or uses a ship asks here (commands, the helm
 * and its screen, pilot input, and the break, place and use hooks). Server thread only.
 */
public final class ShipAccess {

    private ShipAccess() {
    }

    /** Operators (game-master level) pass every crew check in game. */
    public static boolean isOperator(ServerPlayer player) {
        //? if >=1.21.11 {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
        //?} else {
        /*// Before 1.21.11 permissions are the integer op levels.
        return player.hasPermissions(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS);
        *///?}
    }

    /** The afloat ship whose plot holds {@code pos} in {@code level}. */
    public static Optional<ShipRecord> shipAt(ServerLevel level, BlockPos pos) {
        String dimension = level.dimension().identifier().toString();
        for (ShipRecord r : ShipStore.get(level.getServer()).ships()) {
            if (r.state() == ShipLifecycle.AFLOAT && r.dimension().equals(dimension)
                    && PlotSpace.inHull(r.plotOrigin(), r.size(), pos.getX(), pos.getY(), pos.getZ())) {
                return Optional.of(r);
            }
        }
        return Optional.empty();
    }

    /** Whether pirates still hold {@code ship}. Operators pass, as everywhere. */
    public static boolean hostile(ServerPlayer player, ShipRecord ship) {
        return ShipStore.get(player.level().getServer()).sea(ship.id()).hostile() && !isOperator(player);
    }

    /** Not a pirate ship with a crew, nor a beaten one on a server that lets nobody take prizes. */
    private static boolean free(ServerPlayer player, ShipRecord ship) {
        return !hostile(player, ship) && (NeroShipsConfig.prizeCapture() || isOperator(player)
                || ShipStore.get(player.level().getServer()).sea(ship.id()).pirate().isEmpty());
    }

    public static Role role(ServerPlayer player, ShipRecord ship) {
        return ship.crew().roleOf(player.getUUID());
    }

    public static boolean mayPilot(ServerPlayer player, ShipRecord ship) {
        return free(player, ship) && CrewRules.mayPilot(ship.crew(), player.getUUID(), isOperator(player));
    }

    public static boolean mayAnchor(ServerPlayer player, ShipRecord ship) {
        return free(player, ship) && CrewRules.mayAnchor(ship.crew(), player.getUUID(), isOperator(player));
    }

    public static boolean mayMoor(ServerPlayer player, ShipRecord ship) {
        return free(player, ship) && CrewRules.mayMoor(ship.crew(), player.getUUID(), isOperator(player));
    }

    public static boolean mayEdit(ServerPlayer player, ShipRecord ship) {
        return free(player, ship) && CrewRules.mayEdit(ship.crew(), player.getUUID(), isOperator(player));
    }

    public static boolean mayOpenContainers(ServerPlayer player, ShipRecord ship) {
        return !hostile(player, ship) && CrewRules.mayOpenContainers(ship.crew(), player.getUUID(), isOperator(player));
    }

    public static boolean mayUseBlocks(ServerPlayer player, ShipRecord ship) {
        return CrewRules.mayUseBlocks(ship.crew(), player.getUUID(), isOperator(player));
    }

    public static boolean mayManage(ServerPlayer player, ShipRecord ship) {
        return CrewRules.mayManageRoles(ship.crew(), player.getUUID(), isOperator(player));
    }

    /**
     * Whether {@code player} may claim unowned {@code ship}: it is unowned, and Core's claim protection lets them
     * interact where the ship's helm is in the world (operators pass).
     */
    public static boolean mayClaim(ServerPlayer player, ShipRecord ship, ServerLevel level) {
        if (!free(player, ship) || !CrewRules.mayClaim(ship.crew())) {
            return false;
        }
        if (isOperator(player) || !ClaimChecks.active()) {
            return true;
        }
        var p = ShipSailing.pose(ship);
        return ClaimChecks.mayInteract(player, level,
                BlockPos.containing(p.x(), p.y(), p.z()));
    }
}
