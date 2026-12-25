package za.co.neroland.neroships.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.neroships.menu.BerthMenu;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;

/**
 * The Berth Marker's screen, in the look of {@link HelmStyle}: whether it takes ships on the water or airships, how a ship lies, the berth's length and beam and its
 * distance from the marker. It stands at the left edge and leaves the world undimmed, because the berth's outline on
 * the water is what is being set. Every press is a vanilla menu button; the server changes the marker. Client only.
 */
public class BerthScreen extends AbstractContainerScreen<BerthMenu> {

    private static final int WIDTH = 176;
    private static final int HEIGHT = 204;
    private static final int PAD = 10;
    private static final int INNER = WIDTH - 2 * PAD;
    private static final int GAP = 4;
    private static final int KIND_Y = 36;
    private static final int LIE_Y = 70;
    private static final int LIE_H = 18;
    private static final int ROWS_Y = 120;
    private static final int ROW = 20;
    private static final int STEP_W = 20;
    private static final String[] SETTINGS = {"length", "beam", "offset"};
    private static final String[] STEPS = {"-5", "-1", "+1", "+5"};

    private BerthPlan shown;

    public BerthScreen(BerthMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        leftPos = Math.min(12, leftPos);
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        shown = menu.plan();
        int half = (INNER - GAP) / 2;
        for (int i = 0; i < 2; i++) {
            boolean tower = i == 1;
            addRenderableWidget(new HelmStyle.Flat(leftPos + PAD + i * (half + GAP), topPos + KIND_Y, half, LIE_H,
                    Component.translatable(tower ? "neroships.berth.kind.tower" : "neroships.berth.kind.water"),
                    tower == shown.tower() ? HelmStyle.Kind.PRIMARY : HelmStyle.Kind.NORMAL,
                    b -> press(tower ? BerthMenu.BUTTON_TOWER : BerthMenu.BUTTON_WATER)));
        }
        for (Lie lie : Lie.values()) {
            int i = lie.ordinal();
            addRenderableWidget(new HelmStyle.Flat(leftPos + PAD + (i % 2) * (half + GAP),
                    topPos + LIE_Y + (i / 2) * (LIE_H + GAP), half, LIE_H,
                    Component.translatable("neroships.berth.lie." + lie.name().toLowerCase(java.util.Locale.ROOT)),
                    lie == shown.lie() ? HelmStyle.Kind.PRIMARY : HelmStyle.Kind.NORMAL,
                    b -> press(BerthMenu.BUTTON_LIE + i)));
        }
        for (int row = 0; row < SETTINGS.length; row++) {
            for (int step = 0; step < STEPS.length; step++) {
                int id = BerthMenu.stepButton(BerthMenu.LENGTH + row, step);
                HelmStyle.Flat button = new HelmStyle.Flat(
                        leftPos + WIDTH - PAD - (STEPS.length - step) * (STEP_W + 1) + 1,
                        topPos + ROWS_Y + row * ROW, STEP_W, ROW - 4, Component.literal(STEPS[step]),
                        HelmStyle.Kind.NORMAL, b -> press(id));
                button.active = !shown.equals(BerthMenu.pressed(shown, id));
                addRenderableWidget(button);
            }
        }
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (!menu.plan().equals(shown)) {
            rebuild();
        }
    }

    @Override
    //? if >=26.4 {
    public void extractBackground(GuiGraphicsExtractor graphics) {
    //?} else {
    /*public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    *///?}
        HelmStyle.frame(graphics, leftPos, topPos, WIDTH, HEIGHT, HelmStyle.PANEL, HelmStyle.EDGE);
        graphics.fill(leftPos, topPos, leftPos + WIDTH, topPos + 2, HelmStyle.ACCENT);
    }

    @Override
    //? if >=26.4 {
    protected void extractLabels(GuiGraphicsExtractor graphics) {
    //?} else {
    /*protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    *///?}
        BerthPlan plan = menu.plan();
        HelmStyle.fitted(graphics, font, title.getString(), PAD, PAD, INNER, HelmStyle.TEXT, HelmStyle.Align.LEFT);
        HelmStyle.caption(graphics, font, Component.translatable("neroships.berth.kind"), PAD, KIND_Y - 9);
        HelmStyle.caption(graphics, font, Component.translatable("neroships.berth.lie"), PAD, LIE_Y - 9);
        int[] values = {plan.length(), plan.beam(), plan.offset()};
        for (int row = 0; row < SETTINGS.length; row++) {
            int y = ROWS_Y + row * ROW + 4;
            HelmStyle.fitted(graphics, font, Component.translatable("neroships.berth." + SETTINGS[row]).getString(),
                    PAD, y, 46, HelmStyle.SUBTLE, HelmStyle.Align.LEFT);
            HelmStyle.fitted(graphics, font, Integer.toString(values[row]), PAD + 48, y, 20, HelmStyle.TEXT,
                    HelmStyle.Align.RIGHT);
        }
        HelmStyle.divider(graphics, PAD, HEIGHT - 26, INNER);
        HelmStyle.fitted(graphics, font, Component.translatable("neroships.berth.hint").getString(), PAD, HEIGHT - 18,
                INNER, HelmStyle.SUBTLE, HelmStyle.Align.LEFT);
    }
}
