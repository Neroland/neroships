package za.co.neroland.neroships.network;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.berth.BerthState;
import za.co.neroland.neroships.ship.crew.ShipNames;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.star.StarChart;
import za.co.neroland.neroships.ship.voyage.CargoOrder;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * The payloads on {@code neroships:main}. The ship payloads go only to a player who tracks the ship (see
 * {@code server.ShipTracking}); the pilot panel only to the pilot; a notice only to the player it is for. No payload
 * carries a UUID. {@link HelmView} is the one that carries player names: the names on a ship's lists, resolved when
 * it is sent and only to a viewer who may manage the ship (and the owner's name only to the ship's own people).
 * Serverbound ones carry a ship id, input flags or one helm-screen edit, and the server checks each against the
 * sender.
 */
public final class ShipPayloads {

    private ShipPayloads() {
    }

    //? if >=1.20.5 {
    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path));
    }
    //?} else {
    /*// Before 1.20.5 a payload type (Core's LegacyPayload.Type) also names its class (a rename adds it at each TYPE).
    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path, Class<T> payloadClass) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path),
                payloadClass);
    }
    *///?}

    static void writeCell(FriendlyByteBuf b, Cell c) {
        b.writeVarInt(c.x());
        b.writeVarInt(c.y());
        b.writeVarInt(c.z());
    }

    static Cell readCell(FriendlyByteBuf b) {
        return new Cell(b.readVarInt(), b.readVarInt(), b.readVarInt());
    }

    static void writePose(FriendlyByteBuf b, ShipPose p) {
        b.writeDouble(p.x());
        b.writeDouble(p.y());
        b.writeDouble(p.z());
        b.writeDouble(p.yaw());
    }

    static ShipPose readPose(FriendlyByteBuf b) {
        return new ShipPose(b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble());
    }

    // ---- clientbound ------------------------------------------------------------------------------------------

    /**
     * Start of tracking: everything the client needs to draw ship {@code shipId}. Its blocks follow as an ordinary
     * chunk once the client answers with {@link ShipReady}.
     *
     * @param plotOrigin world cell of ship-space (0, 0, 0)
     * @param size       the stored hull's extent
     * @param helm       the helm cell in ship space (the pivot is its centre)
     * @param pose       where the pivot is and the yaw
     */
    public record ShipTrack(int shipId, Cell plotOrigin, Cell size, Cell helm, ShipPose pose)
            implements CustomPacketPayload {
        public static final Type<ShipTrack> TYPE = payloadType("ship_track");
        public static final StreamCodec<FriendlyByteBuf, ShipTrack> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.shipId);
                    writeCell(b, p.plotOrigin);
                    writeCell(b, p.size);
                    writeCell(b, p.helm);
                    writePose(b, p.pose);
                },
                b -> new ShipTrack(b.readVarInt(), readCell(b), readCell(b), readCell(b), readPose(b)));

        @Override
        public Type<ShipTrack> type() {
            return TYPE;
        }
    }

    /** A tracked ship's new pose (at most one per ship per server tick). */
    public record ShipMove(int shipId, ShipPose pose) implements CustomPacketPayload {
        public static final Type<ShipMove> TYPE = payloadType("ship_move");
        public static final StreamCodec<FriendlyByteBuf, ShipMove> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.shipId);
                    writePose(b, p.pose);
                },
                b -> new ShipMove(b.readVarInt(), readPose(b)));

        @Override
        public Type<ShipMove> type() {
            return TYPE;
        }
    }

    /** End of tracking: the client forgets the ship (out of range, moored, or the player left the dimension). */
    public record ShipForget(int shipId) implements CustomPacketPayload {
        public static final Type<ShipForget> TYPE = payloadType("ship_forget");
        public static final StreamCodec<FriendlyByteBuf, ShipForget> STREAM_CODEC = StreamCodec.of(
                (b, p) -> b.writeVarInt(p.shipId), b -> new ShipForget(b.readVarInt()));

        @Override
        public Type<ShipForget> type() {
            return TYPE;
        }
    }

    /**
     * A tracked ship's name, sent when tracking starts and whenever it changes; empty for an unnamed ship. The name is
     * world data (the owner chose it, cleaned by {@code ShipNames}); no player is named. A ship plaque aboard shows it.
     */
    public record ShipName(int shipId, String name) implements CustomPacketPayload {
        public static final Type<ShipName> TYPE = payloadType("ship_name");
        public static final StreamCodec<FriendlyByteBuf, ShipName> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.shipId);
                    b.writeUtf(p.name, ShipNames.MAX_LENGTH);
                }, b -> new ShipName(b.readVarInt(), b.readUtf(ShipNames.MAX_LENGTH)));

        public ShipName {
            name = name == null ? "" : name;
        }

        @Override
        public Type<ShipName> type() {
            return TYPE;
        }
    }

    /**
     * A seat of another mod in use aboard a tracked ship: the entity somebody rides, and its point in the ship's plot, so
     * that this client keeps it on the ship as it shows her. Sent once to each player who tracks the ship.
     */
    public record SeatAboard(int entityId, int shipId, Point3 plot) implements CustomPacketPayload {
        public static final Type<SeatAboard> TYPE = payloadType("seat_aboard");
        public static final StreamCodec<FriendlyByteBuf, SeatAboard> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.entityId);
                    b.writeVarInt(p.shipId);
                    b.writeDouble(p.plot.x());
                    b.writeDouble(p.plot.y());
                    b.writeDouble(p.plot.z());
                }, b -> new SeatAboard(b.readVarInt(), b.readVarInt(),
                        new Point3(b.readDouble(), b.readDouble(), b.readDouble())));

        @Override
        public Type<SeatAboard> type() {
            return TYPE;
        }
    }

    /**
     * The cracked and holed blocks of a tracked ship's hull, all of them, and the ship a grapple line ties her to (or 0),
     * sent when tracking starts and on a change.
     */
    public record HullMarks(int shipId, HullDamage damage, int tied) implements CustomPacketPayload {
        public static final Type<HullMarks> TYPE = payloadType("hull_marks");
        public static final StreamCodec<FriendlyByteBuf, HullMarks> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.shipId);
                    b.writeVarInt(p.tied);
                    b.writeVarInt(p.damage.marks().size());
                    for (HullDamage.Mark m : p.damage.marks().values()) {
                        b.writeVarInt(m.cell().x());
                        b.writeVarInt(m.cell().y());
                        b.writeVarInt(m.cell().z());
                        b.writeBoolean(m.hole());
                    }
                }, b -> {
                    int ship = b.readVarInt();
                    int tied = b.readVarInt();
                    int n = b.readVarInt();
                    if (n < 0 || n > HullDamage.MAX_MARKS) {
                        throw new IllegalArgumentException("Too many hull marks: " + n);
                    }
                    List<HullDamage.Mark> marks = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        marks.add(new HullDamage.Mark(new Cell(b.readVarInt(), b.readVarInt(), b.readVarInt()), 1,
                                b.readBoolean()));
                    }
                    return new HullMarks(ship, HullDamage.of(marks), tied);
                });

        @Override
        public Type<HullMarks> type() {
            return TYPE;
        }
    }

    /** Which ship the receiving player now pilots; {@code 0} when none. */
    public record PilotState(int shipId) implements CustomPacketPayload {
        public static final Type<PilotState> TYPE = payloadType("pilot_state");
        public static final StreamCodec<FriendlyByteBuf, PilotState> STREAM_CODEC = StreamCodec.of(
                (b, p) -> b.writeVarInt(p.shipId), b -> new PilotState(b.readVarInt()));

        @Override
        public Type<PilotState> type() {
            return TYPE;
        }
    }

    /**
     * Where a berth lies on the water: to a pilot, the place their ship would take in the berth it is near and how far
     * it still has to go; to someone with a Berth Marker's screen open, the whole berth ({@code shipId} 0). It lasts
     * {@code ticks} on the client. Block positions of the marker the receiver is at or near; no player.
     */
    public record BerthGuide(int shipId, BerthState state, String name, int minX, int minZ, int maxX, int maxZ,
            double y, Heading bow, float ahead, float side, float turn, float up,
            int ticks) implements CustomPacketPayload {
        public static final Type<BerthGuide> TYPE = payloadType("berth_guide");
        public static final StreamCodec<FriendlyByteBuf, BerthGuide> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.shipId);
                    b.writeByte(p.state.ordinal());
                    b.writeUtf(p.name, 64);
                    b.writeInt(p.minX);
                    b.writeInt(p.minZ);
                    b.writeInt(p.maxX);
                    b.writeInt(p.maxZ);
                    b.writeDouble(p.y);
                    b.writeByte(p.bow.ordinal());
                    b.writeFloat(p.ahead);
                    b.writeFloat(p.side);
                    b.writeFloat(p.turn);
                    b.writeFloat(p.up);
                    b.writeVarInt(p.ticks);
                },
                b -> new BerthGuide(b.readVarInt(), BerthState.byIndex(b.readUnsignedByte()), b.readUtf(64),
                        b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readDouble(),
                        Heading.values()[b.readUnsignedByte() & 3], b.readFloat(), b.readFloat(), b.readFloat(),
                        b.readFloat(), b.readVarInt()));

        @Override
        public Type<BerthGuide> type() {
            return TYPE;
        }
    }

    /**
     * The course on the pilot panel: the next stop's name (possibly empty), and how to get there. Not {@code set}:
     * nothing to show.
     *
     * @param distance blocks to it, 0 when it is in another world
     * @param bearing  its bearing in degrees from north
     * @param world    the other world it is in, a lang key; empty when it is in this one
     * @param climb    for another world, how far she still climbs before she can leave for it; {@code -1} without a
     *                 Star Drive aboard
     */
    public record PilotCourse(boolean set, String name, float distance, float bearing, String world, int climb) {
        public static final PilotCourse NONE = new PilotCourse(false, "", 0f, 0f, "", 0);

        static void write(FriendlyByteBuf b, PilotCourse c) {
            b.writeBoolean(c.set);
            if (c.set) {
                b.writeUtf(c.name, 64);
                b.writeFloat(c.distance);
                b.writeFloat(c.bearing);
                b.writeUtf(c.world, HelmStars.MAX_NAME);
                b.writeVarInt(c.climb + 1);
            }
        }

        static PilotCourse read(FriendlyByteBuf b) {
            return b.readBoolean() ? new PilotCourse(true, b.readUtf(64), b.readFloat(), b.readFloat(),
                    b.readUtf(HelmStars.MAX_NAME), b.readVarInt() - 1) : NONE;
        }
    }

    /**
     * The flight part of the pilot panel, for a ship with Lift Drives. Not {@code set}: nothing to show.
     *
     * @param altitude  the keel's height, a whole block
     * @param clearance blocks between the keel and the ground or water under it, {@code -1} for none in sight
     * @param energy    the drives' charge in percent
     * @param lift      tonnes the drives hold up together
     */
    public record PilotFlight(boolean set, Flight.Phase phase, int altitude, int clearance, int energy, int lift) {
        public static final PilotFlight NONE = new PilotFlight(false, Flight.Phase.WATER, 0, 0, 0, 0);

        static void write(FriendlyByteBuf b, PilotFlight f) {
            b.writeBoolean(f.set);
            if (f.set) {
                b.writeByte(f.phase.ordinal());
                b.writeVarInt(f.altitude);
                b.writeVarInt(f.clearance);
                b.writeVarInt(f.energy);
                b.writeVarInt(f.lift);
            }
        }

        static PilotFlight read(FriendlyByteBuf b) {
            if (!b.readBoolean()) {
                return NONE;
            }
            Flight.Phase[] phases = Flight.Phase.values();
            return new PilotFlight(true, phases[Math.min(b.readUnsignedByte(), phases.length - 1)], b.readVarInt(),
                    b.readVarInt(), b.readVarInt(), b.readVarInt());
        }
    }

    /**
     * A ship's Deck Cannons as her pilot sees them.
     *
     * @param aboard    how many she has; 0 when she carries none
     * @param port      how many stand loaded to port
     * @param starboard how many stand loaded to starboard
     */
    public record PilotGuns(int aboard, int port, int starboard) {
        public static final PilotGuns NONE = new PilotGuns(0, 0, 0);

        public boolean set() {
            return aboard > 0;
        }

        static void write(FriendlyByteBuf b, PilotGuns g) {
            b.writeVarInt(g.aboard);
            b.writeVarInt(g.port);
            b.writeVarInt(g.starboard);
        }

        static PilotGuns read(FriendlyByteBuf b) {
            return new PilotGuns(b.readVarInt(), b.readVarInt(), b.readVarInt());
        }
    }

    /**
     * The pilot panel, sent to the pilot a few times a second.
     *
     * @param throttle the telegraph step's ordinal ({@code ship.motion.Throttle})
     * @param anchor   {@value #UNDER_WAY} under way, {@value #ANCHORING} anchor waiting for the ship to stop,
     *                 {@value #ANCHORED} at anchor
     * @param speed    blocks per second along the bow (negative astern)
     * @param bearing  the bow's bearing, clockwise degrees from north
     * @param course   the way to the next stop
     * @param flight   height and energy, for a ship that flies
     * @param guns     the ship's Deck Cannons
     */
    public record PilotHud(int shipId, int throttle, int anchor, float speed, float bearing, PilotCourse course,
            PilotFlight flight, PilotGuns guns) implements CustomPacketPayload {
        public static final int UNDER_WAY = 0;
        public static final int ANCHORING = 1;
        public static final int ANCHORED = 2;
        public static final Type<PilotHud> TYPE = payloadType("pilot_hud");
        public static final StreamCodec<FriendlyByteBuf, PilotHud> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.shipId);
                    b.writeByte(p.throttle);
                    b.writeByte(p.anchor);
                    b.writeFloat(p.speed);
                    b.writeFloat(p.bearing);
                    PilotCourse.write(b, p.course);
                    PilotFlight.write(b, p.flight);
                    PilotGuns.write(b, p.guns);
                },
                b -> new PilotHud(b.readVarInt(), b.readUnsignedByte(), b.readUnsignedByte(), b.readFloat(),
                        b.readFloat(), PilotCourse.read(b), PilotFlight.read(b), PilotGuns.read(b)));

        @Override
        public Type<PilotHud> type() {
            return TYPE;
        }
    }

    /**
     * A one-shot notice for the HUD notification stack (launched, anchored, moored, blocked, not allowed).
     *
     * @param tone {@value #INFO}, {@value #GOOD} or {@value #WARN} (the card's accent)
     */
    public record ShipNotice(Component title, Component body, int tone) implements CustomPacketPayload {
        public static final int INFO = 0;
        public static final int GOOD = 1;
        public static final int WARN = 2;
        public static final Type<ShipNotice> TYPE = payloadType("ship_notice");
        public static final StreamCodec<FriendlyByteBuf, ShipNotice> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(b, p.title);
                    ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(b, p.body);
                    b.writeByte(p.tone);
                },
                b -> new ShipNotice(ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(b),
                        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(b), b.readUnsignedByte()));

        @Override
        public Type<ShipNotice> type() {
            return TYPE;
        }
    }

    /**
     * A tracked ship's weight, sent when tracking starts and whenever it changes: what the client needs to bob the ship
     * exactly as the server does (the bob is a function of the ship id, its weight and the level's game time, so no
     * per-tick packet is needed) and what the pilot panel shows.
     *
     * @param tonnes  the ship's weight in tonnes, with the server's multiplier
     * @param draft   how deep it floats, in blocks (the target draft; the pose eases towards it)
     * @param blocks  how many blocks were counted
     * @param flags   {@code ShipBuoy.*} bits
     * @param bobbing   the server's {@code shipBobbing} (0 still, 1 the full bob)
     * @param surface   the world height of the water's surface it floats on, NaN when not known or not afloat on water
     * @param waterline that surface in ship space (its draft plus however far it sank), for the water aboard
     * @param flood     water aboard through a breach, cubic blocks (0 for a dry hull)
     */
    public record ShipBuoy(int shipId, double tonnes, float draft, int blocks, int flags, float bobbing,
            float surface, float waterline, float flood) implements CustomPacketPayload {
        public static final int OVERLOADED = 1;
        /** Water is coming in through a breach. */
        public static final int FLOODING = 2;
        /** The ship is going down, or lies sunk. */
        public static final int SINKING = 4;
        public static final Type<ShipBuoy> TYPE = payloadType("ship_buoy");
        public static final StreamCodec<FriendlyByteBuf, ShipBuoy> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.shipId);
                    b.writeDouble(p.tonnes);
                    b.writeFloat(p.draft);
                    b.writeVarInt(p.blocks);
                    b.writeByte(p.flags);
                    b.writeFloat(p.bobbing);
                    b.writeFloat(p.surface);
                    b.writeFloat(p.waterline);
                    b.writeFloat(p.flood);
                },
                b -> new ShipBuoy(b.readVarInt(), b.readDouble(), b.readFloat(), b.readVarInt(), b.readUnsignedByte(),
                        b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat()));

        public boolean overloaded() {
            return (flags & OVERLOADED) != 0;
        }

        public boolean flooding() {
            return (flags & FLOODING) != 0;
        }

        public boolean sinking() {
            return (flags & SINKING) != 0;
        }

        @Override
        public Type<ShipBuoy> type() {
            return TYPE;
        }
    }

    /**
     * What the helm screen shows, sent when it opens, after every change and while it stays open.
     *
     * @param containerId the open helm menu this is for
     * @param flags       {@code HelmView.*} bits: what the ship is and what the viewer may do
     * @param role        the viewer's {@code ship.crew.Role} ordinal
     * @param blocks      how many blocks the ship has
     * @param tonnes      the ship's weight in tonnes (0 when not yet counted)
     * @param draft       how deep it floats, in blocks (0 when not yet counted)
     * @param ownerName   the owner's name, only for the ship's own people and operators (else empty)
     * @param captains    the captains' names, only for a viewer who may manage the ship
     * @param crew        the crew's names, only for a viewer who may manage the ship
     * @param status      the last action's outcome for this viewer (may be empty)
     */
    public record HelmView(int containerId, int shipId, String name, int flags, int role, int blocks, Cell size,
            float tonnes, float draft, String ownerName, List<String> captains, List<String> crew, Component status)
            implements CustomPacketPayload {
        public static final int OWNED = 1;
        public static final int PUBLIC_BOARDING = 2;
        public static final int ANCHORED = 4;
        public static final int ANCHORING = 8;
        public static final int PILOTED = 16;
        public static final int YOU_PILOT = 32;
        public static final int CAN_COMMAND = 64;
        public static final int CAN_MANAGE = 128;
        public static final int CAN_CLAIM = 256;
        /** The ship is heavier than its hull can float: it rides at its deepest draft and sails at half speed. */
        public static final int OVERLOADED = 512;
        /** Water is coming in through a breach in the hull. */
        public static final int FLOODING = 1024;
        /** The ship is going down, or lies sunk. */
        public static final int SINKING = 2048;
        /** The ship sails in peace: nothing comes for her and her guns are silent. */
        public static final int PEACEFUL = 4096;
        /** The server has dangerous seas, so sailing in peace makes a difference. */
        public static final int DANGEROUS_SEAS = 8192;
        /** Longest name the view carries. */
        static final int MAX_NAME = 128;
        /** Most names in one list. */
        static final int MAX_NAMES = 64;

        public static final Type<HelmView> TYPE = payloadType("helm_view");
        public static final StreamCodec<FriendlyByteBuf, HelmView> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.containerId);
                    b.writeVarInt(p.shipId);
                    b.writeUtf(p.name, MAX_NAME);
                    b.writeVarInt(p.flags);
                    b.writeByte(p.role);
                    b.writeVarInt(p.blocks);
                    writeCell(b, p.size);
                    b.writeFloat(p.tonnes);
                    b.writeFloat(p.draft);
                    b.writeUtf(p.ownerName, MAX_NAME);
                    writeNames(b, p.captains);
                    writeNames(b, p.crew);
                    ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(b, p.status);
                },
                b -> new HelmView(b.readVarInt(), b.readVarInt(), b.readUtf(MAX_NAME), b.readVarInt(),
                        b.readUnsignedByte(), b.readVarInt(), readCell(b), b.readFloat(), b.readFloat(),
                        b.readUtf(MAX_NAME), readNames(b),
                        readNames(b), ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(b)));

        public boolean has(int flag) {
            return (flags & flag) != 0;
        }

        @Override
        public Type<HelmView> type() {
            return TYPE;
        }
    }

    /**
     * One berth on the helm screen's Route page: its name (possibly empty), blocks to it and its bearing from north,
     * and whether its marker is known to be gone. {@code world} is the other world it is in (a lang key), where there
     * is no distance; empty when it is in this one.
     */
    public record RouteStop(String name, float distance, float bearing, String world, boolean gone,
            CargoOrder cargo) {
        static void write(FriendlyByteBuf b, RouteStop s) {
            b.writeUtf(s.name, 64);
            b.writeFloat(s.distance);
            b.writeFloat(s.bearing);
            b.writeUtf(s.world, HelmStars.MAX_NAME);
            b.writeBoolean(s.gone);
            b.writeByte(s.cargo.ordinal());
        }

        static RouteStop read(FriendlyByteBuf b) {
            return new RouteStop(b.readUtf(64), b.readFloat(), b.readFloat(), b.readUtf(HelmStars.MAX_NAME),
                    b.readBoolean(), CargoOrder.byIndex(b.readByte()));
        }
    }

    /**
     * The helm screen's Route page, sent with {@link HelmView} to a viewer who may see the ship's route. No position:
     * each berth is a distance and a bearing from the ship.
     *
     * @param docked whether the ship lies in a berth now, which is then {@code berth} (its name, possibly empty)
     * @param course the stop she is heading for, or {@code Voyage.NONE} or {@code Voyage.HOME}
     * @param freight shipments of colony freight aboard
     */
    public record HelmRoute(int containerId, boolean docked, String berth, int course, Optional<RouteStop> home,
            List<RouteStop> stops, int freight) implements CustomPacketPayload {
        public static final Type<HelmRoute> TYPE = payloadType("helm_route");
        public static final StreamCodec<FriendlyByteBuf, HelmRoute> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.containerId);
                    b.writeBoolean(p.docked);
                    b.writeUtf(p.berth, 64);
                    b.writeByte(p.course);
                    b.writeBoolean(p.home.isPresent());
                    p.home.ifPresent(h -> RouteStop.write(b, h));
                    b.writeByte(p.stops.size());
                    p.stops.forEach(s -> RouteStop.write(b, s));
                    b.writeVarInt(p.freight);
                },
                b -> {
                    int id = b.readVarInt();
                    boolean docked = b.readBoolean();
                    String berth = b.readUtf(64);
                    int course = b.readByte();
                    Optional<RouteStop> home = b.readBoolean() ? Optional.of(RouteStop.read(b)) : Optional.empty();
                    int n = b.readUnsignedByte();
                    if (n > Voyage.MAX_STOPS) {
                        throw new IllegalArgumentException("too many stops: " + n);
                    }
                    List<RouteStop> stops = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        stops.add(RouteStop.read(b));
                    }
                    return new HelmRoute(id, docked, berth, course, home, List.copyOf(stops), b.readVarInt());
                });

        @Override
        public Type<HelmRoute> type() {
            return TYPE;
        }
    }

    static void writeNames(FriendlyByteBuf b, List<String> names) {
        int n = Math.min(names.size(), HelmView.MAX_NAMES);
        b.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            b.writeUtf(names.get(i), HelmView.MAX_NAME);
        }
    }

    static List<String> readNames(FriendlyByteBuf b) {
        int n = b.readVarInt();
        if (n < 0 || n > HelmView.MAX_NAMES) {
            throw new IllegalArgumentException("too many names: " + n);
        }
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            out.add(b.readUtf(HelmView.MAX_NAME));
        }
        return List.copyOf(out);
    }

    // ---- serverbound ------------------------------------------------------------------------------------------

    /** The client has registered a tracked ship and is ready for its blocks. */
    public record ShipReady(int shipId) implements CustomPacketPayload {
        public static final Type<ShipReady> TYPE = payloadType("ship_ready");
        public static final StreamCodec<FriendlyByteBuf, ShipReady> STREAM_CODEC = StreamCodec.of(
                (b, p) -> b.writeVarInt(p.shipId), b -> new ShipReady(b.readVarInt()));

        @Override
        public Type<ShipReady> type() {
            return TYPE;
        }
    }

    /** The pilot's held movement keys, as {@code ship.motion.Steering} input flags. Sent when they change. */
    public record PilotInput(int flags) implements CustomPacketPayload {
        public static final Type<PilotInput> TYPE = payloadType("pilot_input");
        public static final StreamCodec<FriendlyByteBuf, PilotInput> STREAM_CODEC = StreamCodec.of(
                (b, p) -> b.writeByte(p.flags), b -> new PilotInput(b.readUnsignedByte()));

        @Override
        public Type<PilotInput> type() {
            return TYPE;
        }
    }

    /**
     * The helm screen's Ferry page, sent with {@link HelmRoute}. Passengers and tickets are counts; nobody is named.
     *
     * @param open     whether the owner has opened the ship to passengers
     * @param running  whether she carries them now (open, owned, visitors allowed, two stops)
     * @param maxFare  the server's highest fare (0: every ferry is free)
     * @param currency whether the server has credits to pay with
     * @param bound    whether she has a course, which is then {@code next} (its name, possibly empty)
     * @param choice   whether the viewer may choose who the fares go to: only ever true for her owner
     * @param company  the company the fares go to (empty: the owner), sent only with {@code choice}
     */
    public record HelmFerry(int containerId, boolean open, boolean running, int fare, int maxFare, boolean currency,
            boolean bound, String next, int passengers, int tickets, boolean choice, String company)
            implements CustomPacketPayload {
        public static final Type<HelmFerry> TYPE = payloadType("helm_ferry");
        public static final StreamCodec<FriendlyByteBuf, HelmFerry> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.containerId);
                    b.writeBoolean(p.open);
                    b.writeBoolean(p.running);
                    b.writeVarInt(p.fare);
                    b.writeVarInt(p.maxFare);
                    b.writeBoolean(p.currency);
                    b.writeBoolean(p.bound);
                    b.writeUtf(p.next, 64);
                    b.writeVarInt(p.passengers);
                    b.writeVarInt(p.tickets);
                    b.writeBoolean(p.choice);
                    b.writeUtf(p.company, 64);
                },
                b -> new HelmFerry(b.readVarInt(), b.readBoolean(), b.readBoolean(), b.readVarInt(), b.readVarInt(),
                        b.readBoolean(), b.readBoolean(), b.readUtf(64), b.readVarInt(), b.readVarInt(), b.readBoolean(),
                        b.readUtf(64)));

        @Override
        public Type<HelmFerry> type() {
            return TYPE;
        }
    }

    /**
     * The helm screen's Star Chart: what the Star Drives hold, and the sky with the worlds they reach. Sent only to
     * the ship's own people, and only for a ship with a Star Drive. No position: a body is its name and its orbit.
     *
     * @param state  {@code StarTravel.State}'s ordinal
     * @param value  blocks still to climb, or seconds to the departure
     * @param charge what the Star Drives hold, in percent
     * @param cost   what one journey takes, in percent of what they can hold
     * @param bound  the name of the world she is about to leave for (empty: none), as in {@link StarChart.Body}
     * @param front  whether the chart was opened from a Chart Table, so the screen shows it first
     */
    public record HelmStars(int containerId, int state, int value, int charge, int cost, String bound,
            boolean boundLiteral, boolean front, List<StarChart.Body> bodies) implements CustomPacketPayload {
        /** The longest name or key of a world. */
        static final int MAX_NAME = 128;

        public HelmStars {
            bodies = List.copyOf(bodies);
        }

        private static void write(FriendlyByteBuf b, StarChart.Body body) {
            b.writeUtf(body.name(), MAX_NAME);
            b.writeBoolean(body.literal());
            b.writeByte(body.kind().ordinal());
            b.writeVarInt(body.parent() + 1);
            b.writeVarInt(body.orbit());
            b.writeByte(body.size());
            b.writeByte(body.status().ordinal());
            b.writeUtf(body.key(), MAX_NAME);
            b.writeBoolean(body.airless());
            b.writeByte(body.stops());
            b.writeBoolean(body.next());
        }

        private static StarChart.Body body(FriendlyByteBuf b) {
            return new StarChart.Body(b.readUtf(MAX_NAME), b.readBoolean(),
                    StarChart.Kind.values()[Math.min(b.readUnsignedByte(), StarChart.Kind.values().length - 1)],
                    b.readVarInt() - 1, b.readVarInt(), b.readUnsignedByte(),
                    StarChart.Status.values()[Math.min(b.readUnsignedByte(), StarChart.Status.values().length - 1)],
                    b.readUtf(MAX_NAME), b.readBoolean(), b.readUnsignedByte(), b.readBoolean());
        }

        public static final Type<HelmStars> TYPE = payloadType("helm_stars");
        public static final StreamCodec<FriendlyByteBuf, HelmStars> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.containerId);
                    b.writeVarInt(p.state);
                    b.writeVarInt(p.value);
                    b.writeVarInt(p.charge);
                    b.writeVarInt(p.cost);
                    b.writeUtf(p.bound, MAX_NAME);
                    b.writeBoolean(p.boundLiteral);
                    b.writeBoolean(p.front);
                    b.writeVarInt(p.bodies.size());
                    p.bodies.forEach(body -> write(b, body));
                },
                b -> {
                    int container = b.readVarInt();
                    int state = b.readVarInt();
                    int value = b.readVarInt();
                    int charge = b.readVarInt();
                    int cost = b.readVarInt();
                    String bound = b.readUtf(MAX_NAME);
                    boolean literal = b.readBoolean();
                    boolean front = b.readBoolean();
                    int n = b.readVarInt();
                    if (n < 0 || n > StarChart.MAX_BODIES) {
                        throw new IllegalArgumentException("too many bodies: " + n);
                    }
                    List<StarChart.Body> bodies = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        bodies.add(body(b));
                    }
                    return new HelmStars(container, state, value, charge, cost, bound, literal, front, bodies);
                });

        @Override
        public Type<HelmStars> type() {
            return TYPE;
        }
    }

    /**
     * One edit on the open helm screen: rename, add a captain or crew member by an online player's name, or remove one
     * by their place on the list; or a change to the ship's home berth, route or ferry service, or an order to
     * another world. The server
     * re-checks the open menu, the ship, the sender's rights and its rate limit.
     *
     * @param op    {@code HelmEdit.*}
     * @param index the list place for a removal; the stop for {@link #REMOVE_STOP} and {@link #SET_COURSE}, where
     *              {@code Voyage.HOME} is the home berth and {@code Voyage.NONE} clears the course
     * @param text  the new name, or the player name to add or the world to
     *              set off for (at most {@value #MAX_TEXT} characters)
     */
    public record HelmEdit(int containerId, int op, int index, String text) implements CustomPacketPayload {
        public static final int RENAME = 0;
        public static final int ADD_CAPTAIN = 1;
        public static final int ADD_CREW = 2;
        public static final int REMOVE_CAPTAIN = 3;
        public static final int REMOVE_CREW = 4;
        /** The berth the ship lies in becomes its home berth. */
        public static final int SET_HOME = 5;
        /** The berth the ship lies in joins the end of its route. */
        public static final int ADD_STOP = 6;
        public static final int REMOVE_STOP = 7;
        public static final int SET_COURSE = 8;
        /** Opens the ship to passengers ({@code index} 1) or closes it (0). */
        public static final int FERRY_OPEN = 9;
        /** Sets the fare to {@code index} credits. */
        public static final int FERRY_FARE = 10;
        /** Steps the cargo order of the stop at {@code index} (or {@code Voyage.HOME}) to the next one. */
        public static final int STOP_CARGO = 11;
        /** Sets off for the world whose key is {@code text} (the Star Chart). */
        public static final int STAR_GO = 12;
        /** Calls a journey off while it counts down. */
        public static final int STAR_STAY = 13;
        /** The fares go to the next of the owner's companies, or back to the owner. */
        public static final int FERRY_PAYEE = 14;
        public static final int MAX_TEXT = 64;
        public static final Type<HelmEdit> TYPE = payloadType("helm_edit");
        public static final StreamCodec<FriendlyByteBuf, HelmEdit> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeVarInt(p.containerId);
                    b.writeByte(p.op);
                    b.writeVarInt(p.index);
                    b.writeUtf(p.text, MAX_TEXT);
                },
                b -> new HelmEdit(b.readVarInt(), b.readUnsignedByte(), b.readVarInt(), b.readUtf(MAX_TEXT)));

        @Override
        public Type<HelmEdit> type() {
            return TYPE;
        }
    }

    /** One marked cell of a launch preview; {@code mark} is the ordinal of {@code server.LaunchSurvey.Mark}. */
    public record MarkedCell(Cell cell, int mark) {
    }

    /**
     * Clientbound: what would sail from the helm at {@code helm}, for the one player previewing it. The hull is
     * {@code runs} ({@code ship.hull.CellRuns}) over the box at {@code min}; {@code waterline} is NaN without water and
     * {@code under} the water left under the keel; {@code changed} says something is cut or trimmed off; {@code show}
     * asks the client to open the panel. A hull with {@code blockers} cannot launch.
     */
    public record LaunchView(Cell helm, Cell min, Cell size, int[] runs, int bow, double waterline, double draft,
            double under, double tonnes, int blocks, boolean changed, List<Component> blockers,
            List<Component> warnings, List<MarkedCell> marks, boolean show) implements CustomPacketPayload {
        public static final Type<LaunchView> TYPE = payloadType("launch_view");
        public static final StreamCodec<FriendlyByteBuf, LaunchView> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    writeCell(b, p.helm);
                    writeCell(b, p.min);
                    writeCell(b, p.size);
                    b.writeVarIntArray(p.runs);
                    b.writeByte(p.bow);
                    b.writeDouble(p.waterline);
                    b.writeDouble(p.draft);
                    b.writeDouble(p.under);
                    b.writeDouble(p.tonnes);
                    b.writeVarInt(p.blocks);
                    b.writeBoolean(p.changed);
                    writeLines(b, p.blockers);
                    writeLines(b, p.warnings);
                    b.writeVarInt(p.marks.size());
                    for (MarkedCell m : p.marks) {
                        writeCell(b, m.cell());
                        b.writeByte(m.mark());
                    }
                    b.writeBoolean(p.show);
                },
                b -> new LaunchView(readCell(b), readCell(b), readCell(b), b.readVarIntArray(), b.readUnsignedByte(),
                        b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readVarInt(),
                        b.readBoolean(), readLines(b), readLines(b), readMarks(b), b.readBoolean()));

        /** Whether nothing stops the launch. */
        public boolean ready() {
            return blockers.isEmpty();
        }

        /** This view, asking the client to open its panel. */
        public LaunchView showing() {
            return new LaunchView(helm, min, size, runs, bow, waterline, draft, under, tonnes, blocks, changed,
                    blockers, warnings, marks, true);
        }

        /** Whether both would launch the same blocks, bow and warnings; the weight of a chest filled since is let pass. */
        public boolean sameHull(LaunchView o) {
            return helm.equals(o.helm) && min.equals(o.min) && size.equals(o.size) && Arrays.equals(runs, o.runs)
                    && bow == o.bow && warnings.equals(o.warnings);
        }

        /** Whether both views show the same (the panel request aside). */
        public boolean sameAs(LaunchView o) {
            return sameHull(o) && Double.compare(waterline, o.waterline) == 0
                    && Double.compare(draft, o.draft) == 0 && Double.compare(under, o.under) == 0
                    && Double.compare(tonnes, o.tonnes) == 0 && blocks == o.blocks && changed == o.changed
                    && blockers.equals(o.blockers) && marks.equals(o.marks);
        }

        private static void writeLines(FriendlyByteBuf b, List<Component> lines) {
            b.writeVarInt(lines.size());
            for (Component line : lines) {
                ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(b, line);
            }
        }

        private static List<Component> readLines(FriendlyByteBuf b) {
            int n = b.readVarInt();
            List<Component> lines = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                lines.add(ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(b));
            }
            return List.copyOf(lines);
        }

        private static List<MarkedCell> readMarks(FriendlyByteBuf b) {
            int n = b.readVarInt();
            List<MarkedCell> marks = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                marks.add(new MarkedCell(readCell(b), b.readUnsignedByte()));
            }
            return List.copyOf(marks);
        }

        @Override
        public Type<LaunchView> type() {
            return TYPE;
        }
    }

    /** Clientbound: the receiver's launch preview is over. */
    public record LaunchViewEnd() implements CustomPacketPayload {
        public static final Type<LaunchViewEnd> TYPE = payloadType("launch_view_end");
        public static final StreamCodec<FriendlyByteBuf, LaunchViewEnd> STREAM_CODEC = StreamCodec.of(
                (b, p) -> { }, b -> new LaunchViewEnd());

        @Override
        public Type<LaunchViewEnd> type() {
            return TYPE;
        }
    }

    /**
     * Serverbound: one press on the sender's own launch preview. {@code side} (the ordinal of
     * {@code HullOptions.Side}) and {@code amount} (blocks in, or out when negative) are read for {@link #TRIM} only.
     */
    public record PreviewAction(int op, int side, int amount) implements CustomPacketPayload {
        public static final int LAUNCH = 0;
        public static final int CANCEL = 1;
        public static final int TURN_BOW = 2;
        public static final int TRIM = 3;
        public static final int RESET = 4;
        public static final Type<PreviewAction> TYPE = payloadType("preview_action");
        public static final StreamCodec<FriendlyByteBuf, PreviewAction> STREAM_CODEC = StreamCodec.of(
                (b, p) -> {
                    b.writeByte(p.op);
                    b.writeByte(p.side);
                    b.writeByte(p.amount);
                },
                b -> new PreviewAction(b.readUnsignedByte(), b.readUnsignedByte(), b.readByte()));

        @Override
        public Type<PreviewAction> type() {
            return TYPE;
        }
    }
}
