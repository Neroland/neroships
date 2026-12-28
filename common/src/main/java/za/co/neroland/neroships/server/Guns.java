package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.CannonLoad;
import za.co.neroland.neroships.block.DeckCannonBlock;
import za.co.neroland.neroships.block.ShipBlockPlaces;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.CannonShotEntity;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.Aim;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * Working the Deck Cannons: loading, aiming, firing, and loading again from the ship's holds. On a ship that sails in
 * peace the guns stay silent. What a gun fired last is session memory; who fired it is known only to the shot in the
 * air.
 */
public final class Guns {

    public static final int REST_TICKS = 80;
    /** How far the muzzle is from the gun's middle. */
    private static final double MUZZLE = 0.95;

    /** What each ship's guns fired last, by plot position. */
    private static final Map<Integer, Map<BlockPos, CannonLoad>> LAST = new HashMap<>();

    private Guns() {
    }

    static void clear() {
        LAST.clear();
    }

    /** Puts a shot in the gun; false while it still rests. */
    public static boolean load(ServerLevel level, BlockPos pos, BlockState state, CannonLoad load) {
        if (level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) {
            return false;
        }
        level.setBlock(pos, state.setValue(DeckCannonBlock.LOADED, load), 3);
        Vec3 at = ShipBlockPlaces.seen(level, pos, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_GOLEM_STEP, SoundSource.BLOCKS, 1.0F, 0.7F);
        return true;
    }

    /** {@code gunner} fires the gun along their look. */
    public static void fireBy(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer gunner) {
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        if (body != null && ShipCombat.sea(level, body.shipId()).peaceful()) {
            gunner.sendOverlayMessage(Component.translatable("neroships.gun.peaceful"));
            return;
        }
        Vec3 look = gunner.getLookAngle();
        Point3 to = new Point3(look.x, look.y, look.z);
        fire(level, pos, state, body == null ? to : body.transform().vectorToShip(to), gunner);
    }

    public static void fireStraight(ServerLevel level, BlockPos pos, BlockState state) {
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        if (body == null || !ShipCombat.sea(level, body.shipId()).peaceful()) {
            Direction side = DeckCannonBlock.side(state);
            fire(level, pos, state, new Point3(side.getStepX(), 0.08, side.getStepZ()), null);
        }
    }

