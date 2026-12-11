package za.co.neroland.neroships.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import za.co.neroland.neroships.server.ShipNotices;
import za.co.neroland.neroships.ship.fitting.Soundings;
import za.co.neroland.neroships.ship.motion.Compass;

/**
 * The Sextant: a use shows the bearing the player faces, in degrees from north, on a notice for that player alone. It
 * never shows a coordinate.
 */
public class SextantItem extends ShipItem {

    public SextantItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            int bearing = Soundings.bearing(player.getYRot());
            ShipNotices.info(serverPlayer, Component.translatable("item.neroships.sextant"),
                    Component.translatable("neroships.sextant.reading", bearing,
                            Component.translatable(Compass.pointKey(bearing))));
        }
        return InteractionResult.SUCCESS;
    }
}
