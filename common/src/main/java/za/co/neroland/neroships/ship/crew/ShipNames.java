package za.co.neroland.neroships.ship.crew;

/**
 * Ship names: what a typed name is stored as. Formatting codes and control characters are removed, runs of spaces
 * become one, and the result is trimmed and cut to {@value #MAX_LENGTH} characters. A name is world data shown on the
 * helm screen; it is never logged, put in telemetry or used as a translation key. Pure.
 */
public final class ShipNames {

    /** Longest name, in characters (code points). */
    public static final int MAX_LENGTH = 32;

    private ShipNames() {
    }

    /** {@code typed} cleaned for storage; empty when nothing printable is left (the ship then has no name). */
    public static String clean(String typed) {
        if (typed == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        boolean space = false;
        int count = 0;
        int[] cps = typed.codePoints().toArray();
        for (int i = 0; i < cps.length && count < MAX_LENGTH; i++) {
            int cp = cps[i];
            if (cp == '§') {
                i++; // the formatting code's letter goes with it
                continue;
            }
            if (Character.isISOControl(cp) || !Character.isDefined(cp)
                    || Character.getType(cp) == Character.FORMAT || Character.getType(cp) == Character.PRIVATE_USE
                    || Character.getType(cp) == Character.SURROGATE) {
                continue;
            }
            if (Character.isWhitespace(cp) || Character.isSpaceChar(cp)) {
                space = out.length() > 0;
                continue;
            }
            if (space) {
                if (count + 1 >= MAX_LENGTH) {
                    break;
                }
                out.append(' ');
                count++;
                space = false;
            }
            out.appendCodePoint(cp);
            count++;
        }
        return out.toString();
    }
}
