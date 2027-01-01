package za.co.neroland.neroships.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.menu.HelmMenu;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.server.LaunchPreviews;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipTracking;

/**
 * NeroShips' own payload channel, {@code neroships:main} (the Forge channel name; NeoForge and Fabric register each
 * payload type as {@code neroships:<name>}). Every payload is declared in {@link #init()} (common init step 6), before
 * any loader builds its channel; Core's network is never used. Serverbound handlers receive the sending
 * {@link ServerPlayer}, run on the server thread and check everything against that sender.
 */
public final class ShipNetwork {

    public record Clientbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, Consumer<T> handler) { }

    public record Serverbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) { }

    public static final String CHANNEL = "main";
    public static final String PROTOCOL_VERSION = "18";
    private static final List<Clientbound<?>> CLIENTBOUND = new ArrayList<>();
    private static final List<Serverbound<?>> SERVERBOUND = new ArrayList<>();
    private static final AtomicBoolean DECLARED = new AtomicBoolean();

    private ShipNetwork() {
    }

    private static <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, Consumer<T> handler) {
        CLIENTBOUND.add(new Clientbound<>(type, codec, handler));
    }

    private static <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        SERVERBOUND.add(new Serverbound<>(type, codec, handler));
    }

    public static List<Clientbound<?>> clientbound() {
        return Collections.unmodifiableList(CLIENTBOUND);
    }

    public static List<Serverbound<?>> serverbound() {
        return Collections.unmodifiableList(SERVERBOUND);
    }

    public static boolean hasPayloads() {
        return !CLIENTBOUND.isEmpty() || !SERVERBOUND.isEmpty();
    }

    /** Declares every payload once. Common init step 6. */
    public static void init() {
        if (!DECLARED.compareAndSet(false, true)) {
            return;
        }
        serverbound(ShipPayloads.ShipReady.TYPE, ShipPayloads.ShipReady.STREAM_CODEC, ShipTracking::ready);
        serverbound(ShipPayloads.PilotInput.TYPE, ShipPayloads.PilotInput.STREAM_CODEC, ShipPilots::input);
        serverbound(ShipPayloads.HelmEdit.TYPE, ShipPayloads.HelmEdit.STREAM_CODEC, HelmMenu::edit);
        serverbound(ShipPayloads.PreviewAction.TYPE, ShipPayloads.PreviewAction.STREAM_CODEC, LaunchPreviews::action);

        clientbound(ShipPayloads.ShipTrack.TYPE, ShipPayloads.ShipTrack.STREAM_CODEC,
                p -> ClientSink.Holder.get().track(p));
        clientbound(ShipPayloads.ShipMove.TYPE, ShipPayloads.ShipMove.STREAM_CODEC,
                p -> ClientSink.Holder.get().move(p));
        clientbound(ShipPayloads.ShipForget.TYPE, ShipPayloads.ShipForget.STREAM_CODEC,
                p -> ClientSink.Holder.get().forget(p));
        clientbound(ShipPayloads.PilotState.TYPE, ShipPayloads.PilotState.STREAM_CODEC,
                p -> ClientSink.Holder.get().pilot(p));
        clientbound(ShipPayloads.PilotHud.TYPE, ShipPayloads.PilotHud.STREAM_CODEC,
                p -> ClientSink.Holder.get().pilotHud(p));
        clientbound(ShipPayloads.BerthGuide.TYPE, ShipPayloads.BerthGuide.STREAM_CODEC,
                p -> ClientSink.Holder.get().berthGuide(p));
        clientbound(ShipPayloads.ShipBuoy.TYPE, ShipPayloads.ShipBuoy.STREAM_CODEC,
                p -> ClientSink.Holder.get().buoy(p));
        clientbound(ShipPayloads.HullMarks.TYPE, ShipPayloads.HullMarks.STREAM_CODEC,
                p -> ClientSink.Holder.get().hullMarks(p));
        clientbound(ShipPayloads.SeatAboard.TYPE, ShipPayloads.SeatAboard.STREAM_CODEC,
                p -> ClientSink.Holder.get().seatAboard(p));
        clientbound(ShipPayloads.ShipName.TYPE, ShipPayloads.ShipName.STREAM_CODEC,
                p -> ClientSink.Holder.get().name(p));
        clientbound(ShipPayloads.ShipNotice.TYPE, ShipPayloads.ShipNotice.STREAM_CODEC,
                p -> ClientSink.Holder.get().notice(p));
        clientbound(ShipPayloads.HelmView.TYPE, ShipPayloads.HelmView.STREAM_CODEC,
                p -> ClientSink.Holder.get().helmView(p));
        clientbound(ShipPayloads.HelmRoute.TYPE, ShipPayloads.HelmRoute.STREAM_CODEC,
                p -> ClientSink.Holder.get().helmRoute(p));
        clientbound(ShipPayloads.HelmFerry.TYPE, ShipPayloads.HelmFerry.STREAM_CODEC,
                p -> ClientSink.Holder.get().helmFerry(p));
        clientbound(ShipPayloads.HelmStars.TYPE, ShipPayloads.HelmStars.STREAM_CODEC,
                p -> ClientSink.Holder.get().helmStars(p));
        clientbound(ShipPayloads.LaunchView.TYPE, ShipPayloads.LaunchView.STREAM_CODEC,
                p -> ClientSink.Holder.get().launchView(p));
        clientbound(ShipPayloads.LaunchViewEnd.TYPE, ShipPayloads.LaunchViewEnd.STREAM_CODEC,
                p -> ClientSink.Holder.get().launchViewEnd());
    }

    /** Sends to one player; false when the client has no NeroShips channel. Never throws. */
    public static boolean send(ServerPlayer player, CustomPacketPayload payload) {
        try {
            return Services.NETWORK.sendToPlayer(player, payload);
        } catch (RuntimeException e) {
            return false;
        }
    }
}