    /**
     * Every loaded gun on the side the pilot looks at fires, at the pilot's order. Returns how many did.
     */
    public static int broadside(ServerPlayer pilot) {
        Integer shipId = ShipPilots.shipOf(pilot).orElse(null);
        if (shipId == null) {
            return 0;
        }
        ServerLevel level = (ServerLevel) pilot.level();
        ShipBuoyancy.State buoy = ShipBuoyancy.known(shipId);
        ShipBodies.Body body = body(level, shipId);
        if (buoy == null || body == null) {
            return 0;
        }
        if (ShipCombat.sea(level, shipId).peaceful()) {
            pilot.sendOverlayMessage(Component.translatable("neroships.gun.peaceful"));
            return 0;
        }
        Vec3 look = pilot.getLookAngle();
        Point3 to = body.transform().vectorToShip(new Point3(look.x, look.y, look.z));
        int fired = 0;
        for (BlockPos pos : new ArrayList<>(buoy.guns())) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof DeckCannonBlock)) {
                continue;
            }
            Direction side = DeckCannonBlock.side(state);
            if (Aim.toward(to, side.getStepX(), side.getStepZ()) && fire(level, pos, state, to, pilot)) {
                fired++;
            }
        }
        if (fired == 0) {
            pilot.sendOverlayMessage(Component.translatable("neroships.gun.none_ready"));
        }
        return fired;
    }

    static ShipBodies.Body body(ServerLevel level, int shipId) {
        for (ShipBodies.Body body : ShipBodies.bodies(level)) {
            if (body.shipId() == shipId) {
                return body;
            }
        }
        return null;
    }

    /** Fires a loaded, rested gun along {@code look}, in the space of its own blocks. */
    private static boolean fire(ServerLevel level, BlockPos pos, BlockState state, Point3 look, Entity shooter) {
        CannonLoad load = state.getValue(DeckCannonBlock.LOADED);
        if (!fire(level, pos, state, load, look, shooter)) {
            return false;
        }
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        if (body != null) {
            LAST.computeIfAbsent(body.shipId(), k -> new HashMap<>()).put(pos.immutable(), load);
        }
        return true;
    }

    /** Fires {@code load} from a rested gun, whatever lies in it: also how pirates fire, who never run out. */
    static boolean fire(ServerLevel level, BlockPos pos, BlockState state, CannonLoad load, Point3 look,
            Entity shooter) {
        if (load == CannonLoad.NONE || level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) {
            return false;
        }
        Direction side = DeckCannonBlock.side(state);
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        Point3 aim = Aim.clamp(look, side.getStepX(), side.getStepZ());
        launch(level, pos, side, load, body == null ? aim : body.transform().vectorToWorld(aim), shooter,
                body == null ? 0 : body.shipId());
        level.setBlock(pos, state.setValue(DeckCannonBlock.LOADED, CannonLoad.NONE), 3);
        level.scheduleTick(pos, state.getBlock(), REST_TICKS);
        return true;
    }

    /** The bang, the smoke and the shot, along {@code aim} in the world. */
    static CannonShotEntity launch(ServerLevel level, BlockPos pos, Direction side, CannonLoad load, Point3 aim,
            Entity shooter, int shipId) {
        Vec3 muzzle = ShipBlockPlaces.seen(level, pos, side.getStepX() * MUZZLE, 0.05, side.getStepZ() * MUZZLE);
        CannonShotEntity shot = CannonShotEntity.fire(level, muzzle, new Vec3(aim.x(), aim.y(), aim.z()), load, shooter,
                shipId);
        //? if >=1.20.5 <1.21 {
        /*level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS,
                3.0F, 0.9F + level.getRandom().nextFloat() * 0.15F);
        *///?} else {
        level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 3.0F,
                0.9F + level.getRandom().nextFloat() * 0.15F);
        //?}
        for (int i = 0; i < 6; i++) {
            Vec3 at = muzzle.add(aim.x() * i * 0.35, aim.y() * i * 0.35, aim.z() * i * 0.35);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 2, 0.12, 0.12, 0.12, 0.01);
        }
        level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 8, 0.1, 0.1, 0.1, 0.03);
        return shot;
    }

    /** The gun has rested: aboard a ship it takes the shot it fired last from the holds again. */
    public static void rested(ServerLevel level, BlockPos pos, BlockState state) {
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        if (body == null || state.getValue(DeckCannonBlock.LOADED) != CannonLoad.NONE) {
            return;
        }
        ShipRecord ship = ShipStore.get(level.getServer()).ship(body.shipId()).orElse(null);
        CannonLoad want = LAST.getOrDefault(body.shipId(), Map.of()).getOrDefault(pos, CannonLoad.ROUND);
        if (ship == null || ShipCombat.sea(level, ship.id()).hostile() || !take(CargoHoists.holds(level, ship), want)) {
            return;
        }
        load(level, pos, state, want);
    }

    private static boolean take(List<Container> holds, CannonLoad want) {
        for (Container hold : holds) {
            for (int i = 0; i < hold.getContainerSize(); i++) {
                ItemStack stack = hold.getItem(i);
                if (CannonLoad.of(stack) == want) {
                    hold.removeItem(i, 1);
                    hold.setChanged();
                    return true;
                }
            }
        }
        return false;
    }

    /** The pilot's panel: how many guns the ship has, and how many stand loaded to port and to starboard. */
    static ShipPayloads.PilotGuns panel(ServerLevel level, ShipRecord ship) {
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        if (buoy == null || buoy.guns().isEmpty()) {
            return ShipPayloads.PilotGuns.NONE;
        }
        int port = 0;
        int starboard = 0;
        Direction bow = ShipBlocks.direction(ship.bow());
        for (BlockPos pos : buoy.guns()) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DeckCannonBlock && state.getValue(DeckCannonBlock.LOADED) != CannonLoad.NONE) {
                Direction side = DeckCannonBlock.side(state);
                if (side == bow.getCounterClockWise()) {
                    port++;
                } else if (side == bow.getClockWise()) {
                    starboard++;
                }
            }
        }
        return new ShipPayloads.PilotGuns(buoy.guns().size(), port, starboard);
    }

    static void forget(int shipId) {
        LAST.remove(shipId);
    }
}
