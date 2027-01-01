package com.dafifi.betterworldgen.client;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Many small images of the same size in one texture, so each is one textured quad instead of dozens of fills.
 *
 * <p>Tiles are immutable pixel arrays that their makers cache ({@link WorldgenIcons}, {@link SettingPictures}, {@link PresetMaps}), so the array
 * identity is the key. Slots are reused least recently drawn first; dragging a slider through many values only ever
 * replaces slots nothing used in the current frame.
 */
final class TileAtlas {
    static final TileAtlas ICONS = new TileAtlas("icons", WorldgenIcons.SIZE, WorldgenIcons.SIZE, 32);
    static final TileAtlas PAGES = new TileAtlas("pages", WorldgenIcons.PAGE_PIXELS, WorldgenIcons.PAGE_PIXELS, 16);
    static final TileAtlas PICTURES = new TileAtlas("pictures", SettingPictures.WIDTH, SettingPictures.HEIGHT, 48);
    static final TileAtlas MAPS = new TileAtlas("preset_maps", PresetMaps.PIXELS, PresetMaps.PIXELS, 64);

    private static final TileAtlas[] ALL = {ICONS, PAGES, PICTURES, MAPS};
    private static final int COLUMNS = 8;

    private final int tileWidth;
    private final int tileHeight;
    private final GuiTexture texture;
    private final Map<int[], Integer> slots = new IdentityHashMap<>();
    private final int[][] slotTiles;
    private final long[] slotUsed;
    private long frame = 1;

    private TileAtlas(String name, int tileWidth, int tileHeight, int slots) {
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.slotTiles = new int[slots][];
        this.slotUsed = new long[slots];
        this.texture = new GuiTexture(name, COLUMNS * tileWidth, slots / COLUMNS * tileHeight);
    }

    /** Marks the start of a frame; slots used before it may be replaced. */
    static void nextFrame() {
        for (TileAtlas atlas : ALL) atlas.frame++;
    }

    /** Frees the GPU textures; they are rebuilt on the next draw. */
    static void release() {
        for (TileAtlas atlas : ALL) atlas.clear();
    }

    /** Draws a tile with its top left corner at x, y, stretched to the given size. */
    void draw(BaseScreen.Canvas canvas, int[] pixels, int x, int y, int width, int height) {
        Integer slot = this.slots.get(pixels);
        if (slot == null) {
            slot = this.leastRecentlyUsed();
            if (this.slotTiles[slot] != null) this.slots.remove(this.slotTiles[slot]);
            this.slotTiles[slot] = pixels;
            this.slots.put(pixels, slot);
            int left = slot % COLUMNS * this.tileWidth;
            int top = slot / COLUMNS * this.tileHeight;
            for (int i = 0; i < pixels.length; i++) this.texture.set(left + i % this.tileWidth, top + i / this.tileWidth, pixels[i]);
        }
        this.slotUsed[slot] = this.frame;
        int u = slot % COLUMNS * this.tileWidth;
        int v = slot / COLUMNS * this.tileHeight;
        canvas.texture(this.texture, x, y, x + width, y + height, u, v, u + this.tileWidth, v + this.tileHeight);
    }

    private void clear() {
        this.texture.close();
        this.slots.clear();
        Arrays.fill(this.slotTiles, null);
        Arrays.fill(this.slotUsed, 0);
    }

    private int leastRecentlyUsed() {
        int best = 0;
        for (int i = 1; i < this.slotTiles.length; i++) {
            if (this.slotUsed[i] < this.slotUsed[best]) best = i;
        }
        return best;
    }
}
