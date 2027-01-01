package za.co.neroland.neroships.client;

import java.util.function.ToIntFunction;

/**
 * The helm screen's layout rules, kept free of Minecraft classes so they can be tested on a plain JVM: the panel's
 * three-column grid, how a label is fitted into a width (shrunk to at most {@link #MIN_SCALE}, then cut with an
 * ellipsis), which state chip a ship shows, how its size is put into words, when Rename may be pressed, and the
 * panel's height for the rows shown.
 */
public final class HelmLayout {

    /** Panel width. */
    public static final int WIDTH = 280;
    /** Padding inside the panel. */
    public static final int PAD = 10;
    /** Gap between grid columns. */
    public static final int GAP = 4;
    /** Grid columns. */
    public static final int COLUMNS = 3;
    /** Width inside the padding. */
    public static final int INNER = WIDTH - 2 * PAD;
    /** One grid column's width: three columns and two gaps fill {@link #INNER}. */
    public static final int COLUMN = (INNER - (COLUMNS - 1) * GAP) / COLUMNS;
    /** Height of a button or field row. */
    public static final int ROW = 20;
    /** Gap between two rows of a section. */
    public static final int ROW_GAP = 4;
    /** The smallest scale a label is shrunk to before it is cut. */
    public static final float MIN_SCALE = 0.75f;
    /** Room left around a button's label (four pixels each side). */
    public static final int LABEL_MARGIN = 8;
    /** Crew entries per page. */
    public static final int PER_PAGE = 6;
    /** Height of a crew list row. */
    public static final int LIST_ROW = 16;
    public static final String ELLIPSIS = "...";

    // Main page rows, as offsets from the panel's top.
    /** The ship's name and the state chips. */
    public static final int HEADER_Y = PAD;
    /** Owner and your role. */
    public static final int SUBTITLE_Y = 26;
    public static final int DIVIDER_1 = 38;
    /** First row of stat tiles (caption, then value). */
    public static final int STATS_Y = 44;
    /** A stat tile: caption height plus gap, then the value. */
    public static final int TILE_VALUE = 8;
    public static final int TILE = 22;
    public static final int DIVIDER_2 = STATS_Y + 2 * TILE;
    /** "BRIDGE" caption, then its buttons. */
    public static final int BRIDGE_CAPTION_Y = DIVIDER_2 + 6;
    public static final int BRIDGE_Y = BRIDGE_CAPTION_Y + 8;
    /** "SHIP" caption, then its rows. */
    public static final int SHIP_CAPTION_Y = BRIDGE_Y + ROW + 8;
    public static final int SHIP_Y = SHIP_CAPTION_Y + 8;
    /** Space between the last row and the footer's divider, and the divider and the footer. */
    public static final int FOOTER_GAP = 6;
    /** Status lines shown in the footer. */
    public static final int STATUS_LINES = 2;

    private HelmLayout() {
    }

    // ---- grid ----------------------------------------------------------------------------------------------

    /** X of grid column {@code column} (0 to 2), from the panel's left edge. */
    public static int columnX(int column) {
        return PAD + column * (COLUMN + GAP);
    }

    /** Width of {@code columns} adjacent grid columns with the gaps between them. */
    public static int span(int columns) {
        return columns * COLUMN + (columns - 1) * GAP;
    }

    // ---- main page height ----------------------------------------------------------------------------------

    /**
     * How many rows the SHIP section has: the name and the visitors switch for a manager, the peace switch too where the
     * seas are dangerous, and the claim button on a ship without an owner (which nobody manages).
     */
    public static int shipRows(boolean manage, boolean claim, boolean danger) {
        return (manage ? danger ? 3 : 2 : 0) + (claim ? 1 : 0);
    }

    /** Top of the footer's divider, from the panel's top. */
    public static int footerDivider(int shipRows) {
        int bottom = shipRows == 0 ? BRIDGE_Y + ROW : SHIP_Y + shipRows * ROW + (shipRows - 1) * ROW_GAP;
        return bottom + FOOTER_GAP;
    }

    /** Top of the footer row (status text and the Done button). */
    public static int footerY(int divider) {
        return divider + 1 + FOOTER_GAP;
    }

    /** The main page's height for the rows shown: no dead space below the footer. */
    public static int mainHeight(int shipRows) {
        return footerY(footerDivider(shipRows)) + ROW + PAD;
    }

    /** Height of a small button: Back, Route and the page arrows. */
    public static final int SMALL_ROW = 16;
    /** The Route button stands in the second tile row, right of the draft. */
    public static final int ROUTE_BUTTON_Y = STATS_Y + TILE + 2;

    // ---- crew page -----------------------------------------------------------------------------------------

    public static final int CREW_CHIPS_Y = 30;
    public static final int CREW_ADD_Y = 50;
    public static final int CREW_LIST_Y = CREW_ADD_Y + ROW + 6;
    public static final int CREW_PAGER_Y = CREW_LIST_Y + PER_PAGE * LIST_ROW + 4;
    public static final int CREW_DIVIDER = CREW_PAGER_Y + 16 + FOOTER_GAP;
    /** The Remove button of a list row. */
    public static final int REMOVE_W = 48;
    public static final int REMOVE_X = WIDTH - PAD - REMOVE_W - 2;

