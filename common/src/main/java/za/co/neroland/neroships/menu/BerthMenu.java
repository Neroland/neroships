package za.co.neroland.neroships.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.Nameplates;
import za.co.neroland.neroships.server.Berths;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;

/**
 * The Berth Marker's menu. It holds no items: the settings of the marker's {@link BerthPlan} are synced as menu
 * data and every change is a vanilla menu button, checked again on the server (the menu still valid, the marker still
 * there, the player's right to change it) and limited to {@value #ACTIONS_PER_SECOND} a second. While it is open the
 * viewer is sent the berth's outline.
 */
public class BerthMenu extends AbstractContainerMenu {

    /** Buttons 0..3 choose a {@link Lie} by index. */
    public static final int BUTTON_LIE = 0;
    /** This button makes it a berth on the water, the next one a tower berth. */
    public static final int BUTTON_WATER = 4;
    public static final int BUTTON_TOWER = 5;
    /** From here, four buttons a setting: the settings in the order of the menu data, the steps of {@link #STEPS}. */
    public static final int BUTTON_STEP = 10;
    /** What the four step buttons add. */
    private static final int[] STEPS = {-5, -1, 1, 5};

    public static final int LIE = 0;
    public static final int LENGTH = 1;
    public static final int BEAM = 2;
    public static final int OFFSET = 3;
    public static final int TOWER = 4;
    private static final int DATA = 5;

    private static final int ACTIONS_PER_SECOND = 12;
    private static final int OUTLINE_TICKS = 20;
    private static final double REACH_BUFFER = 4.0;

    private final BlockPos pos;
    private final ContainerData data;
    private long windowStart;
    private int inWindow;
    private int sinceOutline = OUTLINE_TICKS;

    /** The client's menu. */
    public BerthMenu(int containerId, Inventory inventory) {
        this(containerId, BlockPos.ZERO, new SimpleContainerData(DATA));
    }

    /** The server's menu for {@code marker}. */
    public BerthMenu(int containerId, BerthMarkerBlockEntity marker) {
        this(containerId, marker.getBlockPos(), new ContainerData() {
            @Override
            public int get(int index) {
                BerthPlan plan = marker.plan();
                return switch (index) {
                    case LIE -> plan.lie().ordinal();
                    case LENGTH -> plan.length();
                    case BEAM -> plan.beam();
                    case OFFSET -> plan.offset();
                    default -> plan.tower() ? 1 : 0;
                };
            }

            @Override
            public void set(int index, int value) {
                // Changed by buttons only.
            }

            @Override
            public int getCount() {
                return DATA;
            }
        });
    }

    private BerthMenu(int containerId, BlockPos pos, ContainerData data) {
        super(ModMenus.BERTH.get(), containerId);
        this.pos = pos;
        this.data = data;
        addDataSlots(data);
    }

    /** The plan as last synced. */
    public BerthPlan plan() {
        return new BerthPlan(Lie.byIndex(data.get(LIE)), data.get(LENGTH), data.get(BEAM), data.get(OFFSET),
                data.get(TOWER) != 0);
    }

    /** The button that adds {@code STEPS[step]} to {@code setting}. */
    public static int stepButton(int setting, int step) {
        return BUTTON_STEP + (setting - LENGTH) * STEPS.length + step;
    }

    /** {@code plan} after {@code button}; null for a button there is not. */
    public static BerthPlan pressed(BerthPlan plan, int button) {
        if (button >= BUTTON_LIE && button < BUTTON_LIE + Lie.values().length) {
            return plan.withLie(Lie.byIndex(button - BUTTON_LIE));
        }
        if (button == BUTTON_WATER || button == BUTTON_TOWER) {
            return plan.withTower(button == BUTTON_TOWER);
        }
        int i = button - BUTTON_STEP;
        if (i < 0 || i >= 3 * STEPS.length) {
            return null;
        }
        int by = STEPS[i % STEPS.length];
        return switch (LENGTH + i / STEPS.length) {
            case LENGTH -> plan.withLength(plan.length() + by);
            case BEAM -> plan.withBeam(plan.beam() + by);
            default -> plan.withOffset(plan.offset() + by);
        };
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (!(player instanceof ServerPlayer sp)) {
            return true;
        }
        return sp.isAlive() && marker(sp) != null && sp.isWithinBlockInteractionRange(pos, REACH_BUFFER);
    }

    private BerthMarkerBlockEntity marker(ServerPlayer player) {
        return player.level().getBlockEntity(pos) instanceof BerthMarkerBlockEntity marker ? marker : null;
    }

    private boolean charge() {
        long now = System.nanoTime();
        if (now - windowStart >= 1_000_000_000L) {
            windowStart = now;
            inWindow = 0;
        }
        return ++inWindow <= ACTIONS_PER_SECOND;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer sp) || !stillValid(sp) || !charge()
                || !Nameplates.mayLetter((ServerLevel) sp.level(), pos, sp)) {
            return false;
        }
        BerthMarkerBlockEntity marker = marker(sp);
        BerthPlan next = pressed(marker.plan(), id);
        if (next == null) {
            return false;
        }
        marker.setPlan(next);
        Berths.sendPlan(sp, marker, OUTLINE_TICKS * 2);
        return true;
    }

    /** Each server tick of a viewer whose menu this is: the outline is kept up. */
    public void tick(ServerPlayer viewer) {
        if (++sinceOutline >= OUTLINE_TICKS) {
            sinceOutline = 0;
            BerthMarkerBlockEntity marker = marker(viewer);
            if (marker != null) {
                Berths.sendPlan(viewer, marker, OUTLINE_TICKS * 2);
            }
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer sp && marker(sp) != null) {
            Berths.sendPlan(sp, marker(sp), Berths.OUTLINE_AFTER);
        }
    }
}
