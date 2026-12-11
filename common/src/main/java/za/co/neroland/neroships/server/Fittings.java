package za.co.neroland.neroships.server;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.fitting.Soundings;
import za.co.neroland.neroships.ship.motion.Compass;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * What the deck fittings tell the player who uses them: the binnacle's heading, the depth sounder's water, the chart
 * table's ship and the capstan's anchor. Every answer is a notice for that player alone, built on the server; none
 * names a coordinate, and nothing is logged or stored. A fitting reads only loaded chunks.
 */
public final class Fittings {

    private Fittings() {
    }

    /** The binnacle: the heading of the ship it stands on, or the player's own facing on land. */
    public static void binnacle(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Component title = Component.translatable("neroships.binnacle.title");
        Optional<ShipRecord> ship = ShipAccess.shipAt(level, pos);
        if (ship.isPresent()) {
            double bearing = Compass.bearing(ship.get().bow(), ShipSailing.pose(ship.get()).yaw());
            int degrees = Math.floorMod((int) Math.round(bearing), 360);
            ShipNotices.info(player, title, Component.translatable("neroships.binnacle.ship", degrees,
                    Component.translatable(Compass.pointKey(bearing))));
            return;
        }
        int degrees = Soundings.bearing(player.getYRot());
        ShipNotices.info(player, title, Component.translatable("neroships.binnacle.land", degrees,
                Component.translatable(Compass.pointKey(degrees))));
    }

    /** The depth sounder: water under the ship's keel at the sounder (aboard), or under the sounder (on land). */
    public static void depth(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Component title = Component.translatable("neroships.depth.title");
        BlockPos start;
        String where;
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        if (body != null) {
            Point3 keel = PlotSpace.toWorld(body.transform(), body.plotOrigin(),
                    new Point3(pos.getX() + 0.5, body.plotOrigin().y(), pos.getZ() + 0.5));
            start = BlockPos.containing(keel.x(), Mth.floor(keel.y() - 1.0E-3), keel.z());
            where = "keel";
        } else {
            start = pos.below();
            where = "block";
        }
        Soundings.Depth depth = Soundings.sound(i -> under(level, start.below(i)), Soundings.MAX_DEPTH);
        Component body2 = switch (depth.end()) {
            case UNLOADED -> Component.translatable("neroships.depth.unloaded", depth.blocks());
            case TOO_DEEP -> Component.translatable("neroships.depth.deep", Soundings.MAX_DEPTH);
            case BOTTOM -> depth.blocks() == 0
                    ? Component.translatable("neroships.depth.dry." + where)
                    : Component.translatable("neroships.depth." + where, depth.blocks());
        };
        ShipNotices.info(player, title, body2);
    }

    private static Soundings.Under under(ServerLevel level, BlockPos at) {
        if (at.getY() < level.getMinY()) {
            return Soundings.Under.OTHER;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4);
        if (chunk == null) {
            return Soundings.Under.UNLOADED;
        }
        Fluid fluid = chunk.getFluidState(at).getType();
        return fluid == Fluids.WATER ? Soundings.Under.WATER : Soundings.Under.OTHER;
    }

    /** The chart table: the name and size of the ship it stands on. */
    public static void chart(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Component title = Component.translatable("neroships.chart.title");
        Optional<ShipRecord> found = ShipAccess.shipAt(level, pos);
        if (found.isEmpty()) {
            ShipNotices.info(player, title, Component.translatable("neroships.chart.land"));
            return;
        }
        ShipRecord ship = found.get();
        Component name = ship.name().isEmpty() ? Component.translatable("neroships.chart.unnamed")
                : Component.literal(ship.name());
        ShipNotices.info(player, title, Component.translatable("neroships.chart.ship", name, ship.size().x(),
                ship.size().y(), ship.size().z(), ShipHelm.countBlocks(level, ship)));
    }

    /** The capstan: lets go or weighs the anchor of the ship it stands on, by the helm's own rules. */
    public static void capstan(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Component title = Component.translatable("neroships.capstan.title");
        Optional<ShipRecord> found = ShipAccess.shipAt(level, pos);
        if (found.isEmpty()) {
            ShipNotices.info(player, title, Component.translatable("neroships.capstan.land"));
            return;
        }
        ShipRecord ship = found.get();
        if (!ShipAccess.mayPilot(player, ship)) {
            ShipNotices.refused(player, "neroships.refuse.pilot");
            return;
        }
        boolean weighing = ship.anchored();
        ShipHelm.Outcome out = weighing ? ShipHelm.weigh(player, ship) : ShipHelm.anchor(player, ship);
        if (out.ok()) {
            if (!weighing) {                 // weighing sends its own notice
                ShipNotices.info(player, title, out.status());
            }
        } else {
            ShipNotices.warn(player, Component.translatable("neroships.notice.not_allowed"), out.status());
        }
    }
}