    // ---- route page (the crew page's rows, with these columns) -----------------------------------------------

    public static final int ROUTE_NAME_X = PAD + 34;
    public static final int ROUTE_REMOVE_W = 15;
    public static final int ROUTE_REMOVE_X = WIDTH - PAD - ROUTE_REMOVE_W - 2;
    public static final int ROUTE_SAIL_W = 38;
    public static final int ROUTE_SAIL_X = ROUTE_REMOVE_X - 4 - ROUTE_SAIL_W;
    /** The stop's cargo order. */
    public static final int ROUTE_CARGO_W = 42;
    public static final int ROUTE_CARGO_X = ROUTE_SAIL_X - 4 - ROUTE_CARGO_W;
    /** The distance and direction, left of the buttons. */
    public static final int ROUTE_WAY_X = ROUTE_CARGO_X - 60;

    /** The Ferry button stands beside the route page's chip. */
    public static final int FERRY_BUTTON_Y = CREW_CHIPS_Y - 2;

    // ---- ferry page (the crew page's height) -----------------------------------------------------------------

    /** The switch, then the fare row, then the facts and the hint. */
    public static final int FERRY_SWITCH_Y = CREW_ADD_Y;

    public static final int FERRY_FARE_Y = FERRY_SWITCH_Y + ROW + ROW_GAP;
    public static final int FERRY_FACTS_Y = FERRY_FARE_Y + ROW + 10;
    public static final int FERRY_FACT = 14;
    public static final int FERRY_HINT_Y = FERRY_FACTS_Y + 3 * FERRY_FACT + 4;
    public static final int FERRY_HINT_LINES = 3;
    /** Who the fares go to, where there is a choice; the hint then moves down. */
    public static final int FERRY_PAYEE_Y = FERRY_FACTS_Y + 3 * FERRY_FACT - 1;
    public static final int FERRY_PAYEE_H = 16;
    public static final int FERRY_HINT_LOW_Y = FERRY_PAYEE_Y + FERRY_PAYEE_H + 4;
    /** The four fare buttons stand in the grid's second and third columns. */
    public static final int[] FERRY_STEPS = {-10, -1, 1, 10};
    public static final int FERRY_STEP_W = (span(2) - 3 * GAP) / 4;

    /** X of fare button {@code i}, from the panel's left edge. */
    public static int ferryStepX(int i) {
        return columnX(1) + i * (FERRY_STEP_W + GAP);
    }

    /** The fare after a step, kept between 0 and {@code max}. */
    public static int fareAfter(int fare, int step, int max) {
        return Math.max(0, Math.min(max, Math.min(fare, max) + step));
    }

    // ---- the Star Chart (the crew page's height) -------------------------------------------------------------

    /** The state on the left of the chip row; the Star Drives' charge gets the rest. */
    public static final int STARS_STATE_W = 154;
    public static final int STARS_CHART_Y = CREW_CHIPS_Y + 17;
    public static final int STARS_CHART_H = 110;
    /** What is known of the chosen world, with the Set off button at its right. */
    public static final int STARS_INFO_Y = STARS_CHART_Y + STARS_CHART_H + 6;

    /** The crew, route and ferry pages' fixed height. */
    public static final int CREW_HEIGHT = footerY(CREW_DIVIDER) + ROW + PAD;
    /** The tallest the panel gets (an owner on dangerous seas, three SHIP rows); the screen is made this size. */
    public static final int MAX_HEIGHT = Math.max(mainHeight(3), CREW_HEIGHT);

    /** Pages needed for {@code entries} names. */
    public static int pages(int entries) {
        return Math.max(1, (entries + PER_PAGE - 1) / PER_PAGE);
    }

    // ---- text fitting --------------------------------------------------------------------------------------

    /**
     * The scale a label of width {@code textWidth} is drawn at to fit {@code maxWidth}: 1 when it fits, smaller down
     * to {@link #MIN_SCALE}, and {@link #MIN_SCALE} when even that is too wide (the label is then cut, see
     * {@link #ellipsize}).
     */
    public static float fitScale(int textWidth, int maxWidth) {
        if (textWidth <= maxWidth || textWidth <= 0) {
            return 1.0f;
        }
        return Math.max(MIN_SCALE, (float) maxWidth / textWidth);
    }

    /** True when a label must be cut even at {@link #MIN_SCALE}. */
    public static boolean needsCut(int textWidth, int maxWidth) {
        return textWidth * MIN_SCALE > maxWidth;
    }

