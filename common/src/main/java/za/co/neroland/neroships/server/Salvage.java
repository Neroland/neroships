package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.neroships.block.SalvageWinchBlockEntity;
import za.co.neroland.neroships.block.ShipBlockPlaces;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.menu.MenuOpener;
import za.co.neroland.neroships.progression.ShipDeeds;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.PirateState;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * The Salvage Winch at work: one stack every two seconds out of the holds of a beaten or sunk pirate ship within reach,
 * or out of a loot container on the sea bed that nobody has opened. A chest a player ever opened or placed holds no loot
 * table, so it is never touched, and neither is anything on protected ground. Looks at loaded chunks only.
 */
public final class Salvage {

    static final int LIFT_TICKS = 40;
    /** Reach from the winch: to every side, and down. */
    static final int REACH = 8;
    static final int DEPTH = 48;

    private Salvage() {
    }

    public static void open(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (level.getBlockEntity(pos) instanceof SalvageWinchBlockEntity winch) {
            if (winch.takeHauled()) {
                ShipMilestones.record(level.getServer(), player.getUUID(), ShipMilestones.FIRST_SALVAGE);
                ShipDeeds.report(level.getServer(), player.getUUID(), ShipDeeds.SALVAGE_RECOVERED);
            }
            MenuOpener.open(player, winch);
        }
    }

    public static void tick(ServerLevel level, BlockPos pos, SalvageWinchBlockEntity winch) {
        if ((level.getGameTime() + pos.asLong()) % LIFT_TICKS != 0) {
            return;
        }
        Vec3 at = ShipBlockPlaces.seen(level, pos, 0);
        if (fromShips(level, pos, at, winch) || fromSeaBed(level, at, winch)) {
            winch.haul();
            winch.setChanged();
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.0F, 0.6F);
            level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 12, 0.3, 0.2, 0.3, 0.05);
        }
    }

    private static boolean fromShips(ServerLevel level, BlockPos pos, Vec3 at, SalvageWinchBlockEntity winch) {
        ShipStore store = ShipStore.get(level.getServer());
        ShipBodies.Body own = ShipBodies.hullAt(level, pos);
        for (ShipBodies.Body body : ShipBodies.bodies(level)) {
            PirateState pirate = store.sea(body.shipId()).pirate().orElse(null);
            if (pirate == null || pirate.hostile() || own != null && own.shipId() == body.shipId()
                    || !body.bounds().inflate(REACH, 0, REACH).expandTowards(0, DEPTH, 0).contains(at)) {
                continue;
            }
            ShipRecord ship = store.ship(body.shipId()).orElse(null);
            if (ship == null || ship.crew().owned()) {
                continue;
            }
            for (Container hold : CargoHoists.holds(level, ship)) {
                if (lift(hold, winch)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean fromSeaBed(ServerLevel level, Vec3 at, SalvageWinchBlockEntity winch) {
        BlockPos source = winch.source();
        if (source != null) {
            if (inReach(at, source) && chunk(level, source) != null
                    && level.getBlockEntity(source) instanceof RandomizableContainerBlockEntity box
                    && lift(box, winch)) {
                return true;
            }
            winch.setSource(null);
        }
        RandomizableContainerBlockEntity box = find(level, at);
        if (box == null || full(winch)) {
            return false;
        }
        box.unpackLootTable(null);
        winch.setSource(box.getBlockPos().immutable());
        return lift(box, winch);
    }

    private static boolean full(SalvageWinchBlockEntity winch) {
        for (int i = 0; i < winch.getContainerSize(); i++) {
            if (winch.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The nearest sunken loot container in reach that is still sealed, on ground nobody claimed. */
    private static RandomizableContainerBlockEntity find(ServerLevel level, Vec3 at) {
        RandomizableContainerBlockEntity best = null;
        double closest = Double.MAX_VALUE;
        for (LevelChunk chunk : around(level, at)) {
            for (BlockEntity be : new ArrayList<>(chunk.getBlockEntities().values())) {
                BlockPos p = be.getBlockPos();
                if (be instanceof RandomizableContainerBlockEntity box && inReach(at, p) && sealed(box) && sunken(level, p)
                        && p.distToCenterSqr(at) < closest && !ClaimChecks.isProtected(level, p)) {
                    closest = p.distToCenterSqr(at);
                    best = box;
                }
            }
        }
        return best;
    }

    private static boolean inReach(Vec3 at, BlockPos p) {
        return Math.abs(p.getX() + 0.5 - at.x) <= REACH && Math.abs(p.getZ() + 0.5 - at.z) <= REACH && p.getY() < at.y
                && at.y - p.getY() <= DEPTH;
    }

    private static boolean sunken(ServerLevel level, BlockPos p) {
        return level.getFluidState(p).is(FluidTags.WATER) || level.getFluidState(p.above()).is(FluidTags.WATER);
    }

    private static boolean sealed(RandomizableContainerBlockEntity box) {
        //? if >=1.20.5 {
        return box.getLootTable() != null;
        //?} else {
        /*// Before 1.20.5 the loot table is read from what the block saves.
        return box.saveWithoutMetadata().contains("LootTable");
        *///?}
    }

    private static List<LevelChunk> around(ServerLevel level, Vec3 at) {
        List<LevelChunk> found = new ArrayList<>(4);
        for (int cx = (int) Math.floor(at.x - REACH) >> 4; cx <= (int) Math.floor(at.x + REACH) >> 4; cx++) {
            for (int cz = (int) Math.floor(at.z - REACH) >> 4; cz <= (int) Math.floor(at.z + REACH) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null) {
                    found.add(chunk);
                }
            }
        }
        return found;
    }

    private static LevelChunk chunk(ServerLevel level, BlockPos p) {
        return level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
    }

    /** Moves the first stack that fits: taken out of {@code from} before it is put down, so it exists once. */
    private static boolean lift(Container from, SalvageWinchBlockEntity winch) {
        for (int i = 0; i < from.getContainerSize(); i++) {
            ItemStack there = from.getItem(i);
            int slot = there.isEmpty() ? -1 : slotFor(winch, there);
            if (slot < 0) {
                continue;
            }
            ItemStack taken = from.removeItemNoUpdate(i);
            ItemStack held = winch.getItem(slot);
            if (held.isEmpty()) {
                winch.setItem(slot, taken);
            } else {
                held.grow(taken.getCount());
            }
            from.setChanged();
            return true;
        }
        return false;
    }

    private static int slotFor(SalvageWinchBlockEntity winch, ItemStack stack) {
        for (int i = 0; i < winch.getContainerSize(); i++) {
            ItemStack held = winch.getItem(i);
            if (held.isEmpty() || ItemStack.isSameItemSameComponents(held, stack)
                    && held.getCount() + stack.getCount() <= held.getMaxStackSize()) {
                return i;
            }
        }
        return -1;
    }
}
