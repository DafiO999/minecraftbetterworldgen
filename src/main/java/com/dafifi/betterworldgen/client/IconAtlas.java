package com.dafifi.betterworldgen.client;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Every icon on screen in one texture, so each icon is one textured quad instead of dozens of fills.
 *
 * <p>Icons are the immutable pixel arrays from {@link WorldgenIcons}, which caches them, so the array identity is the
 * key. Slots are reused least recently drawn first; dragging a slider through many values only ever replaces slots no
 * icon used in the current frame.
 */
final class IconAtlas {
    static final IconAtlas INSTANCE = new IconAtlas();

    private static final int COLUMNS = 8;
    private static final int ROWS = 8;
    private static final int SLOTS = COLUMNS * ROWS;

    private final GuiTexture texture = new GuiTexture("icons", COLUMNS * WorldgenIcons.SIZE, ROWS * WorldgenIcons.SIZE);
    private final Map<int[], Integer> slots = new IdentityHashMap<>();
    private final int[][] slotIcons = new int[SLOTS][];
    private final long[] slotUsed = new long[SLOTS];
    private long frame = 1;

    private IconAtlas() {}

    /** Marks the start of a frame; slots used before it may be replaced. */
    void nextFrame() {
        this.frame++;
    }

    /** Draws an icon as a {@code size}×{@code size} square; false when textures are unsupported here. */
    boolean draw(BaseScreen.Canvas canvas, int[] icon, int x, int y, int size) {
        if (!GuiTexture.supported()) return false;
        Integer slot = this.slots.get(icon);
        if (slot == null) {
            slot = this.leastRecentlyUsed();
            if (this.slotIcons[slot] != null) this.slots.remove(this.slotIcons[slot]);
            this.slotIcons[slot] = icon;
            this.slots.put(icon, slot);
            int left = slot % COLUMNS * WorldgenIcons.SIZE;
            int top = slot / COLUMNS * WorldgenIcons.SIZE;
            for (int row = 0; row < WorldgenIcons.SIZE; row++) {
                for (int column = 0; column < WorldgenIcons.SIZE; column++) {
                    this.texture.set(left + column, top + row, icon[row * WorldgenIcons.SIZE + column]);
                }
            }
        }
        this.slotUsed[slot] = this.frame;
        int u = slot % COLUMNS * WorldgenIcons.SIZE;
        int v = slot / COLUMNS * WorldgenIcons.SIZE;
        return canvas.texture(this.texture, x, y, x + size, y + size, u, v, u + WorldgenIcons.SIZE, v + WorldgenIcons.SIZE);
    }

    /** Frees the GPU texture; it is rebuilt on the next draw. */
    void release() {
        this.texture.close();
        this.slots.clear();
        java.util.Arrays.fill(this.slotIcons, null);
        java.util.Arrays.fill(this.slotUsed, 0);
    }

    private int leastRecentlyUsed() {
        int best = 0;
        for (int i = 1; i < SLOTS; i++) {
            if (this.slotUsed[i] < this.slotUsed[best]) best = i;
        }
        return best;
    }
}
