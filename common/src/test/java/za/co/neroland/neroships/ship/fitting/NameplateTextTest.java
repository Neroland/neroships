package za.co.neroland.neroships.ship.fitting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NameplateTextTest {

    @Test
    void cleanedLikeAShipName() {
        assertEquals("Harbour Office", NameplateText.clean("  §6Harbour\t  Office\u0007 "));
        assertEquals("", NameplateText.clean("§l§k"));
        assertEquals("", NameplateText.clean(null));
    }

    @Test
    void cutToTheLimitWithoutTrailingSpace() {
        String long1 = NameplateText.clean("x".repeat(60));
        assertEquals(NameplateText.MAX_LENGTH, long1.codePointCount(0, long1.length()));
        String spaced = NameplateText.clean("ab ".repeat(20));
        assertEquals(spaced.trim(), spaced);
        assertTrue(spaced.codePointCount(0, spaced.length()) <= NameplateText.MAX_LENGTH);
        // Surrogate pairs count as one character and are never split.
        String emoji = NameplateText.clean("\uD83D\uDEA2".repeat(30));
        assertEquals(NameplateText.MAX_LENGTH, emoji.codePointCount(0, emoji.length()));
    }

    @Test
    void fitNeverRunsPastTheBox() {
        // Short text: the cap wins.
        assertEquals(0.5F, NameplateText.fit(4, 8, 100, 100, 0.5F), 1e-6);
        // Wide text: the width wins.
        float s = NameplateText.fit(200, 8, 10, 100, 1.0F);
        assertEquals(10.0F, 200 * s, 1e-4);
        // Tall box limit: the height wins.
        float h = NameplateText.fit(10, 8, 100, 2, 1.0F);
        assertEquals(2.0F, 8 * h, 1e-4);
        // Both bounds hold at once.
        float b = NameplateText.fit(120, 8, 14, 5, 1.0F);
        assertTrue(120 * b <= 14 + 1e-4 && 8 * b <= 5 + 1e-4);
    }
}
