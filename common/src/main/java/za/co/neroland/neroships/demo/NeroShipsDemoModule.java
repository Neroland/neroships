package za.co.neroland.neroships.demo;

//? if >=26.3 {
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.CannonLoad;
import za.co.neroland.neroships.block.DeckCannonBlock;
import za.co.neroland.neroships.block.Dyes;
import za.co.neroland.neroships.block.NameplateBlockEntity;
import za.co.neroland.neroships.command.fixture.Coaster;
import za.co.neroland.neroships.command.fixture.FixturePalette;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.registry.ModItems;

// NeroShips' exhibit in a Neroland Core Nero Mods Demo world: five stops facing the path through the middle of the
// plot. North: a basin with a moored coaster, boarding steps and an underwater window. South: the bridge, the harbour
// with its jetty, the deck gear, and the rigging. The coaster is plain blocks until a visitor launches it; the basin's
// walls hold its water in and keep the launched ship on the plot. Fixed offsets only, and nothing about the player is
// read or stored.
public final class NeroShipsDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(29, 33);

    // The top water layer of the coaster's basin, and the coaster's stern, north and keel corner: two blocks of water
    // on its south side, one on the others, so nothing on the quay is ever taken for a part of the ship.
    private static final int WATER_Y = 5;
    private static final int SHIP_X = 4;
    private static final int SHIP_Y = 3;
    private static final int SHIP_Z = 3;
    private static final int WALL_Z = 12;

    public static void register() {
        try {
            DemoRegistry.register(new NeroShipsDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] demo module not registered: {}", e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroShipsCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.neroships.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "textures/item/sextant.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.neroships.guide.1"),
                Component.translatable("demo.neroships.guide.2"),
                Component.translatable("demo.neroships.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        basin(ctx);
        coaster(ctx);
        boarding(ctx);
        bridge(ctx);
        harbour(ctx);
        gear(ctx);
        rigging(ctx);
    }

    // Walls first and water last, so nothing flows while it is built. The south wall has windows under the waterline.
    private static void basin(DemoBuildContext ctx) {
        int x1 = SHIP_X + 23;
        for (int x = 1; x <= x1; x++) {
            for (int z = 1; z <= WALL_Z; z++) {
                boolean wall = x == 1 || x == x1 || z == 1 || z == WALL_Z;
                ctx.set(ctx.at(x, 0, z), wall ? Blocks.STONE_BRICKS.defaultBlockState()
                        : x % 5 == 0 && z % 4 == 2 ? Blocks.SEA_LANTERN.defaultBlockState()
                        : Blocks.DARK_PRISMARINE.defaultBlockState());
                for (int y = 1; wall && y <= WATER_Y; y++) {
                    boolean window = z == WALL_Z && x > 14 && x < 26 && x % 4 != 2 && y > 1 && y < WATER_Y;
                    ctx.set(ctx.at(x, y, z), window ? Blocks.GLASS.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        for (int y = 1; y <= WATER_Y; y++) {
            for (int x = 2; x < x1; x++) {
                for (int z = 2; z < WALL_Z; z++) {
                    ctx.set(ctx.at(x, y, z), Blocks.WATER.defaultBlockState());
                }
            }
        }
        String[] figureheads = {"seabird", "serpent", "dolphin", "lion"};
        for (int i = 0; i < figureheads.length; i++) {
            put(ctx, figureheads[i] + "_figurehead", 14 + i * 4, 3, WALL_Z + 1, Direction.SOUTH);
        }
        put(ctx, "mooring_post", 16, WATER_Y + 1, WALL_Z, null);
        put(ctx, "pier_lamp", 20, WATER_Y + 1, WALL_Z, null);
        put(ctx, "mooring_post", 24, WATER_Y + 1, WALL_Z, null);
        put(ctx, "pier_lamp", x1, WATER_Y + 1, WALL_Z, null);
        put(ctx, "pier_lamp", 1, WATER_Y + 1, 1, null);
        put(ctx, "pier_lamp", x1, WATER_Y + 1, 1, null);
    }

    // The gallery's coaster, its deck fitted out, with a gap in the rail where the boarding steps end.
    private static void coaster(DemoBuildContext ctx) {
        FixturePalette.build(ctx.level(), ctx.at(SHIP_X, SHIP_Y, SHIP_Z), Coaster.plan());
        int deck = SHIP_Y + 8;
        ctx.set(ctx.at(SHIP_X + 9, deck, SHIP_Z + 6), Blocks.AIR.defaultBlockState());
        ctx.set(ctx.at(SHIP_X + 10, deck, SHIP_Z + 6), Blocks.AIR.defaultBlockState());
        put(ctx, "capstan", SHIP_X + 15, deck, SHIP_Z + 2, null);
        put(ctx, "deck_winch", SHIP_X + 13, deck, SHIP_Z + 5, Direction.WEST);
        put(ctx, "ventilator_cowl", SHIP_X + 7, deck, SHIP_Z + 1, Direction.EAST);
        put(ctx, "cargo_crate", SHIP_X + 10, deck, SHIP_Z + 1, null);
        put(ctx, "cargo_crate", SHIP_X + 11, deck, SHIP_Z + 1, null);
        put(ctx, "rope_pile", SHIP_X + 12, deck, SHIP_Z + 1, null);
    }

    // Open steps from the path up to a landing one block of water short of the hull. It lies a block below the moored
    // deck, with a half step up on one side: the launched ship floats lower, and the landing then still reaches it.
    private static void boarding(DemoBuildContext ctx) {
        BlockState step = ModBlocks.block("teak_deck_planking_stairs").defaultBlockState()
                .setValue(StairBlock.FACING, Direction.EAST);
        int landing = SHIP_Y + 6;
        for (int i = 0; i < landing; i++) {
            ctx.set(ctx.at(3 + i, 1 + i, WALL_Z + 1), step);
        }
        for (int x = 3 + landing; x <= 5 + landing; x++) {
            for (int z = WALL_Z - 1; z <= WALL_Z + 1; z++) {
                put(ctx, "teak_deck_planking", x, landing, z, null);
            }
        }
        put(ctx, "teak_deck_planking_slab", 4 + landing, landing + 1, WALL_Z - 1, null);
        for (int y = WATER_Y + 1; y < landing; y++) {
            put(ctx, "wooden_mast", 3 + landing, y, WALL_Z, null);
            put(ctx, "wooden_mast", 5 + landing, y, WALL_Z, null);
        }
        for (int x = 4 + landing; x <= 5 + landing; x++) {
            put(ctx, "wooden_deck_railing", x, landing + 1, WALL_Z + 1, null);
        }
        put(ctx, "wooden_deck_railing", 5 + landing, landing + 1, WALL_Z, null);
        sign(ctx, "ship", 20, WATER_Y + 2, WALL_Z + 1);
    }

    // A wheelhouse wall with portholes, the three helms, and the instruments that answer when used.
    private static void bridge(DemoBuildContext ctx) {
        floor(ctx, 1, 18, 8, 23, "teak_deck_planking");
        for (int x = 1; x <= 8; x++) {
            for (int y = 1; y <= 3; y++) {
                boolean port = y == 2 && (x == 2 || x == 4 || x == 5 || x == 7);
                put(ctx, port ? "brass_porthole" : "dark_deck_planking", x, y, 23, null);
            }
        }
        put(ctx, "ship_helm", 2, 1, 20, Direction.SOUTH);
        put(ctx, "binnacle", 3, 1, 20, Direction.NORTH);
        put(ctx, "brass_helm", 4, 1, 20, Direction.SOUTH);
        put(ctx, "depth_sounder", 5, 1, 20, Direction.NORTH);
        put(ctx, "steel_helm", 6, 1, 20, Direction.SOUTH);
        put(ctx, "chart_table", 7, 1, 20, Direction.NORTH);
        put(ctx, "ticket_box", 8, 1, 20, Direction.NORTH);
        put(ctx, "captains_chair", 4, 1, 22, Direction.NORTH);
        put(ctx, "deck_bench", 2, 1, 22, Direction.NORTH);
        put(ctx, "mess_table", 6, 1, 22, null);
        put(ctx, "ship_in_a_bottle", 6, 2, 22, Direction.NORTH);
        put(ctx, "ships_lantern", 8, 1, 22, null);
        sign(ctx, "bridge", 4, 5, 21);
    }

    // A shallow pool behind a quay, a jetty into it, the channel buoys and a light tower.
    private static void harbour(DemoBuildContext ctx) {
        for (int x = 1; x <= 27; x++) {
            for (int z = 25; z <= 31; z++) {
                boolean wall = x == 1 || x == 27 || z == 25 || z == 31;
                ctx.set(ctx.at(x, 0, z), wall ? Blocks.STONE_BRICKS.defaultBlockState()
                        : Blocks.PRISMARINE_BRICKS.defaultBlockState());
                if (wall) {
                    ctx.set(ctx.at(x, 1, z), Blocks.STONE_BRICKS.defaultBlockState());
                }
            }
        }
        for (int z = 25; z <= 29; z++) {
            for (int x = 10; x <= 12; x++) {
                put(ctx, "weathered_deck_planking", x, 1, z, null);
            }
        }
        for (int x = 24; x <= 26; x++) {
            for (int z = 28; z <= 30; z++) {
                ctx.set(ctx.at(x, 1, z), Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        for (int x = 2; x <= 26; x++) {
            for (int z = 26; z <= 30; z++) {
                if (ctx.level().getBlockState(ctx.at(x, 1, z)).isAir()) {
                    ctx.set(ctx.at(x, 1, z), Blocks.WATER.defaultBlockState());
                }
            }
        }
        for (int x = 10; x <= 12; x++) {
            ctx.set(ctx.at(x, 1, 24), ModBlocks.block("weathered_deck_planking_stairs").defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.SOUTH));
        }
        for (int y = 2; y <= 6; y++) {
            put(ctx, y % 2 == 0 ? "white_hull_plating" : "red_hull_plating", 25, y, 29, null);
        }
        put(ctx, "harbour_light", 25, 7, 29, null);
        put(ctx, "tidewyrm_figurehead", 25, 4, 28, Direction.NORTH);
        put(ctx, "channel_buoy_red", 4, 2, 28, null);
        put(ctx, "channel_buoy_yellow", 8, 2, 30, null);
        put(ctx, "channel_buoy_green", 15, 2, 28, null);
        put(ctx, "channel_buoy_red", 21, 2, 29, null);
        put(ctx, "mooring_post", 10, 2, 29, null);
        put(ctx, "bollard", 10, 2, 27, null);
        put(ctx, "pier_lamp", 12, 2, 29, null);
        put(ctx, "harbour_bell", 12, 2, 27, Direction.NORTH);
        put(ctx, "berth_marker", 9, 2, 25, Direction.SOUTH);
        put(ctx, "cargo_hoist", 16, 2, 25, Direction.SOUTH);
        ctx.set(ctx.at(17, 2, 25), Blocks.BARREL.defaultBlockState());
        put(ctx, "tyre_fender", 8, 1, 24, Direction.NORTH);
        put(ctx, "life_ring", 14, 1, 24, Direction.NORTH);
        put(ctx, "pier_nameboard", 11, 2, 29, Direction.NORTH);
        if (ctx.level().getBlockEntity(ctx.at(11, 2, 29)) instanceof NameplateBlockEntity plate) {
            plate.setText("NERO HARBOUR");
        }
        sign(ctx, "harbour", 9, 4, 26);
    }

    // Working deck fittings: a stocked sea chest and crates, a loaded Deck Cannon, both winches, a signal cannon, a capstan, a Lift Drive and a Star Drive.
    private static void gear(DemoBuildContext ctx) {
        floor(ctx, 14, 18, 20, 23, "oiled_deck_planking");
        put(ctx, "sea_chest", 15, 1, 20, Direction.NORTH);
        fill(ctx, ctx.at(15, 1, 20), item("sextant", 1), item("captains_log", 1), item("boatswains_whistle", 1),
                new ItemStack(Items.SPYGLASS), item("rope_coil", 16), item("canvas_bolt", 16),
                item("brass_fittings", 16), item("tar_bucket", 1), item("life_ring", 4), item("ships_lantern", 8),
                item("round_shot", 16), item("chain_shot", 16), item("grapple_shot", 16), item("boarding_line", 1),
                item("wyrmscale", 4));
        ctx.set(ctx.at(14, 1, 20), ModBlocks.block("deck_cannon").defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(DeckCannonBlock.LOADED, CannonLoad.ROUND));
        put(ctx, "salvage_winch", 16, 1, 20, Direction.NORTH);
        put(ctx, "signal_cannon", 17, 1, 20, Direction.NORTH);
        put(ctx, "capstan", 19, 1, 20, null);
        put(ctx, "star_drive", 18, 1, 20, Direction.NORTH);
        put(ctx, "lift_drive", 20, 1, 20, Direction.NORTH);
        put(ctx, "cargo_crate", 14, 1, 23, null);
        put(ctx, "cargo_crate", 15, 1, 23, null);
        put(ctx, "cargo_crate", 14, 2, 23, null);
        fill(ctx, ctx.at(15, 1, 23), item("oiled_deck_planking", 64), item("steel_hull_plating", 64),
                item("ship_helm", 1), item("sail", 32), item("wooden_mast", 32));
        put(ctx, "cargo_barrel_rack", 16, 1, 23, Direction.NORTH);
        put(ctx, "ventilator_cowl", 17, 1, 23, Direction.NORTH);
        put(ctx, "deck_winch", 18, 1, 23, Direction.NORTH);
        put(ctx, "rope_pile", 19, 1, 23, null);
        put(ctx, "funnel", 20, 1, 23, null);
        put(ctx, "funnel", 20, 2, 23, null);
        sign(ctx, "gear", 17, 4, 22);
    }

    // A mast to climb, its sails set, and the things that ring, blow and shine.
    private static void rigging(DemoBuildContext ctx) {
        floor(ctx, 21, 18, 27, 23, "whitewashed_deck_planking");
        for (int y = 1; y <= 9; y++) {
            put(ctx, "wooden_mast", 24, y, 22, null);
            put(ctx, "shrouds", 24, y, 21, Direction.NORTH);
        }
        DyeColor[] stripes = {DyeColor.WHITE, DyeColor.RED, DyeColor.WHITE, DyeColor.RED};
        for (int x = 22; x <= 26; x++) {
            if (x != 24) {
                axis(ctx, "spar", x, 8);
                axis(ctx, "spar", x, 3);
                for (int y = 4; y <= 7; y++) {
                    BlockPos pos = ctx.at(x, y, 22);
                    axis(ctx, "sail", x, y);
                    ctx.set(pos, ctx.level().getBlockState(pos)
                            .setValue(Dyes.COLOR, stripes[y - 4]));
                }
            }
        }
        put(ctx, "crows_nest", 24, 10, 22, null);
        put(ctx, "pennant", 25, 9, 22, Direction.EAST);
        put(ctx, "ships_bell", 22, 1, 20, Direction.NORTH);
        put(ctx, "fog_horn", 23, 1, 19, Direction.NORTH);
        put(ctx, "signal_lamp", 25, 1, 19, Direction.NORTH);
        put(ctx, "searchlight", 26, 1, 20, Direction.NORTH);
        sign(ctx, "rigging", 24, 3, 19);
    }

    private static void axis(DemoBuildContext ctx, String id, int x, int y) {
        ctx.set(ctx.at(x, y, 22), ModBlocks.block(id).defaultBlockState()
                .setValue(id.equals("sail") ? BlockStateProperties.HORIZONTAL_AXIS : BlockStateProperties.AXIS,
                        Direction.Axis.X));
    }

    // One NeroShips block by id, turned to face a way where it has one, hung on the wall behind it, lit where it lights.
    private static void put(DemoBuildContext ctx, String id, int x, int y, int z, Direction facing) {
        BlockState state = ModBlocks.block(id).defaultBlockState();
        if (facing != null && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        if (facing != null && state.hasProperty(BlockStateProperties.ATTACH_FACE)) {
            state = state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL);
        }
        if (state.hasProperty(BlockStateProperties.LIT)) {
            state = state.setValue(BlockStateProperties.LIT, true);
        }
        ctx.set(ctx.at(x, y, z), state);
    }

    private static void floor(DemoBuildContext ctx, int x0, int z0, int x1, int z1, String id) {
        Block block = ModBlocks.block(id);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                ctx.set(ctx.at(x, 0, z), block.defaultBlockState());
            }
        }
    }

    private static ItemStack item(String id, int count) {
        ItemLike item = ModItems.item(id);
        return new ItemStack(item, count);
    }

    private static void fill(DemoBuildContext ctx, BlockPos pos, ItemStack... items) {
        if (ctx.level().getBlockEntity(pos) instanceof Container container) {
            for (int i = 0; i < items.length; i++) {
                container.setItem(i, items[i]);
            }
        }
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(ctx.at(x, y, z), List.of(Component.translatable("demo.neroships." + stop + ".title"),
                Component.translatable("demo.neroships." + stop + ".try")));
    }
}
//?}
