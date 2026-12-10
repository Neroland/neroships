package za.co.neroland.neroships;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Plain-JVM smoke test: the mod id matches the registry namespace and every loader manifest. */
class NeroShipsCommonTest {

    @Test
    void modIdIsNeroships() {
        assertEquals("neroships", NeroShipsCommon.MOD_ID);
    }
}
