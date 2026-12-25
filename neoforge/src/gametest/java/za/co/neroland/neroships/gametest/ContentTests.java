package za.co.neroland.neroships.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.CargoBlockEntity;
import za.co.neroland.neroships.block.Dyes;
import za.co.neroland.neroships.block.NameplateBlockEntity;
import za.co.neroland.neroships.block.SailBlock;
import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.registry.ModItems;

/**
 * Every NeroShips block placed on land through its own item, as a player places it, then the interactive ones used:
 * seat, cargo crate (menu, comparator, contents dropped on break), bell, signal lamp (use and redstone), harbour
 * light, sail (furl, unfurl, dye), pennant dye, door, the deck instruments, the sea chest, the signal cannon and fog
 * horn cooldowns and the pier nameboard (lettered from a named item, cleared by a sneak-use); and the sextant, the tar
 * bucket's remainder and the helm tag. Structure {@code content_yard}: a 25 x 25 stone floor. Counts only inside the test's own
 * bounds, since the batch runs other tests at the same time.
 */
final class ContentTests {

    /** Exhibits per row (2 blocks apart along x) and the row step (along z, north to south). */
    private static final int PER_ROW = 12;
    private static final int ROW_STEP = 2;

    private ContentTests() {
    }

    static void everyBlockPlacesAndWorks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE);
        // A new living entity faces a random way: face north explicitly.
        player.snapTo(helper.absolutePos(new BlockPos(1, 1, 1)), 180.0F, 30.0F);
        try {
            Map<String, BlockPos> placed = placeAll(helper, level, player);
            if (placed == null) {
                return;
            }
            use(helper, level, player, placed);
        } finally {
            if (player.getVehicle() != null) {
                player.getVehicle().discard();
            }
            level.getServer().getPlayerList().remove(player);
        }
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, helper.getBounds())) {
            drop.discard();
        }
        helper.succeed();
    }

    private static Map<String, BlockPos> placeAll(GameTestHelper helper, ServerLevel level, ServerPlayer player) {
        Map<String, BlockPos> placed = new HashMap<>();
        List<String> failed = new ArrayList<>();
        int i = 0;
        for (ContentTable.Row row : ContentTable.ROWS) {
            if (!row.isBlock()) {
                continue;
            }
            BlockPos pos = helper.absolutePos(new BlockPos(1 + 2 * (i % PER_ROW), 1, 2 + ROW_STEP * (i / PER_ROW)));
            i++;
            standSouthOf(player, pos);
            ItemStack stack = new ItemStack(ModItems.item(row.id()));
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockHitResult hit;
            if (needsWall(row)) {
                BlockPos support = pos.north();
                level.setBlock(support, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                hit = hit(support, Direction.SOUTH);
            } else {
                hit = hit(pos.below(), Direction.UP);
            }
            player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
            if (level.getBlockState(pos).is(ModBlocks.block(row.id()))) {
                placed.put(row.id(), pos);
            } else {
                failed.add(row.id());
            }
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!failed.isEmpty()) {
            helper.fail("not placed by their items: " + failed);
            return null;
        }
        // Facing rules: a helm's bow is the way the player looks, a player-facing fitting faces the player, a wall
        // fitting faces away from its wall.
        helper.assertTrue(facing(level, placed.get("ship_helm")) == Direction.NORTH, "the helm's bow should be north");
        helper.assertTrue(facing(level, placed.get("binnacle")) == Direction.SOUTH, "the binnacle should face south");
        helper.assertTrue(facing(level, placed.get("propeller")) == Direction.SOUTH, "the propeller should face away");
        helper.assertTrue(level.getBlockState(placed.get("ships_door").above()).is(ModBlocks.block("ships_door")),
                "the door has its upper half");
        helper.assertTrue(level.getBlockState(placed.get("hammock").north()).is(ModBlocks.block("hammock")),
                "the hammock has its head");
        for (String helm : List.of("ship_helm", "brass_helm", "steel_helm")) {
            helper.assertTrue(ShipHelmBlock.isHelm(level.getBlockState(placed.get(helm))), helm + " is a helm");
        }
        return placed;
    }

    private static void use(GameTestHelper helper, ServerLevel level, ServerPlayer player,
            Map<String, BlockPos> placed) {
        // Seat: sit on the captain's chair.
        BlockPos chair = placed.get("captains_chair");
        useEmpty(player, level, chair);
        helper.assertTrue(player.getVehicle() instanceof SeatEntity, "the chair should seat the player");
        Entity seat = player.getVehicle();
        player.stopRiding();
        if (seat != null) {
            seat.discard();
        }

        // Cargo crate: opens a 27-slot menu, gives a comparator signal, drops its contents when broken.
        BlockPos crate = placed.get("cargo_crate");
        useEmpty(player, level, crate);
        helper.assertTrue(player.containerMenu instanceof ChestMenu, "the crate should open");
        player.closeContainer();
        if (level.getBlockEntity(crate) instanceof CargoBlockEntity box) {
            helper.assertTrue(box.getContainerSize() == 27, "the crate holds 27 stacks");
            box.setItem(0, new ItemStack(Items.DIAMOND, 32));
        } else {
            helper.fail("the crate has no cargo block entity");
            return;
        }
        helper.assertTrue(level.getBlockState(crate).getAnalogOutputSignal(level, crate, Direction.NORTH) > 0,
                "a filled crate gives a comparator signal");
        level.destroyBlock(crate, true);
        boolean diamonds = level.getEntitiesOfClass(ItemEntity.class, new AABB(crate).inflate(2.0),
                e -> e.getItem().is(Items.DIAMOND)).stream().mapToInt(e -> e.getItem().getCount()).sum() == 32;
        helper.assertTrue(diamonds, "a broken crate drops its contents");

        // Bell: rings, then rests for its cooldown.
        BlockPos bell = placed.get("ships_bell");
        useEmpty(player, level, bell);
        helper.assertTrue(level.getBlockTicks().hasScheduledTick(bell, ModBlocks.block("ships_bell")),
                "a rung bell rests for its cooldown");

        // Signal lamp: use toggles it; redstone lights it and its loss puts it out.
        BlockPos lamp = placed.get("signal_lamp");
        boolean litBefore = lit(level, lamp);
        useEmpty(player, level, lamp);
        helper.assertTrue(lit(level, lamp) != litBefore, "use switches the signal lamp");
        if (lit(level, lamp)) {
            useEmpty(player, level, lamp);
        }
        level.setBlock(lamp.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(lit(level, lamp), "power lights the signal lamp");
        level.setBlock(lamp.east(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertFalse(lit(level, lamp), "losing power puts the signal lamp out");

        BlockPos light = placed.get("harbour_light");
        boolean lightBefore = lit(level, light);
        useEmpty(player, level, light);
        helper.assertTrue(lit(level, light) != lightBefore, "use switches the harbour light");

        // Sail: an empty hand furls it, shears unfurl it, a dye colours it.
        BlockPos sail = placed.get("sail");
        useEmpty(player, level, sail);
        helper.assertTrue(level.getBlockState(sail).getValue(SailBlock.FURLED), "an empty hand furls the sail");
        useWith(player, level, sail, new ItemStack(Items.SHEARS));
        helper.assertFalse(level.getBlockState(sail).getValue(SailBlock.FURLED), "shears unfurl the sail");
        useWith(player, level, sail, new ItemStack(Items.DYE.pick(DyeColor.RED)));
        helper.assertTrue(level.getBlockState(sail).getValue(Dyes.COLOR) == DyeColor.RED, "dye colours the sail");

        BlockPos pennant = placed.get("pennant");
        useWith(player, level, pennant, new ItemStack(Items.DYE.pick(DyeColor.BLUE)));
        helper.assertTrue(level.getBlockState(pennant).getValue(Dyes.COLOR) == DyeColor.BLUE,
                "dye colours the pennant");

        BlockPos door = placed.get("ships_door");
        useEmpty(player, level, door);
        helper.assertTrue(level.getBlockState(door).getValue(BlockStateProperties.OPEN), "the door opens");

        // Sea chest: a 27-slot menu like the crate.
        useEmpty(player, level, placed.get("sea_chest"));
        helper.assertTrue(player.containerMenu instanceof ChestMenu, "the sea chest should open");
        player.closeContainer();
        helper.assertTrue(level.getBlockEntity(placed.get("sea_chest")) instanceof CargoBlockEntity,
                "the sea chest holds cargo");

        // Signal cannon: gunpowder fires it, then it rests; creative keeps the gunpowder.
        BlockPos cannon = placed.get("signal_cannon");
        ItemStack powder = new ItemStack(Items.GUNPOWDER, 4);
        useWith(player, level, cannon, powder);
        helper.assertTrue(level.getBlockTicks().hasScheduledTick(cannon, ModBlocks.block("signal_cannon")),
                "a fired cannon rests for its cooldown");
        helper.assertTrue(powder.getCount() == 4, "creative fires without spending gunpowder");

        // Fog horn: sounds, then rests.
        BlockPos horn = placed.get("fog_horn");
        useEmpty(player, level, horn);
        helper.assertTrue(level.getBlockTicks().hasScheduledTick(horn, ModBlocks.block("fog_horn")),
                "a sounded fog horn rests for its cooldown");

        // Pier nameboard: a named item letters it and is kept; a sneak-use with an empty hand clears it.
        BlockPos board = placed.get("pier_nameboard");
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("North Pier"));
        useWith(player, level, board, tag);
        helper.assertTrue(tag.getCount() == 1, "lettering a nameboard keeps the named item");
        helper.assertTrue(level.getBlockEntity(board) instanceof NameplateBlockEntity plate
                && plate.text().equals("North Pier"), "a named item letters the nameboard");
        player.setShiftKeyDown(true);
        useEmpty(player, level, board);
        player.setShiftKeyDown(false);
        helper.assertTrue(level.getBlockEntity(board) instanceof NameplateBlockEntity plate
                && plate.text().isEmpty(), "a sneak-use clears the nameboard");

        // Deck instruments and the capstan answer on land with a notice; they must not fail.
        for (String id : List.of("binnacle", "depth_sounder", "chart_table", "ticket_box", "capstan")) {
            helper.assertTrue(useEmpty(player, level, placed.get(id)).consumesAction(), id + " should answer a use");
        }

        // Items.
        ItemStack sextant = new ItemStack(ModItems.item("sextant"));
        player.setItemInHand(InteractionHand.MAIN_HAND, sextant);
        helper.assertTrue(sextant.getItem().use(level, player, InteractionHand.MAIN_HAND).consumesAction(),
                "the sextant takes a reading");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Item tar = ModItems.item("tar_bucket");
        ItemStackTemplate remainder = tar.getCraftingRemainder();
        helper.assertTrue(remainder != null && remainder.item().value() == Items.BUCKET,
                "a tar bucket gives its bucket back in crafting");
    }

    /** Stands the player on the floor two blocks south of {@code pos}, looking north at it. */
    private static void standSouthOf(ServerPlayer player, BlockPos pos) {
        player.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5, 180.0F, 30.0F);
    }

    private static boolean needsWall(ContentTable.Row row) {
        return "wall".equals(row.facingRule()) || row.archetype().equals("face_attached")
                || row.archetype().equals("ladder");
    }

    private static InteractionResult useEmpty(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return useWith(player, level, pos, ItemStack.EMPTY);
    }

    private static InteractionResult useWith(ServerPlayer player, ServerLevel level, BlockPos pos, ItemStack stack) {
        standSouthOf(player, pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        InteractionResult result = player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND,
                hit(pos, Direction.SOUTH));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return result;
    }

    private static boolean lit(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getValue(BlockStateProperties.LIT);
    }

    private static Direction facing(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    /** A hit on {@code face} of {@code pos}, at the face's centre, as the client sends it. */
    private static BlockHitResult hit(BlockPos pos, Direction face) {
        Vec3 centre = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        return new BlockHitResult(centre, face, pos, false);
    }
}
