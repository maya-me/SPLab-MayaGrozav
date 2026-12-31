package ro.uvt.info.storyboard.model;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("unit")
class SketchTests {

    private static String encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Test
    void gridSizeIs160By90() {
        assertEquals(160, Sketch.WIDTH);
        assertEquals(90, Sketch.HEIGHT);
        assertEquals(1800, Sketch.BYTES);
    }

    @Test
    void emptyGridHasNoBlackCells() {
        Sketch sketch = Sketch.fromBase64(encode(new byte[1800]));
        assertEquals(0, sketch.blackCellCount());
        assertFalse(sketch.isBlack(0, 0));
    }

    @Test
    void firstCellIsHighestBitOfFirstByte() {
        byte[] bytes = new byte[1800];
        bytes[0] = (byte) 0x80;
        Sketch sketch = Sketch.fromBase64(encode(bytes));
        assertTrue(sketch.isBlack(0, 0));
        assertFalse(sketch.isBlack(1, 0));
        assertEquals(1, sketch.blackCellCount());
    }

    @Test
    void rowsFollowEachOther() {
        byte[] bytes = new byte[1800];
        bytes[20] = (byte) 0x80;
        Sketch sketch = Sketch.fromBase64(encode(bytes));
        assertTrue(sketch.isBlack(0, 1));
        assertFalse(sketch.isBlack(159, 0));
    }

    @Test
    void lastCellIsLowestBitOfLastByte() {
        byte[] bytes = new byte[1800];
        bytes[1799] = (byte) 0x01;
        Sketch sketch = Sketch.fromBase64(encode(bytes));
        assertTrue(sketch.isBlack(159, 89));
        assertEquals(1, sketch.blackCellCount());
    }

    @Test
    void fullGridHasAllCellsBlack() {
        byte[] bytes = new byte[1800];
        java.util.Arrays.fill(bytes, (byte) 0xFF);
        assertEquals(14400, Sketch.fromBase64(encode(bytes)).blackCellCount());
    }

    @Test
    void wrongSizeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Sketch.fromBase64(encode(new byte[1799])));
        assertThrows(IllegalArgumentException.class, () -> Sketch.fromBase64(encode(new byte[1801])));
    }

    @Test
    void invalidBase64IsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Sketch.fromBase64("not base64 !!"));
    }

    @Test
    void emptyBitsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Sketch.fromBase64(""));
        assertThrows(IllegalArgumentException.class, () -> Sketch.fromBase64(null));
    }

    @Test
    void cellOutsideGridIsRejected() {
        Sketch sketch = Sketch.fromBase64(encode(new byte[1800]));
        assertThrows(IllegalArgumentException.class, () -> sketch.isBlack(160, 0));
        assertThrows(IllegalArgumentException.class, () -> sketch.isBlack(0, 90));
        assertThrows(IllegalArgumentException.class, () -> sketch.isBlack(-1, 0));
    }
}
