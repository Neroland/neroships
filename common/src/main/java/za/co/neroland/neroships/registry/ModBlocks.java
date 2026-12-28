package za.co.neroland.neroships.registry;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.BerthMarkerBlock;
import za.co.neroland.neroships.block.AnchorBlock;
import za.co.neroland.neroships.block.BuoyBlock;
import za.co.neroland.neroships.block.CapstanBlock;
import za.co.neroland.neroships.block.CargoCrateBlock;
import za.co.neroland.neroships.block.CargoHoistBlock;
import za.co.neroland.neroships.block.CargoRackBlock;
import za.co.neroland.neroships.block.DeckCannonBlock;
import za.co.neroland.neroships.block.FaceFittingBlock;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.block.FogHornBlock;
import za.co.neroland.neroships.block.FunnelBlock;
import za.co.neroland.neroships.block.GangwayBlock;
import za.co.neroland.neroships.block.HammockBlock;
import za.co.neroland.neroships.block.HarbourLightBlock;
import za.co.neroland.neroships.block.InstrumentBlock;
import za.co.neroland.neroships.block.LiftDriveBlock;
import za.co.neroland.neroships.block.SalvageWinchBlock;
import za.co.neroland.neroships.block.StarDriveBlock;
import za.co.neroland.neroships.block.NameboardBlock;
import za.co.neroland.neroships.block.PennantBlock;
import za.co.neroland.neroships.block.PlaqueBlock;
import za.co.neroland.neroships.block.PropellerBlock;
import za.co.neroland.neroships.block.SailBlock;
import za.co.neroland.neroships.block.SeatBlock;
import za.co.neroland.neroships.block.ShapedBlock;
import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.block.ShipLanternBlock;
import za.co.neroland.neroships.block.ShipPillarBlock;
import za.co.neroland.neroships.block.ShipsBellBlock;
import za.co.neroland.neroships.block.SignalCannonBlock;
import za.co.neroland.neroships.block.SignalLampBlock;
import za.co.neroland.neroships.block.VanillaShapes;

/**
 * NeroShips' blocks, registered cross-loader through Neroland Core's {@link RegistrationProvider}, one per block row of
 * {@link ContentTable} and in its order (so a stair's or slab's full block is registered before it). The row's
 * archetype picks the class; its sound, map colour, strength and light fill the properties.
 */
public final class ModBlocks {

    public static final RegistrationProvider<Block> BLOCKS =
            RegistrationProvider.get(Registries.BLOCK, NeroShipsCommon.MOD_ID);

    public static final String SHIP_HELM_ID = "ship_helm";

    private static final Map<String, RegistryEntry<Block>> BY_ID = new LinkedHashMap<>();

    static {
        for (ContentTable.Row row : ContentTable.ROWS) {
            if (row.isBlock()) {
                BY_ID.put(row.id(), BLOCKS.register(row.id(), key -> create(row, properties(row, key))));
            }
        }
    }

    public static final RegistryEntry<Block> SHIP_HELM = BY_ID.get(SHIP_HELM_ID);

    private ModBlocks() {
    }

    /** Classload-forcing no-op (common init step 3). */
    public static void init() {
    }

    /** The registered block of content id {@code id}. */
    public static RegistryEntry<Block> entry(String id) {
        RegistryEntry<Block> entry = BY_ID.get(id);
        if (entry == null) {
            throw new IllegalArgumentException("no NeroShips block " + id);
        }
        return entry;
    }

    public static Block block(String id) {
        return entry(id).get();
    }

    /** Every registered block, in tab order. */
    public static Map<String, RegistryEntry<Block>> all() {
        return java.util.Collections.unmodifiableMap(BY_ID);
    }

