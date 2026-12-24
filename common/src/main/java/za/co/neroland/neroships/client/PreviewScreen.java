package za.co.neroland.neroships.client;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullOptions;
import za.co.neroland.neroships.ship.motion.Compass;

/**
 * The launch preview's panel, at the left edge so that the outlined hull stays in sight: what would sail, the six sides
 * to trim, the bow, and the launch. What stands in the way is listed at the right. Every press goes to the server,
 * which surveys the hull again and sends back what the panel shows. Closing it cancels the preview; Look around only
 * hides it. Client only.
 */
public class PreviewScreen extends Screen {

    static final int WIDTH = 170;
    static final int HEIGHT = 222;
    private static final int PAD = 8;
    private static final int LINE = 11;
    private static final int STATS_Y = 24;
    private static final int TRIM_Y = STATS_Y + 3 * LINE + 14;
    private static final int TRIM_ROW = 15;
    private static final int STEP_W = 22;
    private static final int BUTTONS_Y = TRIM_Y + 6 * TRIM_ROW + 4;
    private static final int BUTTON_H = 16;
    private static final int[] STEPS = {5, 1, -1, -5};

    private int left;
    private int top;
    private HelmStyle.Flat launch;
    private HelmStyle.Flat whole;

    public PreviewScreen() {
        super(Component.translatable("neroships.preview.title"));
    }

    @Override
    protected void init() {
        super.init();
        left = 6;
        top = Math.max(2, (height - HEIGHT) / 2);
        int right = left + WIDTH - PAD;
        for (HullOptions.Side side : HullOptions.Side.values()) {
            int y = top + TRIM_Y + side.ordinal() * TRIM_ROW;
            for (int i = 0; i < STEPS.length; i++) {
                int amount = STEPS[i];
                addRenderableWidget(new HelmStyle.Flat(right - (STEPS.length - i) * (STEP_W + 2) + 2, y, STEP_W,
                        TRIM_ROW - 2, Component.literal(amount > 0 ? "-" + amount : "+" + -amount),
                        HelmStyle.Kind.NORMAL,
                        b -> ClientPreview.send(ShipPayloads.PreviewAction.TRIM, side.ordinal(), amount)));
            }
        }
        int half = (WIDTH - 2 * PAD - 4) / 2;
        int x2 = left + PAD + half + 4;
        int y = top + BUTTONS_Y;
        button(left + PAD, y, half, "turn_bow", HelmStyle.Kind.NORMAL,
                () -> ClientPreview.send(ShipPayloads.PreviewAction.TURN_BOW, 0, 0));
        whole = button(x2, y, half, "whole", HelmStyle.Kind.NORMAL,
                () -> ClientPreview.send(ShipPayloads.PreviewAction.RESET, 0, 0));
        y += BUTTON_H + 3;
        button(left + PAD, y, half, "look", HelmStyle.Kind.NORMAL, this::lookAround);
        button(x2, y, half, "cancel", HelmStyle.Kind.NORMAL, this::onClose);
        y += BUTTON_H + 3;
        launch = button(left + PAD, y, WIDTH - 2 * PAD, "launch", HelmStyle.Kind.PRIMARY,
                () -> ClientPreview.send(ShipPayloads.PreviewAction.LAUNCH, 0, 0));
        onView();
    }

    private HelmStyle.Flat button(int x, int y, int w, String key, HelmStyle.Kind kind, Runnable press) {
        return addRenderableWidget(new HelmStyle.Flat(x, y, w, BUTTON_H,
                Component.translatable("neroships.preview.button." + key), kind, b -> press.run()));
    }

    /** A fresh view arrived. */
    void onView() {
        ShipPayloads.LaunchView v = ClientPreview.view();
        if (launch != null && v != null) {
            launch.active = v.ready();
            whole.active = v.changed();
        }
    }

    /** Hides the panel and says how to cut a block; the preview stays. */
    private void lookAround() {
        ClientPreview.setScreen(Minecraft.getInstance(), null);
        ClientNotices.show(new ShipPayloads.ShipNotice(Component.translatable("neroships.notice.look_around"),
                Component.translatable("neroships.notice.look_around.body"), ShipPayloads.ShipNotice.INFO));
    }

    @Override
    public void onClose() {
        ClientPreview.send(ShipPayloads.PreviewAction.CANCEL, 0, 0);
        ClientPreview.end();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // The world behind the panel is what the preview is about: no dimming and no blur.
    //? if >=26.4 {
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        // Nothing behind the panel.
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Nothing behind the panel.
    }
    *///?} else if >=1.20.2 {
    /*@Override
    public void renderBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Nothing behind the panel.
    }
    *///?}

