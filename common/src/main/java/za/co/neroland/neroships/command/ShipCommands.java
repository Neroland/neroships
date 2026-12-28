package za.co.neroland.neroships.command;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21.11 {
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
//?}

import za.co.neroland.nerolandcore.command.CommandArguments;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.data.ShipData;
import za.co.neroland.neroships.server.Dangers;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.DangerRules.Danger;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * {@code /neroships}. Every player: {@code privacy export} (their own ship data, as JSON to copy). Operators only
 * (game-master level): {@code moor [ship]} moors a ship at its pose,
 * {@code pilot [ship]} / {@code pilot release} take and give up the helm (the movement keys then steer it),
 * {@code debug pose <pos> <quarterTurns> [ship]} sets where it will moor,
 * {@code danger <kind>} sends a danger of the sea after the ship they are aboard, and
 * {@code gallery} / {@code gallery clear} build and remove the creative showcase ({@link GalleryCommands}). Without a
 * ship id the afloat ship with
 * the lowest id is used. Output goes to the one who ran the command; nothing here logs a position.
 */
public final class ShipCommands {

    private ShipCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NeroShipsCommon.MOD_ID)
                .then(Commands.literal("privacy")
                        .then(Commands.literal("export").executes(ShipCommands::export)))
                .then(operators(Commands.literal("moor"))
                        .executes(c -> moor(c, null))
                        .then(Commands.argument("ship", CommandArguments.integer(1))
                                .executes(c -> moor(c, IntegerArgumentType.getInteger(c, "ship")))))
                .then(operators(Commands.literal("pilot"))
                        .executes(c -> pilot(c, null))
                        .then(Commands.literal("release").executes(ShipCommands::release))
                        .then(Commands.argument("ship", CommandArguments.integer(1))
                                .executes(c -> pilot(c, IntegerArgumentType.getInteger(c, "ship")))))
                .then(operators(Commands.literal("debug"))
                        .then(Commands.literal("pose")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .then(Commands.argument("quarterTurns", CommandArguments.integer(0, 3))
                                                .executes(c -> pose(c, null))
                                                .then(Commands.argument("ship", CommandArguments.integer(1))
                                                        .executes(c -> pose(c,
                                                                IntegerArgumentType.getInteger(c, "ship"))))))))
                .then(danger())
                .then(operators(Commands.literal("gallery"))
                        .executes(GalleryCommands::build)
                        .then(Commands.literal("clear").executes(GalleryCommands::clear))));
    }

    /** {@code danger <kind>}: sends one after the ship the caller is aboard, as if she had sailed long enough. */
    private static LiteralArgumentBuilder<CommandSourceStack> danger() {
        LiteralArgumentBuilder<CommandSourceStack> node = operators(Commands.literal("danger"));
        for (Danger d : Danger.values()) {
            node = node.then(Commands.literal(d.name().toLowerCase(Locale.ROOT)).executes(c -> danger(c, d)));
        }
        return node;
    }

    private static int danger(CommandContext<CommandSourceStack> c, Danger danger) throws CommandSyntaxException {
        boolean sent = Dangers.sendTo(c.getSource().getPlayerOrException(), danger);
        if (sent) {
            c.getSource().sendSuccess(() -> Component.translatable("neroships.command.danger.sent"), false);
        } else {
            c.getSource().sendFailure(Component.translatable("neroships.command.danger.none"));
        }
        return sent ? 1 : 0;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> operators(
            LiteralArgumentBuilder<CommandSourceStack> node) {
        //? if >=1.21.11 {
        return node.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
        //?} else {
        /*return node.requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS));
        *///?}
    }

    /** Seconds between two exports by one player. */
    private static final long EXPORT_COOLDOWN_MS = 10_000L;
    private static final Map<ServerPlayer, Long> LAST_EXPORT = new WeakHashMap<>();

    /**
     * {@code /neroships privacy export}: the caller's own ship data ({@link ShipData#export}) as JSON in their chat,
     * with a click to copy it. Only to them; nothing is written to disk or logged.
     */
    private static int export(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        long now = System.currentTimeMillis();
        Long last = LAST_EXPORT.get(player);
        if (last != null && now - last < EXPORT_COOLDOWN_MS && now >= last) {
            c.getSource().sendFailure(Component.translatable("neroships.privacy.export.cooldown"));
            return 0;
        }
        LAST_EXPORT.put(player, now);
        JsonElement data = ShipData.export(c.getSource().getServer(), player.getUUID());
        if (data == null) {
            c.getSource().sendSuccess(() -> Component.translatable("neroships.privacy.export.none"), false);
            return 1;
        }
        String json = new GsonBuilder().disableHtmlEscaping().create().toJson(data);
        Component copy = Component.translatable("neroships.privacy.export.copy").withStyle(style -> style
                .withUnderlined(true)
                .withClickEvent(new ClickEvent.CopyToClipboard(json))
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("neroships.privacy.export.hover"))));
        c.getSource().sendSuccess(() -> Component.translatable("neroships.privacy.export.done", copy), false);
        c.getSource().sendSuccess(() -> Component.literal(json), false);
        return 1;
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
}
