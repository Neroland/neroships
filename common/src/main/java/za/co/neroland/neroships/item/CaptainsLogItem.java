package za.co.neroland.neroships.item;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import za.co.neroland.neroships.fleet.FleetRules;
import za.co.neroland.neroships.fleet.FleetState;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ServerFleet;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipNotices;
import za.co.neroland.neroships.ship.fitting.LogLines;

/**
 * The Captain's Log: a use lists the reader's own afloat ships (those they own, captain or crew) in their chat: name,
 * their role, what the ship is doing and its weight. Never a position or another player's name. With no ship it reads
 * its fixed first page (a short guide to a first voyage). It holds no text; it rests {@link #COOLDOWN_TICKS} between
 * reads (vanilla's item cooldown).
 */
public class CaptainsLogItem extends ShipItem {

    public static final int COOLDOWN_TICKS = 20;

    public CaptainsLogItem(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=1.21.2 {
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level,
            Player player, InteractionHand hand) {
    *///?}
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            read(serverPlayer);
            //? if >=1.21.2 {
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
            //?} else {
            /*player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            *///?}
        }
        //? if >=1.21.2 {
        return InteractionResult.SUCCESS;
        //?} else {
        /*// Before 1.21.2 an item's use answers with the stack held.
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        *///?}
    }

    private static void read(ServerPlayer player) {
        List<LogLines.Ship> ships = new ArrayList<>();
        for (FleetView v : FleetRules.visibleTo(ServerFleet.views(player.level().getServer()), player.getUUID())) {
            ShipBuoyancy.State b = ShipBuoyancy.known(v.id());
            boolean flooding = b != null && b.flooding();
            ships.add(new LogLines.Ship(v.name(), FleetRules.roleOf(v, player.getUUID()),
                    v.state() == FleetState.ANCHORED, v.state() == FleetState.SAILING, flooding,
                    v.state() == FleetState.IN_TRANSFER, v.counted() ? v.tonnes() : Double.NaN));
        }
        LogLines.Page page = LogLines.page(ships);
        if (page.empty()) {
            ShipNotices.info(player, Component.translatable("item.neroships.captains_log"),
                    Component.translatable("neroships.log.page"));
            return;
        }
        player.sendSystemMessage(Component.translatable("neroships.log.header"));
        for (LogLines.Line line : page.lines()) {
            Component name = line.name().isEmpty() ? Component.translatable("neroships.log.unnamed")
                    : Component.literal(line.name());
            Component weight = line.tonnes() < 0 ? Component.translatable("neroships.log.weight_unknown")
                    : Component.translatable("neroships.log.weight", line.tonnes());
            player.sendSystemMessage(Component.translatable("neroships.log.line", name,
                    Component.translatable(line.roleKey()), Component.translatable(line.status().langKey()), weight));
        }
        if (page.more() > 0) {
            player.sendSystemMessage(Component.translatable("neroships.log.more", page.more()));
        }
    }
}
