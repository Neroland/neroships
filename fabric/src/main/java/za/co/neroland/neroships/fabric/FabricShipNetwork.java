package za.co.neroland.neroships.fabric;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.platform.NetworkPlatform;

/**
 * Fabric registration of NeroShips' payloads ({@code neroships:<name>}) and the {@link NetworkPlatform} seam.
 * {@link #registerCommon()} runs at mod init on both sides; {@link #registerClient()} at client init only.
 */
public final class FabricShipNetwork implements NetworkPlatform {

    /** Mod init (both sides): every payload type, plus the serverbound receivers. */
    public static void registerCommon() {
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            registerClientboundType(cb);
        }
        for (ShipNetwork.Serverbound<?> sb : ShipNetwork.serverbound()) {
            registerServerbound(sb);
        }
    }

    /** Client init: the clientbound receivers (client-only API). */
    public static void registerClient() {
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            registerClientReceiver(cb);
        }
    }

    private static <T extends CustomPacketPayload> void registerClientboundType(ShipNetwork.Clientbound<T> cb) {
        PayloadTypeRegistry.clientboundPlay().register(cb.type(), cb.codec());
    }

    private static <T extends CustomPacketPayload> void registerClientReceiver(ShipNetwork.Clientbound<T> cb) {
        ClientPlayNetworking.registerGlobalReceiver(cb.type(), (payload, context) ->
                context.client().execute(() -> cb.handler().accept(payload)));
    }

    private static <T extends CustomPacketPayload> void registerServerbound(ShipNetwork.Serverbound<T> sb) {
        PayloadTypeRegistry.serverboundPlay().register(sb.type(), sb.codec());
        ServerPlayNetworking.registerGlobalReceiver(sb.type(), (payload, context) -> {
            ServerPlayer player = context.player();
            player.level().getServer().execute(() -> sb.handler().accept(payload, player));
        });
    }

    @Override
    public boolean sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (!ServerPlayNetworking.canSend(player, payload.type())) {
            return false;
        }
        ServerPlayNetworking.send(player, payload);
        return true;
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        if (ClientPlayNetworking.canSend(payload.type())) {
            ClientPlayNetworking.send(payload);
        }
    }
}
