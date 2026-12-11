package za.co.neroland.neroships.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import za.co.neroland.neroships.server.ShipNotices;

/**
 * The Captain's Log: a use reads its fixed first page (a short guide to a ship's first voyage) on a notice. It holds
 * no text of the player's: writing in it is a later phase.
 */
public class CaptainsLogItem extends ShipItem {

    public CaptainsLogItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            ShipNotices.info(serverPlayer, Component.translatable("item.neroships.captains_log"),
                    Component.translatable("neroships.log.page"));
        }
        return InteractionResult.SUCCESS;
    }
}
