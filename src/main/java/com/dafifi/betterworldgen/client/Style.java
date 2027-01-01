package com.dafifi.betterworldgen.client;

/** The colors and frames the parts of the World Generation screen share. */
final class Style {
    static final int WHITE = 0xFFFFFFFF;
    static final int SOFT = 0xFFB8C0C8;
    static final int DIM = 0xFF7C848C;
    /** Chosen cards, and settings that differ from their default. */
    static final int CHANGED = 0xFFFFD877;
    static final int NOTE = 0xFF9FD4F5;
    static final int FRAME = 0xFF0A0D12;

    private Style() {}

    /** A raised plate: dark around the outside, lit along the top. */
    static void card(BaseScreen.Canvas canvas, int x0, int y0, int x1, int y1, boolean chosen, boolean highlighted) {
        int edge = highlighted ? WHITE : chosen ? CHANGED : 0xFF10141A;
        // The corners stay open, which makes them look round.
        canvas.fill(x0 + 1, y0, x1 - 1, y0 + 1, edge);
        canvas.fill(x0 + 1, y1 - 1, x1 - 1, y1, edge);
        canvas.fill(x0, y0 + 1, x0 + 1, y1 - 1, edge);
        canvas.fill(x1 - 1, y0 + 1, x1, y1 - 1, edge);
        canvas.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, chosen ? 0xF0294B68 : highlighted ? 0xF0303C4B : 0xE8252E3A);
        canvas.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, chosen ? 0xFF4C7A9F : 0xFF465464);
        canvas.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, chosen ? 0xFF1C364D : 0xFF1A212A);
    }

    /** The frame around a picture of the given size, which starts one pixel further in. */
    static void picture(BaseScreen.Canvas canvas, int x, int y, int width, int height, boolean marked) {
        canvas.fill(x, y, x + width + 2, y + height + 2, marked ? CHANGED : FRAME);
    }

    /** A line that goes on from a heading to the edge, one pixel dark and one light. */
    static void rule(BaseScreen.Canvas canvas, int x0, int x1, int y) {
        if (x1 <= x0) return;
        canvas.fill(x0, y, x1, y + 1, 0x90000000);
        canvas.fill(x0, y + 1, x1, y + 2, 0x38FFFFFF);
    }
}
