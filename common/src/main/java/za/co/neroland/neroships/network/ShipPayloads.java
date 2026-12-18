package za.co.neroland.neroships.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.ship.crew.ShipNames;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.ShipPose;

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
     * The pilot panel, sent to the pilot a few times a second.
     *
     * @param throttle the telegraph step's ordinal ({@code ship.motion.Throttle})
     * @param anchor   {@value #UNDER_WAY} under way, {@value #ANCHORING} anchor waiting for the ship to stop,
     *                 {@value #ANCHORED} at anchor
     * @param speed    blocks per second along the bow (negative astern)
     * @param bearing  the bow's bearing, clockwise degrees from north
     */
    public record PilotHud(int shipId, int throttle, int anchor, float speed, float bearing)
            implements CustomPacketPayload {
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
                },
                b -> new PilotHud(b.readVarInt(), b.readUnsignedByte(), b.readUnsignedByte(), b.readFloat(),
                        b.readFloat()));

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
     * @param surface   the world height of the water's surface it floats on, NaN when not known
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
     * One edit on the open helm screen: rename, add a captain or crew member by an online player's name, or remove one
     * by their place on the list. The server re-checks the open menu, the ship, the sender's rights and its rate limit.
     *
     * @param op    {@code HelmEdit.*}
     * @param index the list place for a removal
     * @param text  the new name, or the player name to add (at most {@value #MAX_TEXT} characters)
     */
    public record HelmEdit(int containerId, int op, int index, String text) implements CustomPacketPayload {
        public static final int RENAME = 0;
        public static final int ADD_CAPTAIN = 1;
        public static final int ADD_CREW = 2;
        public static final int REMOVE_CAPTAIN = 3;
        public static final int REMOVE_CREW = 4;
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
}
