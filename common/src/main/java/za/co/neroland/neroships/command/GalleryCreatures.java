package za.co.neroland.neroships.command;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

import za.co.neroland.neroships.command.GalleryLayout.Offset;
import za.co.neroland.neroships.command.fixture.PirateShip;
import za.co.neroland.neroships.entity.Corsair;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.hull.Cell;

/**
 * What lives on dangerous seas, posed: the sea monsters in the fleet basin's northern lane and three corsairs on the
 * pirate brig's deck. They have no AI, take no harm and belong to no ship, so nothing starts a fight.
 */
public final class GalleryCreatures {

    private GalleryCreatures() {
    }

    static void build(ServerLevel level, BlockPos origin) {
        int z = GalleryFleetLayout.MONSTERS_Z;
        int x = GalleryFleetLayout.BASIN_MIN_X;
        double top = GalleryLayout.FLOOR_Y + GalleryFleetLayout.WATER_SURFACE;
        BlockPos o = origin;
        pose(level, ModEntities.GRASPER.get(), o.getX() + x + 7, o.getY() + top - 1.6, o.getZ() + z, 0);
        pose(level, ModEntities.RAZORFIN.get(), o.getX() + x + 15, o.getY() + top - 0.75, o.getZ() + z + 2, 40);
        pose(level, ModEntities.RAZORFIN.get(), o.getX() + x + 18, o.getY() + top - 0.75, o.getZ() + z - 1, 20);
        pose(level, ModEntities.TIDEWYRM.get(), o.getX() + GalleryFleetLayout.BASIN_MAX_X - 3, o.getY() + top - 0.6,
                o.getZ() + z, -90);
        label(level, origin, x + 7, z, 9, "entity.neroships.grasper");
        label(level, origin, x + 16, z, 4, "entity.neroships.razorfin");
        label(level, origin, GalleryFleetLayout.BASIN_MAX_X - 4, z, 7, "entity.neroships.tidewyrm");
    }

    private static void label(ServerLevel level, BlockPos origin, int dx, int dz, int up, String key) {
        GalleryCommands.label(level, origin.offset(dx, GalleryLayout.FLOOR_Y + up, dz), key);
    }

    /** The brig's captain, a bosun and two hands, once she is afloat: she hardly moved from where she was built. */
    static void crew(ServerLevel level, BlockPos origin, GalleryFleetLayout.Slot slot, double risen) {
        List<Cell> stations = PirateShip.stations(PirateKind.BRIG);
        for (int n = 0; n < 4; n++) {
            Offset at = slot.corner().plus(stations.get(n * 2).x(), stations.get(n * 2).y(), stations.get(n * 2).z());
            Mob one = pose(level, ModEntities.CORSAIR.get(), origin.getX() + at.dx() + 0.5,
                    origin.getY() + at.dy() + risen, origin.getZ() + at.dz() + 0.5, n % 2 == 0 ? 0 : 35);
            if (one instanceof Corsair c) {
                c.enlist(0, n == 0 ? Corsair.Role.CAPTAIN : n == 1 ? Corsair.Role.BOSUN : Corsair.Role.DECKHAND);
            }
        }
    }

    private static Mob pose(ServerLevel level, EntityType<? extends Mob> type, double x, double y, double z,
            float yaw) {
        Mob mob = type.create(level, EntitySpawnReason.COMMAND);
        if (mob != null) {
            mob.snapTo(x, y, z, yaw, 0);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setSilent(true);
            //? if >=26.3 {
            mob.setPermanentlyInvulnerable(true);
            //?} else {
            /*mob.setInvulnerable(true);
            *///?}
            mob.setPersistenceRequired();
            mob.addTag(GalleryLayout.ENTITY_TAG);
            level.addFreshEntity(mob);
        }
        return mob;
    }
}
