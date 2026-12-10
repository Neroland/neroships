package za.co.neroland.neroships.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * The payloads on {@code neroships:main}. Clientbound ones go only to a player who tracks the ship (see
 * {@code server.ShipTracking}); none carries a player, a name or a UUID. Serverbound ones carry a ship id or input
 * flags only, and the server checks both against the sender.
 */
public final class ShipPayloads {

    private ShipPayloads() {
    }

    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path));
    }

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
}
