package za.co.neroland.neroships.server;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21.11 {
import net.minecraft.world.attribute.BedRule;
//?}
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.ShipBlockPlaces;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.deck.SleepAboard;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.deck.SleepRules;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * Sleeping in a bed aboard a ship afloat, a hammock, a vanilla bed or any other mod's: vanilla's rules, asked about where the bed is seen instead
 * of the ship's plot (the monsters around it, the place's rule for beds). The sleeper counts towards skipping the
 * night like any other. The one difference is that the respawn point stays where it was: a bed that sails away is
 * no place to come back to. {@link SleepAboard} keeps the sleeper in the bed as the ship moves.
 *
 * <p>Nothing is stored about a sleeper beyond what vanilla keeps on the player itself.
 */
public final class BedSleep {

    private BedSleep() {
    }

    /** A player used either half of the bed at {@code pos}, one of an afloat ship's cells. */
    public static void use(ServerPlayer player, ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AbstractBedBlock bed) || player.isSleeping() || !player.isAlive()) {
            return;
        }
        Direction facing = state.getValue(BedBlock.FACING);
        BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(facing);
        BlockState headState = level.getBlockState(head);
        if (!headState.is(state.getBlock()) || headState.getValue(BedBlock.PART) != BedPart.HEAD) {
            return;
        }
        if (headState.getValue(BedBlock.OCCUPIED)) {
            // The mark outlives a sleeper the server lost without waking (a crash): only a real sleeper holds the bed.
            if (level.players().stream().anyMatch(p -> p.getSleepingPos().filter(head::equals).isPresent())) {
                player.sendOverlayMessage(Component.translatable("block.minecraft.bed.occupied"));
                return;
            }
            level.setBlock(head, headState.setValue(BedBlock.OCCUPIED, false), 3);
        }
        Vec3 seen = ShipBlockPlaces.seen(level, head, -0.5);
        Component refusal = refusal(player, level, bed, head, facing, seen);
        if (refusal != null) {
            player.sendOverlayMessage(refusal);
            return;
        }
        ShipPilots.release(player);
        player.startSleeping(head);
        if (!player.isSleeping()) {
            return;
        }
        //? if >=26.3 {
        player.awardStat(bed.getSleptInBedStatType());
        //?} else {
        /*player.awardStat(net.minecraft.stats.Stats.SLEEP_IN_BED);
        *///?}
        CriteriaTriggers.SLEPT_IN_BED.trigger(player);
        ShipNotices.info(player, bed.getName(),
                Component.translatable("neroships.hammock.afloat"));
        if (!level.canSleepThroughNights()) {
            player.sendOverlayMessage(Component.translatable("sleep.not_possible"));
        }
        level.updateSleepingPlayerList();
    }

    private static Component refusal(ServerPlayer player, ServerLevel level, AbstractBedBlock bed, BlockPos head,
            Direction facing, Vec3 seen) {
        BlockPos above = head.above();
        if (level.getBlockState(above).isSuffocating(level, above)
                || level.getBlockState(above.relative(facing.getOpposite())).isSuffocating(level,
                        above.relative(facing.getOpposite()))) {
            return Component.translatable("block.minecraft.bed.obstructed");
        }
        Component place = placeRefusal(level, bed, BlockPos.containing(seen));
        if (place != null) {
            return place;
        }
        if (!player.isCreative()) {
            AABB near = new AABB(seen.x - SleepRules.MONSTERS_SIDE, seen.y - SleepRules.MONSTERS_HEIGHT,
                    seen.z - SleepRules.MONSTERS_SIDE, seen.x + SleepRules.MONSTERS_SIDE,
                    seen.y + SleepRules.MONSTERS_HEIGHT, seen.z + SleepRules.MONSTERS_SIDE);
            List<Monster> monsters = level.getEntitiesOfClass(Monster.class, near, m -> keepsAwake(m, level, player));
            if (!monsters.isEmpty()) {
                return Component.translatable("block.minecraft.bed.not_safe");
            }
        }
        return null;
    }

    // Whether the place and the time let anyone sleep: null, or why not. A place whose rule blows beds up (the Nether)
    // only refuses here: an explosion would go off in the ship's plot.
    //? if >=26.3 {
    private static Component placeRefusal(ServerLevel level, AbstractBedBlock bed, BlockPos at) {
        BedRule rule = bed.getBedRule(level, at);
        if (rule.canSleep(level)) {
            return null;
        }
        return rule.errorMessage().orElseGet(() -> Component.translatable("neroships.hammock.no_rest"));
    }
    //?} else if >=1.21.11 {
    /*private static Component placeRefusal(ServerLevel level, AbstractBedBlock bed, BlockPos at) {
        BedRule rule = level.environmentAttributes().getValue(
                net.minecraft.world.attribute.EnvironmentAttributes.BED_RULE, at);
        if (rule.canSleep(level)) {
            return null;
        }
        return rule.errorMessage().orElseGet(() -> Component.translatable("neroships.hammock.no_rest"));
    }
    *///?} else {
    /*private static Component placeRefusal(ServerLevel level, AbstractBedBlock bed, BlockPos at) {
        if (!level.dimensionType().bedWorks() || !level.dimensionType().natural()) {
            return Component.translatable("neroships.hammock.no_rest");
        }
        return day(level) ? Component.translatable("block.minecraft.bed.no_sleep") : null;
    }
    *///?}

    //? if >=1.21.5 <1.21.11 {
    /*private static boolean day(ServerLevel level) {
        return level.isBrightOutside();
    }
    *///?} else if <1.21.5 {
    /*private static boolean day(ServerLevel level) {
        return level.isDay();
    }
    *///?}

    //? if >=1.21.2 {
    private static boolean keepsAwake(Monster monster, ServerLevel level, ServerPlayer player) {
        return monster.isPreventingPlayerRest(level, player);
    }
    //?} else {
    /*private static boolean keepsAwake(Monster monster, ServerLevel level, ServerPlayer player) {
        return monster.isPreventingPlayerRest(player);
    }
    *///?}

    /** Each server tick, after the ships have moved: keeps every sleeper aboard in their bed. */
    static void tick(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (ShipBodies.bodies(level).length == 0) {
                continue;
            }
            for (ServerPlayer player : level.players()) {
                if (!player.isSleeping()) {
                    continue;
                }
                Vec3 before = player.position();
                if (SleepAboard.follow(player) && !before.equals(player.position())) {
                    // A sleeper's client sends no movement, so the chunks around them are kept up here.
                    level.getChunkSource().move(player);
                }
            }
        }
    }

    /** Wakes whoever sleeps aboard {@code ship} (it is about to moor, and the bed moves with it). */
    static void wakeAboard(ServerLevel level, ShipRecord ship) {
        wake(level, bed -> PlotSpace.inHull(ship.plotOrigin(), ship.size(), bed.getX(), bed.getY(), bed.getZ()));
    }

    /** Wakes whoever sleeps in one of the blocks {@code hull} (it is about to be launched into a plot). */
    public static void wakeIn(ServerLevel level, Collection<BlockPos> hull) {
        wake(level, hull::contains);
    }

    private static void wake(ServerLevel level, Predicate<BlockPos> bed) {
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (player.getSleepingPos().filter(bed).isPresent()) {
                player.stopSleepInBed(true, true);
            }
        }
    }
}
