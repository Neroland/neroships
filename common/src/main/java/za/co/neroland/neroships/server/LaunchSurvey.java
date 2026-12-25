package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.deck.HullWater;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.buoyancy.Flooding;
import za.co.neroland.neroships.ship.buoyancy.Hydrostatics;
import za.co.neroland.neroships.ship.buoyancy.ShipMass;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.CellRuns;
import za.co.neroland.neroships.ship.hull.HullOptions;
import za.co.neroland.neroships.ship.hull.HullProbe;
import za.co.neroland.neroships.ship.hull.HullScanner;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.transfer.HullPairs;
import za.co.neroland.neroships.ship.transfer.LevelHullProbe;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Looks at a moored hull without changing it: what would sail, where her bow and waterline would be, and what stands in
 * the way of a launch or would trouble her afterwards. The launch itself scans again; this is only ever a report.
 */
public final class LaunchSurvey {

    /** What a marked cell means; the ordinal is its number in the payload. */
    public enum Mark {
        /** Touches the hull but stays behind. */
        LEFT,
        /** Cut out by the player. */
        CUT,
        /** Stops the launch. */
        BLOCKER,
        /** Worth a look, does not stop the launch. */
        WARNING
    }

    /** Most cells marked of one kind. */
    private static final int MAX_LEFT = 256;
    private static final int MAX_PROBLEMS = 48;
    /** Columns read to find how deep the water under the keel is, and how far down. */
    private static final int MAX_COLUMNS = 64;
    private static final int MAX_SOUNDING = 32;

    /** A survey: the view the client gets, and the cells it is about. */
    public record Result(ShipPayloads.LaunchView view, Set<Cell> hull) {
    }

    private final ServerLevel level;
    private final HullOptions options;
    private final Map<Cell, Mark> marks = new LinkedHashMap<>();
    private final List<Component> blockers = new ArrayList<>();
    private final List<Component> warnings = new ArrayList<>();

    private LaunchSurvey(ServerLevel level, HullOptions options) {
        this.level = level;
        this.options = options;
    }

    /** The way the bow of the hull with its helm at {@code helm} points, or null when no helm is there. */
    public static Heading bow(ServerLevel level, BlockPos helm, HullOptions options) {
        BlockState state = level.getBlockState(helm);
        if (!ShipHelmBlock.isHelm(state)) {
            return null;
        }
        Heading facing = state.hasProperty(HorizontalDirectionalBlock.FACING)
                ? ShipBlocks.heading(state.getValue(HorizontalDirectionalBlock.FACING)) : Heading.NORTH;
        return facing.rotate(options.bowTurns());
    }

    /** Warns when the Lift Drives cannot hold {@code tonnes} up, or have nothing to burn. */
    private void flight(List<BlockPos> lifts, double tonnes) {
        double holds = LiftDrives.lift(lifts);
        if (!Flight.holds(holds, tonnes)) {
            warnings.add(Component.translatable("neroships.preview.warn.lift_heavy", Math.round(holds),
                    (long) Math.ceil(tonnes)));
        }
        if (NeroShipsConfig.liftEnergyRate() > 0 && LiftDrives.stored(level, lifts) == 0) {
            warnings.add(Component.translatable("neroships.preview.warn.lift_empty"));
        }
    }

    /** Surveys the hull with its helm at {@code helm} for {@code player}, or null when no helm is there. */
    public static Result of(ServerLevel level, BlockPos helm, HullOptions options, ServerPlayer player) {
        Heading bow = bow(level, helm, options);
        return bow == null ? null : new LaunchSurvey(level, options).survey(helm, bow, player);
    }