    private static Block create(ContentTable.Row row, BlockBehaviour.Properties p) {
        return switch (row.archetype()) {
            case "cube" -> row.has("container") ? new CargoCrateBlock(p) : new Block(p);
            case "stairs" -> new VanillaShapes.Stairs(block(row.base()).defaultBlockState(), p);
            case "slab" -> new SlabBlock(p);
            case "glass_cube" -> new VanillaShapes.Porthole(p);
            case "pane" -> new VanillaShapes.Railing(p);
            case "ladder" -> new VanillaShapes.Ladder(p);
            case "door" -> row.sound().equals("METAL") ? new VanillaShapes.Door(VanillaShapes.STEEL, p)
                    : new VanillaShapes.Door(p);
            case "trapdoor" -> row.sound().equals("METAL") ? new VanillaShapes.Hatch(VanillaShapes.STEEL, p)
                    : new VanillaShapes.Hatch(p);
            case "pillar" -> new ShipPillarBlock(p, row);
            case "lantern" -> new ShipLanternBlock(p, "stern_lantern".equals(row.id()));
            case "face_attached" -> faceAttached(row, p);
            case "toggle_light" -> new SignalLampBlock(p, row);
            case "two_cell" -> new HammockBlock(p, row);
            case "dyeable_panel" -> new SailBlock(p, row);
            case "dyeable_wall" -> new PennantBlock(p, row);
            case "floor_axis" -> new GangwayBlock(p, row);
            case "floats_on_water" -> new BuoyBlock(p, row);
            case "plain" -> plain(row, p);
            case "horizontal" -> horizontal(row, p);
            default -> throw new IllegalStateException(row.id() + ": unknown archetype " + row.archetype());
        };
    }

    private static Block plain(ContentTable.Row row, BlockBehaviour.Properties p) {
        return switch (row.id()) {
            case "capstan" -> new CapstanBlock(p, row);
            case "funnel" -> new FunnelBlock(p, row);
            case "harbour_light" -> new HarbourLightBlock(p, row);
            default -> new ShapedBlock(p, row);
        };
    }

    private static Block faceAttached(ContentTable.Row row, BlockBehaviour.Properties p) {
        if (row.has("anchor_point")) {
            return new AnchorBlock(p, row);
        }
        if (row.has("nameplate")) {
            return new PlaqueBlock(p, row);
        }
        return new FaceFittingBlock(p, row);
    }

    private static Block horizontal(ContentTable.Row row, BlockBehaviour.Properties p) {
        if (row.has("nameplate")) {
            return new NameboardBlock(p, row);
        }
        if (row.has("berth")) {
            return new BerthMarkerBlock(p, row);
        }
        if (row.has("hoist")) {
            return new CargoHoistBlock(p, row);
        }
        if (row.has("lift")) {
            return new LiftDriveBlock(p, row);
        }
        if (row.has("star")) {
            return new StarDriveBlock(p, row);
        }
        if (row.has("spins")) {
            return new PropellerBlock(p, row);
        }
        if (row.has("signal_cannon")) {
            return new SignalCannonBlock(p, row);
        }
        if (row.has("deck_cannon")) {
            return new DeckCannonBlock(p, row);
        }
        if (row.has("winch")) {
            return new SalvageWinchBlock(p, row);
        }
        if (row.has("fog_horn")) {
            return new FogHornBlock(p, row);
        }
        if (row.has("rings_on_use")) {
            return new ShipsBellBlock(p, row);
        }
        if (row.has("helm")) {
            return new ShipHelmBlock(p, row);
        }
        if (row.has("seat")) {
            return new SeatBlock(p, row);
        }
        if (row.has("container")) {
            return new CargoRackBlock(p, row);
        }
        return switch (row.id()) {
            case "binnacle" -> new InstrumentBlock(p, row, InstrumentBlock.Instrument.BINNACLE);
            case "depth_sounder" -> new InstrumentBlock(p, row, InstrumentBlock.Instrument.DEPTH_SOUNDER);
            case "ticket_box" -> new InstrumentBlock(p, row, InstrumentBlock.Instrument.TICKET_BOX);
            case "chart_table" -> new InstrumentBlock(p, row, InstrumentBlock.Instrument.CHART_TABLE);
            default -> new FittingBlock(p, row);
        };
    }

