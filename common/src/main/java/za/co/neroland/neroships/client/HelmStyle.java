package za.co.neroland.neroships.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * The helm screen's flat look, drawn with plain rectangles and text (no vanilla button textures): a flat button, a
 * switch row, chips, captions, dividers and text fitted to a width (see {@link HelmLayout}). Client only.
 */
public final class HelmStyle {

    public static final int PANEL = 0xF00D1322;
    public static final int EDGE = 0xFF26344F;
    public static final int ACCENT = 0xFF52D9F2;
    public static final int TEXT = HelmLayout.TEXT;
    public static final int SUBTLE = 0xFF93A4BF;
    public static final int WARN = HelmLayout.WARN;
    public static final int GOOD = HelmLayout.GOOD;
    public static final int DANGER = HelmLayout.DANGER;
    public static final int SLATE = HelmLayout.SLATE;
    public static final int FIELD = 0xFF0A0F1C;

    private static final int BUTTON_FILL = 0xFF1A2740;
    private static final int BUTTON_EDGE = SLATE;
    private static final int BUTTON_HOT = 0xFF22355A;
    private static final int PRIMARY_FILL = 0xFF14506A;
    private static final int PRIMARY_HOT = 0xFF1B6886;
    private static final int OFF_FILL = 0xFF131C2E;
    private static final int OFF_EDGE = 0xFF1F2A40;
    private static final int OFF_TEXT = 0xFF5C6B85;
    /** Height of a chip. */
    public static final int CHIP_H = 12;
    /** Switch track size. */
    public static final int SWITCH_W = 22;
    public static final int SWITCH_H = 10;

    private HelmStyle() {
    }

    public enum Align {
        LEFT, CENTRE, RIGHT
    }

    /** A filled rectangle with a one-pixel border. */
    public static void frame(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int fill, int border) {
        graphics.fill(x, y, x + w, y + h, fill);
        graphics.fill(x, y, x + w, y + 1, border);
        graphics.fill(x, y + h - 1, x + w, y + h, border);
        graphics.fill(x, y + 1, x + 1, y + h - 1, border);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
    }

    /** A one-pixel horizontal line. */
    public static void divider(GuiGraphicsExtractor graphics, int x, int y, int w) {
        graphics.fill(x, y, x + w, y + 1, EDGE);
    }

    /** {@code text} at ({@code x}, {@code y}) drawn {@code scale} times its size. */
    public static void text(GuiGraphicsExtractor graphics, Font font, String text, float x, float y, int color,
            float scale) {
        if (scale == 1.0f && x == (int) x && y == (int) y) {
            graphics.text(font, text, (int) x, (int) y, color, false);
            return;
        }
        //? if >=1.21.6 {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
        //?} else {
        /*graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0f);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popPose();
        *///?}
    }

    /**
     * {@code text} fitted into {@code maxWidth} (shrunk, then cut), aligned in the box starting at {@code x}, and
     * centred on a text line starting at {@code y}. Returns the width drawn.
     */
    public static int fitted(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int maxWidth,
            int color, Align align) {
        HelmLayout.Fit fit = HelmLayout.fit(text, maxWidth, font::width);
        float w = font.width(fit.text()) * fit.scale();
        float left = switch (align) {
            case LEFT -> x;
            case CENTRE -> x + (maxWidth - w) / 2.0f;
            case RIGHT -> x + maxWidth - w;
        };
        float top = y + (8.0f - 8.0f * fit.scale()) / 2.0f;
        text(graphics, font, fit.text(), left, top, color, fit.scale());
        return (int) Math.ceil(w);
    }

    /** A small upper-case caption, three quarters size. */
    public static void caption(GuiGraphicsExtractor graphics, Font font, Component caption, int x, int y) {
        text(graphics, font, caption.getString(), x, y, SUBTLE, HelmLayout.MIN_SCALE);
    }

    /** Width of a chip for {@code text}. */
    public static int chipWidth(Font font, String text) {
        return font.width(text) + 10;
    }

    /** A filled pill with its label; {@code x} is its left edge. */
    public static void chip(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int fill,
            int color) {
        int w = chipWidth(font, text);
        graphics.fill(x + 1, y, x + w - 1, y + CHIP_H, fill);
        graphics.fill(x, y + 1, x + w, y + CHIP_H - 1, fill);
        graphics.text(font, text, x + 5, y + 2, color, false);
    }

