package za.co.neroland.neroships.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VertexStoreTest {

    @Test
    void settersBeforeTheFirstVertexDoNothing() {
        VertexStore store = new VertexStore(4);
        store.colour(0x12345678);
        store.uv(1, 2);
        store.light(99);
        store.normal(1, 0, 0);
        assertEquals(0, store.count());
    }

    @Test
    void aVertexStartsWhiteUnlitAndFacingUp() {
        VertexStore store = new VertexStore(4);
        store.begin(1, 2, 3);
        float[] f = store.floats();
        int[] i = store.ints();
        assertEquals(1, store.count());
        assertEquals(1f, f[0]);
        assertEquals(2f, f[1]);
        assertEquals(3f, f[2]);
        assertEquals(0f, f[3]);
        assertEquals(0f, f[4]);
        assertEquals(0f, f[5]);
        assertEquals(1f, f[6]);
        assertEquals(0f, f[7]);
        assertEquals(-1, i[0]);
        assertEquals(0, i[1]);
    }

    @Test
    void settersWriteTheLastVertexOnly() {
        VertexStore store = new VertexStore(1);
        store.begin(0, 0, 0);
        store.colour(10, 20, 30, 40);
        store.uv(0.25f, 0.5f);
        store.light(0xF0, 0xA0);
        store.normal(0, 0, -1);
        store.begin(5, 6, 7);
        store.colour(0xFF00FF00);
        int f1 = VertexStore.FLOATS;
        int i1 = VertexStore.INTS;
        float[] f = store.floats();
        int[] i = store.ints();
        assertEquals(40 << 24 | 10 << 16 | 20 << 8 | 30, i[0]);
        assertEquals(0xF0 | 0xA0 << 16, i[1]);
        assertEquals(0.25f, f[3]);
        assertEquals(0.5f, f[4]);
        assertEquals(-1f, f[7]);
        assertEquals(5f, f[f1]);
        assertEquals(0xFF00FF00, i[i1]);
        assertEquals(0, i[i1 + 1]);
    }

    @Test
    void growsPastItsCapacityAndTrimsToFit() {
        VertexStore store = new VertexStore(2);
        for (int v = 0; v < 1000; v++) {
            store.begin(v, -v, v * 2);
            store.light(v);
        }
        assertEquals(1000, store.count());
        store.trim();
        assertEquals(1000 * VertexStore.FLOATS, store.floats().length);
        assertEquals(1000 * VertexStore.INTS, store.ints().length);
        assertEquals(999f, store.floats()[999 * VertexStore.FLOATS]);
        assertEquals(-999f, store.floats()[999 * VertexStore.FLOATS + 1]);
        assertEquals(999, store.ints()[999 * VertexStore.INTS + 1]);
        assertEquals(4L * 1000 * (VertexStore.FLOATS + VertexStore.INTS), store.bytes());
    }

    @Test
    void anEmptyStoreTrimsToOneSlot() {
        VertexStore store = new VertexStore(64);
        store.trim();
        assertEquals(0, store.count());
        assertEquals(VertexStore.FLOATS, store.floats().length);
    }
}