    private static BlockBehaviour.Properties properties(ContentTable.Row row, ResourceKey<Block> key) {
        BlockBehaviour.Properties p = PropertiesCompat.block(key)
                .mapColor(mapColor(row.mapColor()))
                .strength(row.hardness(), row.resistance())
                .sound(sound(row.sound()));
        if (row.light() > 0) {
            int light = row.light();
            p = row.litOnly()
                    ? p.lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? light : 0)
                    : p.lightLevel(state -> light);
        }
        if (!row.occludes()) {
            p = p.noOcclusion();
        }
        switch (row.archetype()) {
            case "glass_cube" -> p = p.isValidSpawn((s, g, pos, type) -> false)
                    .isRedstoneConductor((s, g, pos) -> false)
                    .isSuffocating((s, g, pos) -> false);
            case "door", "ladder", "lantern", "two_cell", "floats_on_water", "face_attached", "dyeable_wall" ->
                    p = p.pushReaction(PushReaction.POPPED);
            default -> {
            }
        }
        if ("WOOD".equals(row.sound()) || "WOOL".equals(row.sound())) {
            p = p.ignitedByLava();
        }
        return p;
    }

    // 26.4 made block sounds a registry (BlockSoundSet keys); before it they are SoundType constants.
    //? if >=26.4 {
    static ResourceKey<BlockSoundSet> sound(String name) {
        return switch (name) {
            case "WOOD" -> BlockSoundSets.WOOD;
            case "METAL" -> BlockSoundSets.METAL;
            case "GLASS" -> BlockSoundSets.GLASS;
            case "WOOL" -> BlockSoundSets.WOOL;
            case "LADDER" -> BlockSoundSets.LADDER;
            case "LANTERN" -> BlockSoundSets.LANTERN;
            case "CHAIN" -> BlockSoundSets.CHAIN;
            case "COPPER" -> BlockSoundSets.COPPER;
            default -> throw new IllegalArgumentException("unknown sound " + name);
        };
    }
    //?} else {
    /*static SoundType sound(String name) {
        return switch (name) {
            case "WOOD" -> SoundType.WOOD;
            case "METAL" -> SoundType.METAL;
            case "GLASS" -> SoundType.GLASS;
            case "WOOL" -> SoundType.WOOL;
            case "LADDER" -> SoundType.LADDER;
            case "LANTERN" -> SoundType.LANTERN;
            case "CHAIN" -> SoundType.CHAIN;
            case "COPPER" -> SoundType.COPPER;
            default -> throw new IllegalArgumentException("unknown sound " + name);
        };
    }
    *///?}

    static MapColor mapColor(String name) {
        return switch (name) {
            case "WOOD" -> MapColor.WOOD;
            case "STONE" -> MapColor.STONE;
            case "PODZOL" -> MapColor.PODZOL;
            case "SAND" -> MapColor.SAND;
            case "METAL" -> MapColor.METAL;
            case "COLOR_LIGHT_BLUE" -> MapColor.COLOR_LIGHT_BLUE;
            case "SNOW" -> MapColor.SNOW;
            case "COLOR_RED" -> MapColor.COLOR_RED;
            case "COLOR_BLACK" -> MapColor.COLOR_BLACK;
            case "COLOR_GREEN" -> MapColor.COLOR_GREEN;
            case "COLOR_YELLOW" -> MapColor.COLOR_YELLOW;
            case "COLOR_ORANGE" -> MapColor.COLOR_ORANGE;
            case "QUARTZ" -> MapColor.QUARTZ;
            case "GOLD" -> MapColor.GOLD;
            case "WOOL" -> MapColor.WOOL;
            default -> throw new IllegalArgumentException("unknown map colour " + name);
        };
    }

    /** The id of a NeroShips block (for the gallery and tests). */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path);
    }
}
