package za.co.neroland.neroships.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.CargoHoists;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.server.Voyages;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * Cargo against the real server, on the {@code sailing_basin} structure. A workboat with an empty Cargo Crate and a
 * full chest docks at a berth with a Cargo Hoist and a barrel of goods beside it. A redstone signal holds the hoist;
 * without it the barrel's goods, and nothing else, end up in the crate. Told to unload at her helm, the goods go back
 * to the barrel, and the crew's chest is left alone all along.
 */
final class ShipCargoTests {

    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    private static final BlockPos MARKER = new BlockPos(22, 4, 9);
    /** On the workboat's deck, relative to its corner. */
    private static final BlockPos CRATE = new BlockPos(9, 1, 2);
    private static final int GOODS = 100;

    private ShipCargoTests() {
    }

    static void hoistLoadsAndUnloads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        BlockPos post = helper.absolutePos(MARKER);
        BlockPos hoist = post.north();
        BlockPos store = hoist.north();
        BlockPos signal = hoist.below();
        Workboat.build(level, origin);
        level.setBlock(origin.offset(CRATE), ModBlocks.block("cargo_crate").defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(post, facingWest("berth_marker"), Block.UPDATE_CLIENTS);
        level.setBlock(hoist, facingWest("cargo_hoist"), Block.UPDATE_CLIENTS);
        level.setBlock(store, Blocks.BARREL.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(signal, Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        ServerPlayer pilot = helper.makeMockServerPlayerInLevel();
        int[] id = {0};
        int[] waited = {0};
        Steps.of(helper).cleanup(() -> {
            ShipPilots.release(pilot);
            server.getPlayerList().remove(pilot);
            if (level.getBlockEntity(store) instanceof Container c) {
                c.clearContent();
            }
            for (BlockPos p : new BlockPos[] {post, hoist, store, signal}) {
                level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }).then(() -> {
            ((BerthMarkerBlockEntity) level.getBlockEntity(post)).setPlan(new BerthPlan(Lie.BOW_IN, 17, 6, 1));
            Container barrel = (Container) level.getBlockEntity(store);
            barrel.setItem(3, new ItemStack(Items.COBBLESTONE, 64));
            barrel.setItem(20, new ItemStack(Items.COBBLESTONE, GOODS - 64));
            ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
            worn.setDamageValue(7);
            barrel.setItem(26, worn);
            ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM),
                    ShipTransfer.StopAt.NONE, pilot);
            helper.assertTrue(launched.ok(), "launch refused: " + launched.message().getString());
            id[0] = launched.shipId();
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            pilot.snapTo(origin.getX() + 4.5, origin.getY() + 1, origin.getZ() + 2.5, 0.0F, 0.0F);
            ShipStore.get(server).setVoyage(id[0], Voyage.EMPTY.with(new Stop(
                    level.dimension().identifier().toString(), new Cell(post.getX(), post.getY(), post.getZ()), "")));
            helper.assertTrue(Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.STOP_CARGO, 0).ok(),
                    "the owner should give a cargo order");
            helper.assertTrue(!Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.STOP_CARGO, 5).ok(),
                    "there is no sixth stop to order for");
            ShipPilots.take(pilot, ship);
            ShipSailing.weigh(server, id[0]);
            return true;
        }).then(() -> {
            ShipSailing.setThrottle(server, id[0], Throttle.FULL_AHEAD);
            return ShipSailing.pose(ShipStore.get(server).ship(id[0]).orElseThrow()).x()
                    > origin.getX() + Workboat.HELM.getX() + 1.5;
        }).then(() -> {
            ShipSailing.setThrottle(server, id[0], Throttle.STOP);
            return ShipStore.get(server).ship(id[0]).orElseThrow().anchored() && !ShipSailing.docking(id[0]);
        }).then(() -> {
            helper.assertTrue(CargoHoists.working(id[0]), "docking should set the hoist to work");
            helper.assertTrue(count(level, crate(server, id[0]), Items.COBBLESTONE) == 0,
                    "a hoist held by redstone should move nothing");
            if (++waited[0] <= 130) {
                return false;
            }
            level.setBlock(signal, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            return true;
        }).then(() -> !CargoHoists.working(id[0])).then(() -> {
            BlockPos crate = crate(server, id[0]);
            helper.assertTrue(count(level, crate, Items.COBBLESTONE) == GOODS
                    && count(level, crate, Items.IRON_PICKAXE) == 1, "the goods should be in the crate");
            helper.assertTrue(((Container) level.getBlockEntity(store)).isEmpty(), "the barrel should be empty");
            for (int slot = 0; slot < 27; slot++) {
                ItemStack stack = ((Container) level.getBlockEntity(crate)).getItem(slot);
                helper.assertTrue(!stack.is(Items.IRON_PICKAXE) || stack.getDamageValue() == 7,
                        "the pickaxe should keep its wear");
            }
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            helper.assertTrue(Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.STOP_CARGO, 0).ok()
                    && CargoHoists.working(id[0]), "a new order in the berth should start at once");
            return true;
        }).then(() -> !CargoHoists.working(id[0])).then(() -> {
            BlockPos crate = crate(server, id[0]);
            helper.assertTrue(((Container) level.getBlockEntity(crate)).isEmpty(), "the crate should be empty");
            helper.assertTrue(count(level, store, Items.COBBLESTONE) == GOODS
                    && count(level, store, Items.IRON_PICKAXE) == 1, "the goods should be ashore again");
            BlockPos chest = crate.subtract(CRATE).offset(Workboat.CHEST);
            for (Workboat.Slot s : Workboat.chestItems()) {
                helper.assertTrue(ItemStack.matches(((Container) level.getBlockEntity(chest)).getItem(s.index()),
                        s.stack()), "the crew's chest should be left alone");
            }
            ShipPilots.release(pilot);
            ShipTransfer.Result moored = ShipServer.moor(server, id[0]);
            helper.assertTrue(moored.ok(), "mooring refused: " + moored.message().getString());
            BlockPos deck = helper.absolutePos(new BlockPos(10, 4, 8));
            level.setBlock(deck.offset(CRATE), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            Workboat.clear(level, deck);
            return true;
        }).start();
    }

    private static BlockState facingWest(String id) {
        return ModBlocks.block(id).defaultBlockState().setValue(FittingBlock.FACING, Direction.WEST);
    }

    /** Where the crate is stored while the ship is afloat. */
    private static BlockPos crate(MinecraftServer server, int id) {
        Cell o = ShipStore.get(server).ship(id).orElseThrow().plotOrigin();
        return new BlockPos(o.x(), o.y(), o.z()).offset(CRATE);
    }

    private static int count(ServerLevel level, BlockPos pos, Item item) {
        return level.getBlockEntity(pos) instanceof Container c ? c.countItem(item) : -1;
    }
}
