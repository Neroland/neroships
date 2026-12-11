package za.co.neroland.neroships.fabric;

//? if >=1.20.5 {
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.platform.NetworkPlatform;

// Fabric registration of NeroShips' payloads (neroships:<name>) and the NetworkPlatform seam. registerCommon() runs
// at mod init on both sides; registerClient() at client init only.
public final class FabricShipNetwork implements NetworkPlatform {

    // Mod init (both sides): every payload type, plus the serverbound receivers.
    public static void registerCommon() {
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            registerClientboundType(cb);
        }
        for (ShipNetwork.Serverbound<?> sb : ShipNetwork.serverbound()) {
            registerServerbound(sb);
        }
    }

    // Client init: the clientbound receivers (client-only API).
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
//?} else {
/*import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerolandcore.network.legacy.LegacyPayload;
import za.co.neroland.nerolandcore.network.legacy.LegacyStreamCodec;
import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.platform.NetworkPlatform;

// Before 1.20.5 Fabric's networking takes a channel id and a byte buffer: each payload is written and read through its
// declared codec, under its neroships:<name> id.
public final class FabricShipNetwork implements NetworkPlatform {

    // Mod init (both sides): the serverbound receivers.
    public static void registerCommon() {
        for (ShipNetwork.Serverbound<?> sb : ShipNetwork.serverbound()) {
            registerServerbound(sb);
        }
    }

    // Client init: the clientbound receivers (client-only API).
    public static void registerClient() {
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            registerClientReceiver(cb);
        }
    }

    private static <T extends LegacyPayload> void registerClientReceiver(ShipNetwork.Clientbound<T> cb) {
        ClientPlayNetworking.registerGlobalReceiver(cb.type().id(), (client, handler, buffer, sender) -> {
            T payload = cb.codec().decode(buffer);
            client.execute(() -> cb.handler().accept(payload));
        });
    }

    private static <T extends LegacyPayload> void registerServerbound(ShipNetwork.Serverbound<T> sb) {
        ServerPlayNetworking.registerGlobalReceiver(sb.type().id(), (server, player, handler, buffer, sender) -> {
            T payload = sb.codec().decode(buffer);
            server.execute(() -> sb.handler().accept(payload, player));
        });
    }

    @Override
    public boolean sendToPlayer(ServerPlayer player, LegacyPayload payload) {
        if (!ServerPlayNetworking.canSend(player, payload.type().id())) {
            return false;
        }
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            if (cb.type().equals(payload.type())) {
                ServerPlayNetworking.send(player, payload.type().id(), encodeClientbound(cb, payload));
                return true;
            }
        }
        throw new IllegalArgumentException("Unregistered clientbound payload " + payload.type().id());
    }

    @Override
    public void sendToServer(LegacyPayload payload) {
        if (!ClientPlayNetworking.canSend(payload.type().id())) {
            return;
        }
        for (ShipNetwork.Serverbound<?> sb : ShipNetwork.serverbound()) {
            if (sb.type().equals(payload.type())) {
                ClientPlayNetworking.send(payload.type().id(), encodeServerbound(sb, payload));
                return;
            }
        }
        throw new IllegalArgumentException("Unregistered serverbound payload " + payload.type().id());
    }

    private static <T extends LegacyPayload> FriendlyByteBuf encodeClientbound(ShipNetwork.Clientbound<T> cb,
            LegacyPayload payload) {
        return encode(cb.type(), cb.codec(), payload);
    }

    private static <T extends LegacyPayload> FriendlyByteBuf encodeServerbound(ShipNetwork.Serverbound<T> sb,
            LegacyPayload payload) {
        return encode(sb.type(), sb.codec(), payload);
    }

    private static <T extends LegacyPayload> FriendlyByteBuf encode(LegacyPayload.Type<T> type,
            LegacyStreamCodec<? super FriendlyByteBuf, T> codec, LegacyPayload payload) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        codec.encode(buffer, type.payloadClass().cast(payload));
        return buffer;
    }
}
*///?}
