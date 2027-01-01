package com.dafifi.betterworldgen.client;

/** Turns columns looked at here and there into a map with smooth coasts, lit from the north-west. */
final class MapPainter {
    /** Pixels along each side of a place on a finished map. */
    static final int SCALE = 2;
    private static final int SEA_LEVEL = 63;

    private MapPainter() {}

    /**
     * Draws a map. Corners of coasts and biomes are rounded off; single places such as tiny islands and everything
     * narrow stay as they are. Every color is that of a place that was really looked at.
     *
     * @param brightness how bright each place is, 0 for those not known yet, or null when all are known
     * @param size places along each side
     * @param scale pixels along each side of a place, an even number
     * @param blocksApart blocks from one place to the next
     * @return ARGB pixels, 0 where nothing is known yet
     */
    static int[] paint(int[] colors, int[] heights, double[] brightness, int size, int scale, double blocksApart) {
        // Between places far apart the ground goes up and down many times; full shading would only be grain.
        double relief = 0.035 * Math.min(1, Math.sqrt(48 / blocksApart));
        int width = size * scale;
        int[] pixels = new int[width * width];
        for (int y = 0; y < width; y++) {
            for (int x = 0; x < width; x++) {
                int placeX = x / scale;
                int placeY = y / scale;
                int own = placeY * size + placeX;
                if (brightness != null && brightness[own] == 0) continue;
                int right = x % scale < scale / 2 ? -1 : 1;
                int down = y % scale < scale / 2 ? -1 : 1;
                int beside = known(brightness, size, placeX + right, placeY, own);
                int over = known(brightness, size, placeX, placeY + down, own);
                int from = own;
                if (alike(colors, heights, beside, over) && !alike(colors, heights, own, beside)) {
                    // A corner only where the place goes on away from it, or narrow things would fall apart.
                    int behind = known(brightness, size, placeX - right, placeY, own);
                    int under = known(brightness, size, placeX, placeY - down, own);
                    if (alike(colors, heights, own, behind) && alike(colors, heights, own, under)) from = beside;
                }
                int west = known(brightness, size, placeX - 1, placeY, own);
                int north = known(brightness, size, placeX, placeY - 1, own);
                double light = light(heights[from], heights[own], heights[west], heights[north], relief);
                pixels[y * width + x] = 0xFF000000 | Diorama.scale(colors[from], light * (brightness == null ? 1 : brightness[own]));
            }
        }
        return pixels;
    }

    /** Whether two places are both water, or both land of the same color. */
    private static boolean alike(int[] colors, int[] heights, int one, int other) {
        boolean water = heights[one] < SEA_LEVEL;
        return water == heights[other] < SEA_LEVEL && (water || colors[one] == colors[other]);
    }

    private static int known(double[] brightness, int size, int x, int y, int otherwise) {
        if (x < 0 || y < 0 || x >= size || y >= size) return otherwise;
        int i = y * size + x;
        return brightness != null && brightness[i] == 0 ? otherwise : i;
    }

    /** Deep water is darker; slopes that face the north-west are lighter. */
    private static double light(int height, int ownHeight, int westHeight, int northHeight, double relief) {
        if (height < SEA_LEVEL) return 0.55 + 0.45 * Math.max(0.0, Math.min(1.0, (height + 10.0) / 73.0));
        double slope = ownHeight < SEA_LEVEL ? 0
            : (ownHeight - Math.max(SEA_LEVEL, westHeight) + ownHeight - Math.max(SEA_LEVEL, northHeight)) * relief;
        return 0.88 + Math.min(0.25, (height - SEA_LEVEL) / 400.0) + Math.max(-0.3, Math.min(0.3, slope));
    }

    /** The colors with single odd places replaced by what surrounds them, so a very small map is easier to read. */
    static int[] withoutSpecks(int[] colors, int[] heights, int size) {
        int[] result = colors.clone();
        for (int i = 0; i < colors.length; i++) {
            int same = 0;
            int best = colors[i];
            int most = 0;
            for (int one = 0; one < 9; one++) {
                int other = neighbour(i, one, size);
                if (other < 0 || heights[other] < SEA_LEVEL != heights[i] < SEA_LEVEL) continue;
                if (colors[other] == colors[i]) same++;
                int count = 0;
                for (int two = 0; two < 9; two++) {
                    int compared = neighbour(i, two, size);
                    if (compared >= 0 && colors[compared] == colors[other]) count++;
                }
                if (count > most) {
                    most = count;
                    best = colors[other];
                }
            }
            // The place itself counts as one.
            if (same <= 2 && most >= 3) result[i] = best;
        }
        return result;
    }

    private static int neighbour(int i, int which, int size) {
        int x = i % size + which % 3 - 1;
        int y = i / size + which / 3 - 1;
        return x < 0 || y < 0 || x >= size || y >= size ? -1 : y * size + x;
    }
}