    private Result survey(BlockPos helm, Heading bow, ServerPlayer player) {
        HullScanner.Limits limits = ShipTransfer.limits();
        LevelHullProbe world = new LevelHullProbe(level);
        Cell start = ShipBlocks.cell(helm);
        HullScanner.Result scan = HullScanner.scan(start, options.over(world), limits);
        List<Cell> cells = scan.reached().isEmpty() ? List.of(start) : scan.reached();
        Set<Cell> hull = new HashSet<>(cells);
        Cell min = start;
        Cell max = start;
        for (Cell c : cells) {
            min = new Cell(Math.min(min.x(), c.x()), Math.min(min.y(), c.y()), Math.min(min.z(), c.z()));
            max = new Cell(Math.max(max.x(), c.x()), Math.max(max.y(), c.y()), Math.max(max.z(), c.z()));
        }
        Cell size = max.minus(min).offset(1, 1, 1);

        boolean scanned = scan.status() == HullScanner.Status.OK;
        if (!scanned) {
            blockers.add(refusal(scan.status(), limits));
            if (scan.stoppedAt() != null) {
                marks.put(scan.stoppedAt(), Mark.BLOCKER);
            }
        }
        protectedGround(cells, player);
        splitPairs(cells);
        otherHelms(cells, start);

        double waterline = Double.NaN;
        double draft = 0;
        double under = Double.NaN;
        double tonnes = 0;
        if (scanned) {
            ShipMass mass = mass(cells);
            tonnes = mass.total(NeroShipsConfig.massMultiplier());
            Hydrostatics.Floating floating = Hydrostatics.solve(Hydrostatics.Profile.of(relative(cells, min)), tonnes);
            draft = floating.draft();
            waterline = ShipBuoyancy.waterlineAround(level, cells);
            List<BlockPos> lifts = new ArrayList<>();
            for (Cell c : cells) {
                BlockPos at = ShipBlocks.pos(c);
                if (LiftDrives.is(level.getBlockState(at))) {
                    lifts.add(at);
                }
            }
            if (!lifts.isEmpty()) {
                flight(lifts, tonnes);
            }
            boolean onLand = Double.isNaN(waterline) && !lifts.isEmpty();
            // On land with drives aboard she flies from where she stands: nothing about water is a warning for her.
            if (floating.overloaded() && !onLand) {
                warnings.add(Component.translatable("neroships.preview.warn.overloaded"));
            } else if (!floating.overloaded() && !onLand && NeroShipsConfig.shipFlooding()) {
                leaks(cells, min, size, draft);
            }
            if (Double.isNaN(waterline)) {
                if (!onLand) {
                    warnings.add(Component.translatable("neroships.preview.warn.no_water"));
                }
            } else {
                under = depthUnder(cells, hull, waterline) - draft;
                if (under < Math.max(NeroShipsConfig.keelClearance(), 0)) {
                    warnings.add(Component.translatable("neroships.preview.warn.shallow"));
                }
            }
        }
        markLeft(cells, hull, world);
        for (Cell cut : options.cuts()) {
            marks.put(cut, Mark.CUT);
        }

        List<ShipPayloads.MarkedCell> marked = new ArrayList<>(marks.size());
        marks.forEach((cell, mark) -> marked.add(new ShipPayloads.MarkedCell(cell, mark.ordinal())));
        return new Result(new ShipPayloads.LaunchView(start, min, size, CellRuns.encode(cells, min, size), bow.ordinal(),
                waterline, draft, under, tonnes, cells.size(), !options.whole(), List.copyOf(blockers),
                List.copyOf(warnings), List.copyOf(marked), false), hull);
    }

    private static Component refusal(HullScanner.Status status, HullScanner.Limits limits) {
        return switch (status) {
            case TOO_MANY_BLOCKS -> Component.translatable("neroships.preview.block.too_many", limits.maxBlocks());
            case TOO_LARGE -> Component.translatable("neroships.preview.block.too_large", limits.maxSpan());
            case TOO_TALL -> Component.translatable("neroships.preview.block.too_tall", limits.maxHeight());
            case UNLOADED -> Component.translatable("neroships.preview.block.unloaded");
            default -> Component.translatable("neroships.launch.no_helm");
        };
    }

    private void protectedGround(List<Cell> cells, ServerPlayer player) {
        if (player == null || !ClaimChecks.active()) {
            return;
        }
        int found = 0;
        for (Cell c : cells) {
            if (!ClaimChecks.mayInteract(player, level, ShipBlocks.pos(c))) {
                marks.put(c, Mark.BLOCKER);
                if (++found >= MAX_PROBLEMS) {
                    break;
                }
            }
        }
        if (found > 0) {
            blockers.add(Component.translatable("neroships.preview.block.protected"));
        }
    }