    /** A filled disc {@code r} pixels about its middle. */
    public static void disc(GuiGraphicsExtractor graphics, int x, int y, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(r * r + r * 0.8 - dy * dy));
            graphics.fill(x - half, y + dy, x + half + 1, y + dy + 1, color);
        }
    }

    /** An on/off switch: the track with its knob at the right when on. */
    public static void switchTrack(GuiGraphicsExtractor graphics, int x, int y, boolean on) {
        int track = on ? ACCENT : SLATE;
        graphics.fill(x + 1, y, x + SWITCH_W - 1, y + SWITCH_H, track);
        graphics.fill(x, y + 1, x + SWITCH_W, y + SWITCH_H - 1, track);
        int kx = on ? x + SWITCH_W - SWITCH_H + 1 : x + 1;
        graphics.fill(kx, y + 1, kx + SWITCH_H - 2, y + SWITCH_H - 1, on ? HelmLayout.DARK : TEXT);
    }

    /** The background of a text field: dark, with an accent border while it has the focus. */
    public static void field(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean focused) {
        frame(graphics, x, y, w, h, FIELD, focused ? ACCENT : EDGE);
    }

    /** What a {@link Flat} button looks like. */
    public enum Kind {
        /** An ordinary button. */
        NORMAL,
        /** The main action of its row. */
        PRIMARY,
        /** A row with a label on the left and an on/off switch on the right. */
        SWITCH
    }

    /** A button that draws itself, on every Minecraft line. */
    public abstract static class Painted extends Button {

        protected Painted(int x, int y, int w, int h, Component label, OnPress onPress) {
            super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
        }

        /** Draws the button where it stands. */
        protected abstract void draw(GuiGraphicsExtractor graphics);

        /** Whether the mouse is over it or the keyboard is on it. */
        protected final boolean hot() {
            return active && (isHovered() || isFocused());
        }

        //? if >=26.4 {
        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            draw(graphics);
        }
        //?} else if >=26.1 {
        /*@Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            draw(graphics);
        }
        *///?} else if >=1.21.11 {
        /*@Override
        protected void renderContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            draw(graphics);
        }
        *///?} else {
        /*@Override
        public void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            draw(graphics);
        }
        *///?}

    }

    /**
     * A flat button: vanilla's {@link Button} (click, sound, keyboard focus, narration) with its own drawing only.
     */
    public static final class Flat extends Painted {

        private final Kind kind;
        private final boolean on;

        public Flat(int x, int y, int w, int h, Component label, Kind kind, boolean on, OnPress onPress) {
            super(x, y, w, h, label, onPress);
            this.kind = kind;
            this.on = on;
        }

        public Flat(int x, int y, int w, int h, Component label, Kind kind, OnPress onPress) {
            this(x, y, w, h, label, kind, false, onPress);
        }

        @Override
        protected void draw(GuiGraphicsExtractor graphics) {
            Font font = Minecraft.getInstance().font;
            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();
            boolean hot = hot();
            int fill;
            int border;
            int color = TEXT;
            if (!active) {
                fill = OFF_FILL;
                border = OFF_EDGE;
                color = OFF_TEXT;
            } else if (kind == Kind.PRIMARY) {
                fill = hot ? PRIMARY_HOT : PRIMARY_FILL;
                border = hot ? TEXT : ACCENT;
            } else {
                fill = hot ? BUTTON_HOT : BUTTON_FILL;
                border = hot ? ACCENT : BUTTON_EDGE;
            }
            frame(graphics, x, y, w, h, fill, border);
            int ty = y + (h - 8) / 2;
            if (kind == Kind.SWITCH) {
                int sx = x + w - 6 - SWITCH_W;
                switchTrack(graphics, sx, y + (h - SWITCH_H) / 2, on);
                fitted(graphics, font, getMessage().getString(), x + 6, ty, sx - x - 12, color, Align.LEFT);
            } else {
                fitted(graphics, font, getMessage().getString(), x + HelmLayout.LABEL_MARGIN / 2, ty,
                        w - HelmLayout.LABEL_MARGIN, color, Align.CENTRE);
            }
        }
    }
}
