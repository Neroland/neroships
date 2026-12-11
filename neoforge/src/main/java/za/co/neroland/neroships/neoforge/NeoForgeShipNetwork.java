package za.co.neroland.neroships.neoforge;

//? if >=1.20.5 {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
//? if >=1.21.6 {
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
//?}
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.platform.NetworkPlatform;

// NeoForge registration of NeroShips' payloads (neroships:<name>, optional so a client or server without NeroShips
// still connects) and the NetworkPlatform seam.
public final class NeoForgeShipNetwork implements NetworkPlatform {

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoForgeShipNetwork::onRegister);
    }

    private static void onRegister(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(ShipNetwork.PROTOCOL_VERSION).optional();
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            registerClientbound(registrar, cb);
        }
        for (ShipNetwork.Serverbound<?> sb : ShipNetwork.serverbound()) {
            registerServerbound(registrar, sb);
        }
    }

    private static <T extends CustomPacketPayload> void registerClientbound(PayloadRegistrar registrar,
            ShipNetwork.Clientbound<T> cb) {
        registrar.playToClient(cb.type(), cb.codec(),
                (payload, context) -> context.enqueueWork(() -> cb.handler().accept(payload)));
    }

    private static <T extends CustomPacketPayload> void registerServerbound(PayloadRegistrar registrar,
            ShipNetwork.Serverbound<T> sb) {
        registrar.playToServer(sb.type(), sb.codec(),
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer serverPlayer) {
                        sb.handler().accept(payload, serverPlayer);
                    }
                }));
    }

    @Override
    public boolean sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (!player.connection.hasChannel(payload.type())) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, payload);
        return true;
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        //? if >=1.21.6 {
        ClientPacketDistributor.sendToServer(payload);
        //?} else {
        /*net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
        *///?}
    }
}
//?} else if >=1.20.4 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;
import net.neoforged.neoforge.network.registration.IPayloadRegistrar;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import za.co.neroland.nerolandcore.network.legacy.LegacyPayload;
import za.co.neroland.nerolandcore.network.legacy.LegacyStreamCodec;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.platform.NetworkPlatform;

// On 1.20.4 NeoForge's payloads are registered by id with a reader, and a payload writes itself: each declared payload
// travels inside a WirePayload that writes it through its declared codec.
public final class NeoForgeShipNetwork implements NetworkPlatform {

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoForgeShipNetwork::onRegister);
    }

    private static void onRegister(RegisterPayloadHandlerEvent event) {
        IPayloadRegistrar registrar = event.registrar(NeroShipsCommon.MOD_ID)
                .versioned(ShipNetwork.PROTOCOL_VERSION).optional();
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            registerClientbound(registrar, cb);
        }
        for (ShipNetwork.Serverbound<?> sb : ShipNetwork.serverbound()) {
            registerServerbound(registrar, sb);
        }
    }

    private static <T extends LegacyPayload> void registerClientbound(IPayloadRegistrar registrar,
            ShipNetwork.Clientbound<T> cb) {
        registrar.play(cb.type().id(), buffer -> new WirePayload<>(cb.type(), cb.codec(), cb.codec().decode(buffer)),
                builder -> builder.client((payload, context) ->
                        context.workHandler().execute(() -> cb.handler().accept(payload.message()))));
    }

    private static <T extends LegacyPayload> void registerServerbound(IPayloadRegistrar registrar,
            ShipNetwork.Serverbound<T> sb) {
        registrar.play(sb.type().id(), buffer -> new WirePayload<>(sb.type(), sb.codec(), sb.codec().decode(buffer)),
                builder -> builder.server((payload, context) -> context.workHandler().execute(() ->
                        context.player().ifPresent(player -> {
                            if (player instanceof ServerPlayer serverPlayer) {
                                sb.handler().accept(payload.message(), serverPlayer);
                            }
                        }))));
    }

    @Override
    public boolean sendToPlayer(ServerPlayer player, LegacyPayload payload) {
        if (!NetworkRegistry.getInstance().isConnected(player.connection, payload.type().id())) {
            return false;
        }
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            if (cb.type().equals(payload.type())) {
                PacketDistributor.PLAYER.with(player).send(wrapClientbound(cb, payload));
                return true;
            }
        }
        throw new IllegalArgumentException("Unregistered clientbound payload " + payload.type().id());
    }

    @Override
    public void sendToServer(LegacyPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null || !NetworkRegistry.getInstance().isConnected(connection, payload.type().id())) {
            return;
        }
        for (ShipNetwork.Serverbound<?> sb : ShipNetwork.serverbound()) {
            if (sb.type().equals(payload.type())) {
                PacketDistributor.SERVER.noArg().send(wrapServerbound(sb, payload));
                return;
            }
        }
        throw new IllegalArgumentException("Unregistered serverbound payload " + payload.type().id());
    }

    private static <T extends LegacyPayload> WirePayload<T> wrapClientbound(ShipNetwork.Clientbound<T> cb,
            LegacyPayload payload) {
        return new WirePayload<>(cb.type(), cb.codec(), cb.type().payloadClass().cast(payload));
    }

    private static <T extends LegacyPayload> WirePayload<T> wrapServerbound(ShipNetwork.Serverbound<T> sb,
            LegacyPayload payload) {
        return new WirePayload<>(sb.type(), sb.codec(), sb.type().payloadClass().cast(payload));
    }

    private record WirePayload<T extends LegacyPayload>(LegacyPayload.Type<T> type,
            LegacyStreamCodec<? super FriendlyByteBuf, T> codec, T message)
            implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
        @Override
        public ResourceLocation id() {
            return type.id();
        }

        @Override
        public void write(FriendlyByteBuf buffer) {
            codec.encode(buffer, message);
        }
    }
}
*///?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.NetworkRegistry;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.PlayNetworkDirection;
import net.neoforged.neoforge.network.simple.SimpleChannel;

