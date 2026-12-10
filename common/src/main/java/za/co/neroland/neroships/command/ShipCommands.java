package za.co.neroland.neroships.command;

import java.util.Optional;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;

import za.co.neroland.nerolandcore.command.CommandArguments;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * {@code /neroships}, operators only (game-master level): {@code moor [ship]} moors a ship at its pose,
 * {@code pilot [ship]} / {@code pilot release} take and give up the helm (the movement keys then steer it),
 * {@code debug pose <pos> <quarterTurns> [ship]} sets where it will moor, and
 * {@code gallery} / {@code gallery clear} build and remove the workboat fixture. Without a ship id the afloat ship with
 * the lowest id is used. Output goes to the one who ran the command; nothing here logs a position.
 */
public final class ShipCommands {

    private ShipCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NeroShipsCommon.MOD_ID)
                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                .then(Commands.literal("moor")
                        .executes(c -> moor(c, null))
                        .then(Commands.argument("ship", CommandArguments.integer(1))
                                .executes(c -> moor(c, IntegerArgumentType.getInteger(c, "ship")))))
                .then(Commands.literal("pilot")
                        .executes(c -> pilot(c, null))
                        .then(Commands.literal("release").executes(ShipCommands::release))
                        .then(Commands.argument("ship", CommandArguments.integer(1))
                                .executes(c -> pilot(c, IntegerArgumentType.getInteger(c, "ship")))))
                .then(Commands.literal("debug")
                        .then(Commands.literal("pose")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .then(Commands.argument("quarterTurns", CommandArguments.integer(0, 3))
                                                .executes(c -> pose(c, null))
                                                .then(Commands.argument("ship", CommandArguments.integer(1))
                                                        .executes(c -> pose(c,
                                                                IntegerArgumentType.getInteger(c, "ship"))))))))
                .then(Commands.literal("gallery")
                        .executes(ShipCommands::gallery)
                        .then(Commands.literal("clear").executes(ShipCommands::galleryClear))));
    }

    private static Optional<Integer> target(MinecraftServer server, Integer explicit) {
        if (explicit != null) {
            return Optional.of(explicit);
        }
        return ShipStore.get(server).firstAfloat().map(ShipRecord::id);
    }

    private static int moor(CommandContext<CommandSourceStack> c, Integer ship) {
        MinecraftServer server = c.getSource().getServer();
        Optional<Integer> id = target(server, ship);
        if (id.isEmpty()) {
            c.getSource().sendFailure(Component.translatable("neroships.command.no_ship"));
            return 0;
        }
        return report(c, ShipServer.moor(server, id.get()));
    }

    private static int pilot(CommandContext<CommandSourceStack> c, Integer ship) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        MinecraftServer server = c.getSource().getServer();
        Optional<ShipRecord> record = target(server, ship).flatMap(id -> ShipStore.get(server).ship(id))
                .filter(r -> r.state() == ShipLifecycle.AFLOAT);
        if (record.isEmpty()) {
            c.getSource().sendFailure(Component.translatable("neroships.command.no_ship"));
            return 0;
        }
        if (!player.level().dimension().identifier().toString().equals(record.get().dimension())) {
            c.getSource().sendFailure(Component.translatable("neroships.pilot.other_dimension", record.get().id()));
            return 0;
        }
        ShipPilots.take(player, record.get());
        c.getSource().sendSuccess(() -> Component.translatable("neroships.pilot.taken", record.get().id()), false);
        return 1;
    }

    private static int release(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        if (!ShipPilots.release(player)) {
            c.getSource().sendFailure(Component.translatable("neroships.pilot.none"));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable("neroships.pilot.released"), false);
        return 1;
    }

    private static int pose(CommandContext<CommandSourceStack> c, Integer ship) {
        MinecraftServer server = c.getSource().getServer();
        Optional<Integer> id = target(server, ship);
        if (id.isEmpty()) {
            c.getSource().sendFailure(Component.translatable("neroships.command.no_ship"));
            return 0;
        }
        BlockPos pos = BlockPosArgument.getBlockPos(c, "pos");
        int turns = IntegerArgumentType.getInteger(c, "quarterTurns");
        ShipSailing.settle(server, id.get());
        return report(c, ShipTransfer.setPose(server, id.get(), pos, turns));
    }

    private static int report(CommandContext<CommandSourceStack> c, ShipTransfer.Result result) {
        if (result.ok()) {
            c.getSource().sendSuccess(result::message, false);
            return 1;
        }
        c.getSource().sendFailure(result.message());
        return 0;
    }

    // ---- gallery ----------------------------------------------------------------------------------------------

    private static int gallery(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ServerLevel level = c.getSource().getLevel();
        ShipStore store = ShipStore.get(c.getSource().getServer());
        // East of the player, raised two blocks so the hull touches nothing but air.
        BlockPos origin = player.blockPosition().offset(2, 2, -2);
        Optional<BlockPos> obstacle = Workboat.firstObstacle(level, origin);
        if (obstacle.isPresent()) {
            BlockPos at = obstacle.get();
            c.getSource().sendFailure(Component.translatable("neroships.gallery.blocked", at.getX(), at.getY(),
                    at.getZ()));
            return 0;
        }
        store.gallery().ifPresent(site -> {
            ServerLevel old = ShipTransfer.levelOf(c.getSource().getServer(), site.dimension());
            if (old != null) {
                Workboat.clear(old, new BlockPos(site.origin().x(), site.origin().y(), site.origin().z()));
            }
        });
        Workboat.build(level, origin);
        store.setGallery(new ShipStore.GallerySite(level.dimension().identifier().toString(),
                new za.co.neroland.neroships.ship.hull.Cell(origin.getX(), origin.getY(), origin.getZ())));
        c.getSource().sendSuccess(() -> Component.translatable("neroships.gallery.built"), false);
        return 1;
    }

    private static int galleryClear(CommandContext<CommandSourceStack> c) {
        MinecraftServer server = c.getSource().getServer();
        ShipStore store = ShipStore.get(server);
        Optional<ShipStore.GallerySite> site = store.gallery();
        if (site.isEmpty()) {
            c.getSource().sendFailure(Component.translatable("neroships.gallery.none"));
            return 0;
        }
        ServerLevel level = ShipTransfer.levelOf(server, site.get().dimension());
        if (level != null) {
            Workboat.clear(level, new BlockPos(site.get().origin().x(), site.get().origin().y(),
                    site.get().origin().z()));
        }
        store.setGallery(null);
        c.getSource().sendSuccess(() -> Component.translatable("neroships.gallery.cleared"), false);
        return 1;
    }
}