    private void splitPairs(List<Cell> cells) {
        if (options.whole()) {
            return;
        }
        List<Cell> split = HullPairs.split(level, cells);
        if (!split.isEmpty()) {
            split.stream().limit(MAX_PROBLEMS).forEach(c -> marks.put(c, Mark.BLOCKER));
            blockers.add(Component.translatable("neroships.preview.block.split"));
        }
    }

    private void otherHelms(List<Cell> cells, Cell helm) {
        int found = 0;
        for (Cell c : cells) {
            if (!c.equals(helm) && ShipHelmBlock.isHelm(level.getBlockState(ShipBlocks.pos(c)))) {
                if (found++ < MAX_PROBLEMS) {
                    marks.putIfAbsent(c, Mark.WARNING);
                }
            }
        }
        if (found > 0) {
            warnings.add(Component.translatable("neroships.preview.warn.second_helm"));
        }
    }

    private ShipMass mass(List<Cell> cells) {
        ShipMass.Builder mass = new ShipMass.Builder();
        int slots = 0;
        for (Cell c : cells) {
            BlockPos pos = ShipBlocks.pos(c);
            BlockState state = level.getBlockState(pos);
            mass.add(ShipBuoyancy.classOf(state));
            BlockEntity be = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            if (be != null) {
                slots += ShipBuoyancy.filledSlots(be);
            }
        }
        return mass.build(ShipMass.cargoOf(slots));
    }

    private static List<Cell> relative(List<Cell> cells, Cell min) {
        List<Cell> out = new ArrayList<>(cells.size());
        for (Cell c : cells) {
            out.add(c.minus(min));
        }
        return out;
    }

    private void leaks(List<Cell> cells, Cell min, Cell size, double draft) {
        Flooding.Grid grid = new Flooding.Grid(size.x(), size.y(), size.z());
        for (Cell c : cells) {
            BlockPos pos = ShipBlocks.pos(c);
            Cell at = c.minus(min);
            grid.set(at.x(), at.y(), at.z(), HullWater.code(level.getBlockState(pos), level, pos));
        }
        Flooding.Breach breach = Flooding.breach(grid, Flooding.layers(grid, draft));
        if (breach.any()) {
            warnings.add(Component.translatable("neroships.preview.warn.leaks", breach.openings()));
        }
    }

    /** The least depth of water, from the waterline down, under the hull's lowest layer. */
    private double depthUnder(List<Cell> cells, Set<Cell> hull, double waterline) {
        int keel = Integer.MAX_VALUE;
        for (Cell c : cells) {
            keel = Math.min(keel, c.y());
        }
        List<Cell> columns = new ArrayList<>();
        for (Cell c : cells) {
            if (c.y() == keel) {
                columns.add(c);
            }
        }
        int step = Math.max(1, (columns.size() + MAX_COLUMNS - 1) / MAX_COLUMNS);
        double least = Double.POSITIVE_INFINITY;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < columns.size(); i += step) {
            Cell c = columns.get(i);
            int y = c.y() - 1;
            while (c.y() - y <= MAX_SOUNDING && level.isLoaded(p.set(c.x(), y, c.z()))
                    && level.getFluidState(p).is(FluidTags.WATER)) {
                y--;
            }
            least = Math.min(least, waterline - (y + 1));
        }
        return Math.max(0, least);
    }

    /** Marks what touches the hull and stays behind because it was cut or trimmed off. */
    private void markLeft(Collection<Cell> cells, Set<Cell> hull, HullProbe world) {
        if (options.whole()) {
            return;
        }
        int found = 0;
        int[][] sides = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (Cell c : cells) {
            for (int[] d : sides) {
                Cell n = c.offset(d[0], d[1], d[2]);
                if (!options.allows(n.x(), n.y(), n.z()) && !hull.contains(n) && !marks.containsKey(n)
                        && world.at(n.x(), n.y(), n.z()) == HullProbe.Kind.HULL) {
                    marks.put(n, Mark.LEFT);
                    if (++found >= MAX_LEFT) {
                        return;
                    }
                }
            }
        }
    }
}