import za.co.neroland.nerolandcore.network.legacy.LegacyPayload;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.platform.NetworkPlatform;

// On 1.20.2 and 1.20.3 NeoForge's channels carry message classes: one optional simple channel, neroships:main, with
// each payload numbered by its place in the declared lists (clientbound first).
public final class NeoForgeShipNetwork implements NetworkPlatform {

    private static SimpleChannel channel;

    public static void register(IEventBus modEventBus) {
        var version = NetworkRegistry.acceptMissingOr(ShipNetwork.PROTOCOL_VERSION);
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(NeroShipsCommon.MOD_ID, ShipNetwork.CHANNEL),
                () -> ShipNetwork.PROTOCOL_VERSION, version, version);
        int index = 0;
        for (ShipNetwork.Clientbound<?> cb : ShipNetwork.clientbound()) {
            registerClientbound(cb, index++);
        }
        for (ShipNetwork.Serverbound<?> sb : ShipNetwork.serverbound()) {
            registerServerbound(sb, index++);
        }
    }

    private static <T extends LegacyPayload> void registerClientbound(ShipNetwork.Clientbound<T> cb, int index) {
        channel.messageBuilder(cb.type().payloadClass(), index, PlayNetworkDirection.PLAY_TO_CLIENT)
                .encoder((payload, buffer) -> cb.codec().encode(buffer, payload))
                .decoder(buffer -> cb.codec().decode(buffer))
                .consumerMainThread((payload, context) -> cb.handler().accept(payload))
                .add();
    }

    private static <T extends LegacyPayload> void registerServerbound(ShipNetwork.Serverbound<T> sb, int index) {
        channel.messageBuilder(sb.type().payloadClass(), index, PlayNetworkDirection.PLAY_TO_SERVER)
                .encoder((payload, buffer) -> sb.codec().encode(buffer, payload))
                .decoder(buffer -> sb.codec().decode(buffer))
                .consumerMainThread((payload, context) -> {
                    ServerPlayer player = context.getSender();
                    if (player != null) {
                        sb.handler().accept(payload, player);
                    }
                })
                .add();
    }

    @Override
    public boolean sendToPlayer(ServerPlayer player, LegacyPayload payload) {
        if (channel == null || !channel.isRemotePresent(player.connection.connection)) {
            return false;
        }
        channel.send(PacketDistributor.PLAYER.with(() -> player), payload);
        return true;
    }

    @Override
    public void sendToServer(LegacyPayload payload) {
        var client = Minecraft.getInstance().getConnection();
        if (channel != null && client != null && channel.isRemotePresent(client.getConnection())) {
            channel.sendToServer(payload);
        }
    }
}
*///?}