    /**
     * {@code text} cut to fit {@code maxWidth} with {@link #ELLIPSIS} at the end, or unchanged when it fits.
     * {@code width} measures a string.
     */
    public static String ellipsize(String text, int maxWidth, ToIntFunction<String> width) {
        if (width.applyAsInt(text) <= maxWidth) {
            return text;
        }
        int room = maxWidth - width.applyAsInt(ELLIPSIS);
        if (room <= 0) {
            return "";
        }
        int end = text.length();
        while (end > 0 && width.applyAsInt(text.substring(0, end)) > room) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + ELLIPSIS;
    }

    /** A label as drawn: the text (cut when needed) and the scale it is drawn at. */
    public record Fit(String text, float scale) {
    }

    /** Fits {@code text} into {@code maxWidth}: shrunk first, then cut at {@link #MIN_SCALE}. */
    public static Fit fit(String text, int maxWidth, ToIntFunction<String> width) {
        int w = width.applyAsInt(text);
        float scale = fitScale(w, maxWidth);
        if (!needsCut(w, maxWidth)) {
            return new Fit(text, scale);
        }
        return new Fit(ellipsize(text, (int) Math.floor(maxWidth / MIN_SCALE), width), MIN_SCALE);
    }

    /**
     * {@code text} broken at spaces into at most {@code maxLines} lines of at most {@code maxWidth}; a word longer than
     * a line is cut, and the last line ends with {@link #ELLIPSIS} when text is left over.
     */
    public static java.util.List<String> wrap(String text, int maxWidth, int maxLines, ToIntFunction<String> width) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        String rest = text == null ? "" : text.strip();
        while (!rest.isEmpty() && lines.size() < maxLines) {
            if (width.applyAsInt(rest) <= maxWidth) {
                lines.add(rest);
                rest = "";
                break;
            }
            int end = rest.length();
            while (end > 1 && width.applyAsInt(rest.substring(0, end)) > maxWidth) {
                end--;
            }
            int space = rest.lastIndexOf(' ', end);
            int cut = space > 0 && rest.charAt(end) != ' ' ? space : end;
            lines.add(rest.substring(0, cut).stripTrailing());
            rest = rest.substring(cut).stripLeading();
        }
        if (!rest.isEmpty() && !lines.isEmpty()) {
            int last = lines.size() - 1;
            lines.set(last, ellipsize(lines.get(last) + " " + rest, maxWidth, width));
        }
        return lines;
    }

    // ---- state chips ---------------------------------------------------------------------------------------

    public static final int SLATE = 0xFF2E4266;
    public static final int DARK = 0xFF0D1322;
    public static final int TEXT = 0xFFE6F2FF;
    public static final int GOOD = 0xFF5FD38D;
    public static final int WARN = 0xFFF2C94C;
    public static final int DANGER = 0xFFF26D6D;

    /** The ship's state chip: its label key, fill and text colour. */
    public enum Chip {
        ANCHORED("neroships.helm.state.anchored", SLATE, TEXT),
        ANCHORING("neroships.helm.state.anchoring", SLATE, WARN),
        UNDER_WAY("neroships.helm.state.under_way", SLATE, GOOD),
        FLOODING("neroships.helm.flooding", WARN, DARK),
        SINKING("neroships.helm.sinking", DANGER, DARK),
        OVERLOADED("neroships.helm.state.overloaded", WARN, DARK);

        private final String key;
        private final int fill;
        private final int text;

        Chip(String key, int fill, int text) {
            this.key = key;
            this.fill = fill;
            this.text = text;
        }

        public String key() {
            return key;
        }

        public int fill() {
            return fill;
        }

        public int text() {
            return text;
        }
    }

    /** The main chip: sinking, then taking on water, then the anchor. */
    public static Chip stateChip(boolean anchored, boolean anchoring, boolean flooding, boolean sinking) {
        if (sinking) {
            return Chip.SINKING;
        }
        if (flooding) {
            return Chip.FLOODING;
        }
        if (anchoring) {
            return Chip.ANCHORING;
        }
        return anchored ? Chip.ANCHORED : Chip.UNDER_WAY;
    }

    /** A second chip, "Overloaded", shown beside the state unless the ship is already sinking. */
    public static boolean overloadChip(boolean overloaded, boolean sinking) {
        return overloaded && !sinking;
    }

    // ---- size ----------------------------------------------------------------------------------------------

    /** A ship's size in words: the longer horizontal side is its length, the shorter its beam. */
    public record Dimensions(int length, int beam, int height) {
    }

    public static Dimensions dimensions(int x, int y, int z) {
        return new Dimensions(Math.max(x, z), Math.min(x, z), y);
    }

    /** True when the worded size ("41 long · 11 wide · 29 high") is too wide and the compact form is used. */
    public static boolean compactSize(int wordedWidth, int maxWidth) {
        return wordedWidth > maxWidth;
    }

    // ---- rename --------------------------------------------------------------------------------------------

    /** Rename may be pressed only for a name that differs from the ship's name; a blank one clears a named ship. */
    public static boolean canRename(String typed, String current) {
        String t = typed == null ? "" : typed.trim();
        return !t.equals(current == null ? "" : current.trim());
    }
}
