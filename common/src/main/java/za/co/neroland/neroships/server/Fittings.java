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
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * What the deck fittings tell the player who uses them: the binnacle's heading, the depth sounder's water, the chart
 * table's ship and the anchor of the capstan and the Anchor block. Every answer is a notice for that player alone, built on the server; none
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

    /**
     * The depth sounder: aboard, the water under the ship's keel at the sounder (the water's depth less the ship's
     * draft, measured from the keel at rest, so the bob does not change the reading); on land, the water under the
     * sounder.
     */
    public static void depth(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Component title = Component.translatable("neroships.depth.title");
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        if (body == null) {
            BlockPos start = pos.below();
            Soundings.Depth depth = Soundings.sound(i -> under(level, start.below(i)), Soundings.MAX_DEPTH);
            ShipNotices.info(player, title, switch (depth.end()) {
                case UNLOADED -> Component.translatable("neroships.depth.unloaded", depth.blocks());
                case TOO_DEEP -> Component.translatable("neroships.depth.deep", Soundings.MAX_DEPTH);
                case BOTTOM -> depth.blocks() == 0 ? Component.translatable("neroships.depth.dry.block")
                        : Component.translatable("neroships.depth.block", depth.blocks());
            });
            return;
        }
        Point3 keel = PlotSpace.toWorld(body.transform(), body.plotOrigin(),
                new Point3(pos.getX() + 0.5, body.plotOrigin().y(), pos.getZ() + 0.5));
        double keelY = keel.y();
        Optional<ShipRecord> ship = ShipStore.get(level.getServer()).ship(body.shipId());
        if (ship.isPresent()) {               // the body is drawn raised by the bob; sound from the keel at rest
            keelY -= ShipSailing.presented(ship.get(), level.getGameTime()).y() - ShipSailing.pose(ship.get()).y();
        }
        BlockPos start = BlockPos.containing(keel.x(), Mth.floor(keelY - 1.0E-3), keel.z());
        Soundings.Depth depth = Soundings.sound(i -> under(level, start.below(i)), Soundings.MAX_DEPTH);
        double clear = Soundings.underKeel(keelY, start.getY(), depth);
        ShipNotices.info(player, title, switch (depth.end()) {
            case UNLOADED -> Component.translatable("neroships.depth.unloaded", depth.blocks());
            case TOO_DEEP -> Component.translatable("neroships.depth.deep", Soundings.MAX_DEPTH);
            case BOTTOM -> clear <= 0 ? Component.translatable("neroships.depth.dry.keel")
                    : Component.translatable("neroships.depth.keel", Soundings.format(clear));
        });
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

    /**
     * The chart table: the Star Chart of a ship with a Star Drive, for those who may see her route; otherwise the name
     * and size of the ship it stands on.
     */
    public static void chart(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Component title = Component.translatable("neroships.chart.title");
        Optional<ShipRecord> found = ShipAccess.shipAt(level, pos);
        if (found.isEmpty()) {
            ShipNotices.info(player, title, Component.translatable("neroships.chart.land"));
            return;
        }
        ShipRecord ship = found.get();
        if (StarTravel.fitted(ship) && Voyages.maySee(player, ship)) {
            ShipHelm.openScreen(player, ship, pos, true);
            return;
        }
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
        letGoOrWeigh(player, ship, title);
    }

    /**
     * The Anchor block: aboard an afloat ship it lets go or weighs her anchor exactly like the capstan. Returns false
     * on land, where it does nothing.
     */
    public static boolean anchor(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Optional<ShipRecord> found = ShipAccess.shipAt(level, pos);
        if (found.isEmpty()) {
            return false;
        }
        ShipRecord ship = found.get();
        if (!ShipAccess.mayPilot(player, ship)) {
            ShipNotices.refused(player, "neroships.refuse.pilot");
            return true;
        }
        letGoOrWeigh(player, ship, Component.translatable("neroships.capstan.title"));
        return true;
    }

    private static void letGoOrWeigh(ServerPlayer player, ShipRecord ship, Component title) {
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