    //? if >=26.4 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        drawPanels(graphics);
        super.extractRenderState(graphics);
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        drawPanels(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }
    *///?} else {
    /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        drawPanels(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    *///?}

    private void drawPanels(GuiGraphicsExtractor g) {
        ShipPayloads.LaunchView v = ClientPreview.view();
        if (v == null) {
            return;
        }
        HelmStyle.frame(g, left, top, WIDTH, HEIGHT, HelmStyle.PANEL, HelmStyle.EDGE);
        String state = Component.translatable(v.ready() ? "neroships.preview.ready" : "neroships.preview.blocked")
                .getString();
        int chip = HelmStyle.chipWidth(font, state);
        HelmStyle.fitted(g, font, title.getString(), left + PAD, top + 8, WIDTH - 3 * PAD - chip, HelmStyle.TEXT,
                HelmStyle.Align.LEFT);
        HelmStyle.chip(g, font, state, left + WIDTH - PAD - chip, top + 6, v.ready() ? HelmStyle.GOOD
                : HelmStyle.DANGER, HelmLayout.DARK);

        Cell s = v.size();
        int col = (WIDTH - 2 * PAD) / 2;
        int y = top + STATS_Y;
        stat(g, 0, y, col, "blocks", String.valueOf(v.blocks()));
        stat(g, 1, y, col, "size", s.x() + "x" + s.z() + "x" + s.y());
        boolean known = v.tonnes() > 0;
        stat(g, 0, y + LINE, col, "weight", known ? number(v.tonnes()) + " t" : "-");
        stat(g, 1, y + LINE, col, "draft", known ? number(v.draft()) : "-");
        stat(g, 0, y + 2 * LINE, col, "under", Double.isNaN(v.under()) ? "-" : number(v.under()));
        stat(g, 1, y + 2 * LINE, col, "bow", Component.translatable(Compass.pointKey(Compass.bearing(
                Heading.values()[v.bow() & 3], 0))).getString());

        HelmStyle.divider(g, left + PAD, top + TRIM_Y - 14, WIDTH - 2 * PAD);
        HelmStyle.caption(g, font, Component.translatable("neroships.preview.trim"), left + PAD, top + TRIM_Y - 9);
        for (HullOptions.Side side : HullOptions.Side.values()) {
            HelmStyle.fitted(g, font, Component.translatable("neroships.preview.side."
                    + side.name().toLowerCase(Locale.ROOT)).getString(), left + PAD,
                    top + TRIM_Y + side.ordinal() * TRIM_ROW + 3, WIDTH - 2 * PAD - 4 * (STEP_W + 2) - 4,
                    HelmStyle.TEXT, HelmStyle.Align.LEFT);
        }
        drawProblems(g, v);
    }

    private void stat(GuiGraphicsExtractor g, int column, int y, int width, String key, String value) {
        int x = left + PAD + column * width;
        int gap = column == 0 ? 6 : 0;
        int w = font.width(value);
        HelmStyle.fitted(g, font, Component.translatable("neroships.preview.stat." + key).getString(), x, y,
                width - gap - w - 4, HelmStyle.SUBTLE, HelmStyle.Align.LEFT);
        HelmStyle.fitted(g, font, value, x, y, width - gap, HelmStyle.TEXT, HelmStyle.Align.RIGHT);
    }

    private static String number(double n) {
        return String.format(Locale.ROOT, "%.1f", n);
    }

    /** What stops the launch, then what is worth knowing, each with its fix, then how to cut a block; at the right. */
    private void drawProblems(GuiGraphicsExtractor g, ShipPayloads.LaunchView v) {
        int w = Math.min(170, width - WIDTH - 24);
        if (w < 60) {
            return;
        }
        List<Component> hint = List.of(Component.translatable("neroships.preview.hint"));
        int x = width - w - 6;
        int h = PAD - 3 + linesHeight(v.blockers(), w) + linesHeight(v.warnings(), w) + linesHeight(hint, w);
        HelmStyle.frame(g, x, top, w, h, HelmStyle.PANEL, HelmStyle.EDGE);
        int y = problems(g, v.blockers(), x, top + PAD - 1, w, HelmStyle.DANGER, HelmStyle.TEXT);
        y = problems(g, v.warnings(), x, y, w, HelmStyle.WARN, HelmStyle.TEXT);
        problems(g, hint, x, y, w, HelmStyle.EDGE, HelmStyle.SUBTLE);
    }

    private int linesHeight(List<Component> lines, int w) {
        int h = 0;
        for (Component line : lines) {
            h += font.split(line, w - 2 * PAD - 4).size() * 10 + 4;
        }
        return h;
    }

    private int problems(GuiGraphicsExtractor g, List<Component> lines, int x, int y, int w, int colour, int text) {
        for (Component line : lines) {
            int from = y;
            for (FormattedCharSequence part : font.split(line, w - 2 * PAD - 4)) {
                g.text(font, part, x + PAD + 4, y, text, false);
                y += 10;
            }
            g.fill(x + PAD - 2, from - 1, x + PAD, y - 1, colour);
            y += 4;
        }
        return y;
    }
}
