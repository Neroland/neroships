package za.co.neroland.neroships.ship.fitting;

import za.co.neroland.neroships.ship.crew.ShipNames;

/**
 * The one line a nameplate (the Pier Nameboard, the Ship Plaque) carries: cleaned like a ship's name
 * ({@link ShipNames#clean}) and cut to {@value #MAX_LENGTH} characters. The line is world data kept with its block; it
 * names no player and is never logged. Pure.
 */
public final class NameplateText {

    /** Longest line, in characters (code points). */
    public static final int MAX_LENGTH = 24;

    private NameplateText() {
    }

    /** {@code typed} cleaned for a nameplate; empty when nothing printable is left (the plate is then blank). */
    public static String clean(String typed) {
        String cleaned = ShipNames.clean(typed);
        if (cleaned.codePointCount(0, cleaned.length()) <= MAX_LENGTH) {
            return cleaned;
        }
        int end = cleaned.offsetByCodePoints(0, MAX_LENGTH);
        return cleaned.substring(0, end).trim();
    }

    /**
     * The scale that fits a line {@code textWidth} wide and {@code textHeight} tall into a box {@code boxWidth} by
     * {@code boxHeight} (all in the same units), never larger than {@code maxScale}.
     */
    public static float fit(float textWidth, float textHeight, float boxWidth, float boxHeight, float maxScale) {
        float scale = maxScale;
        if (textWidth > 0 && textWidth * scale > boxWidth) {
            scale = boxWidth / textWidth;
        }
        if (textHeight > 0 && textHeight * scale > boxHeight) {
            scale = boxHeight / textHeight;
        }
        return scale;
    }
}
