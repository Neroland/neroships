package za.co.neroland.neroships.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Loader seam for NeroShips' own payloads ({@code neroships:main}). One implementation per loader. */
public interface NetworkPlatform {

    /** Sends to one player; false when that client has no NeroShips channel (nothing is sent). */
    boolean sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** Client only: sends to the server; nothing is sent when the server has no NeroShips channel. */
    void sendToServer(CustomPacketPayload payload);
}
