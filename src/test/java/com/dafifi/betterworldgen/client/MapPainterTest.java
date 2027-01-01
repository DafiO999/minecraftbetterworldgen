package com.dafifi.betterworldgen.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class MapPainterTest {
    private static final int SIZE = 5;
    private static final int WATER = 0x0000FF;
    private static final int LAND = 0x00FF00;
    private final int[] colors = new int[SIZE * SIZE];
    private final int[] heights = new int[SIZE * SIZE];

    MapPainterTest() {
        Arrays.fill(this.colors, WATER);
        Arrays.fill(this.heights, 30);
    }

    private void land(int x, int y) {
        this.colors[y * SIZE + x] = LAND;
        this.heights[y * SIZE + x] = 63;
    }

    private int landPixels() {
        int[] cleaned = MapPainter.withoutSpecks(this.colors, this.heights, SIZE);
        int[] map = MapPainter.paint(cleaned, this.heights, null, SIZE, MapPainter.SCALE, 200);
        return (int) Arrays.stream(map).filter(pixel -> (pixel & 0xFF00) != 0).count();
    }

    @Test
    void tinyIslandsStay() {
        this.land(2, 2);
        assertEquals(4, this.landPixels());
    }

    @Test
    void cornersOfLargerIslandsAreRound() {
        for (int y = 1; y < 4; y++) for (int x = 1; x < 4; x++) this.land(x, y);
        assertEquals(36 - 4, this.landPixels());
    }

    @Test
    void unknownPlacesStayEmpty() {
        double[] brightness = new double[SIZE * SIZE];
        brightness[12] = 1;
        int[] map = MapPainter.paint(this.colors, this.heights, brightness, SIZE, MapPainter.SCALE, 200);
        assertEquals(4, Arrays.stream(map).filter(pixel -> pixel != 0).count());
        assertNotEquals(0, map[4 * SIZE * MapPainter.SCALE + 4]);
    }
}
