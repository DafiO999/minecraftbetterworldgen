package com.dafifi.betterworldgen.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//#if MC >= 26.1
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiGraphics;
//#endif

/**
 * Screen base class that hides the rendering and navigation API differences between Minecraft versions, so the mod's
 * screens only draw through {@link Canvas}.
 */
abstract class BaseScreen extends Screen {
    /** CPU time spent building this screen's frames, read (and reset) by the client self-test. */
    private long renderNanos;
    private int renderFrames;

    protected BaseScreen(Component title) {
        super(title);
    }

    /** Average microseconds per frame since the last call. */
    float takeAverageRenderMicros() {
        float average = this.renderFrames == 0 ? 0.0F : this.renderNanos / 1000.0F / this.renderFrames;
        this.renderNanos = 0;
        this.renderFrames = 0;
        return average;
    }

    private void countFrame(long start) {
        this.renderNanos += System.nanoTime() - start;
        this.renderFrames++;
    }

    /** Draws this screen's own content on top of the widgets. */
    protected abstract void renderContents(Canvas canvas);

    /** Draws behind the widgets, over the screen background (panels and frames). */
    protected void renderBackdrop(Canvas canvas) {}

    //#if MC >= 26.4
    //$$ // Minecraft 26.4 moved the mouse position and partial tick into GuiGraphicsExtractor.
    //$$ @Override
    //$$ public void extractBackground(GuiGraphicsExtractor graphics) {
        //$$ super.extractBackground(graphics);
        //$$ this.renderBackdrop(new Canvas(graphics, this.font));
    //$$ }
    //#elif MC >= 26.1
    //$$ @Override
    //$$ public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //$$ super.extractBackground(graphics, mouseX, mouseY, partialTick);
        //$$ this.renderBackdrop(new Canvas(graphics, this.font));
    //$$ }
    //#elif MC >= 1.20.2
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        this.renderBackdrop(new Canvas(graphics, this.font));
    }
    //#endif

    //#if MC >= 26.4
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphicsExtractor graphics) {
        //$$ long start = System.nanoTime();
        //$$ super.extractRenderState(graphics);
        //$$ this.renderContents(new Canvas(graphics, this.font));
        //$$ this.countFrame(start);
    //$$ }
    //#elif MC >= 26.1
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //$$ long start = System.nanoTime();
        //$$ super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        //$$ this.renderContents(new Canvas(graphics, this.font));
        //$$ this.countFrame(start);
    //$$ }
    //#else
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long start = System.nanoTime();
        //#if MC < 1.20.2
        //$$ // Before 1.20.2 screens draw their own background before the widgets.
        //$$ this.renderBackground(graphics);
        //$$ this.renderBackdrop(new Canvas(graphics, this.font));
        //#endif
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderContents(new Canvas(graphics, this.font));
        this.countFrame(start);
    }
    //#endif

    static void show(Screen screen) {
        //#if MC >= 26.2
        //$$ Minecraft.getInstance().gui.setScreen(screen);
        //#else
        Minecraft.getInstance().setScreen(screen);
        //#endif
    }

    static Screen current() {
        //#if MC >= 26.2
        //$$ return Minecraft.getInstance().gui.screen();
        //#else
        return Minecraft.getInstance().screen;
        //#endif
    }

    /** The drawing operations the mod's screens use. */
    static final class Canvas {
        //#if MC < 26.1
        /** {@code drawManaged}, only in 1.21 – 1.21.1, where every fill is otherwise drawn (flushed) on its own. */
        private static final Method DRAW_MANAGED = findDrawManaged();
        //#endif
        //#if MC >= 26.1
        //$$ private final GuiGraphicsExtractor graphics;
        //#else
        private final GuiGraphics graphics;
        //#endif
        private final Font font;

        //#if MC >= 26.1
        //$$ Canvas(GuiGraphicsExtractor graphics, Font font) {
        //#else
        Canvas(GuiGraphics graphics, Font font) {
        //#endif
            this.graphics = graphics;
            this.font = font;
        }

        void fill(int x0, int y0, int x1, int y1, int argb) {
            this.graphics.fill(x0, y0, x1, y1, argb);
        }

        /** Draws a texture region; false when this version cannot, and the caller should draw with fills. */
        boolean texture(GuiTexture texture, int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1) {
            return texture.draw(this.graphics, x0, y0, x1, y1, u0, v0, u1, v1);
        }

        /** Runs many fills as one batch; on 1.21 – 1.21.1 that is one draw call instead of one per fill. */
        void batch(Runnable fills) {
            //#if MC < 26.1
            if (DRAW_MANAGED != null) {
                try {
                    DRAW_MANAGED.invoke(this.graphics, fills);
                    return;
                } catch (IllegalAccessException exception) {
                    // Fall through to drawing unbatched.
                } catch (InvocationTargetException exception) {
                    if (exception.getCause() instanceof RuntimeException runtime) throw runtime;
                    if (exception.getCause() instanceof Error error) throw error;
                    throw new IllegalStateException(exception.getCause());
                }
            }
            //#endif
            fills.run();
        }

        //#if MC < 26.1
        private static Method findDrawManaged() {
            try {
                return GuiGraphics.class.getMethod("drawManaged", Runnable.class);
            } catch (NoSuchMethodException laterRelease) {
                return null;
            }
        }
        //#endif

        void centeredText(Component text, int centerX, int y, int argb) {
            //#if MC >= 26.1
            //$$ this.graphics.centeredText(this.font, text, centerX, y, argb);
            //#else
            this.graphics.drawCenteredString(this.font, text, centerX, y, argb);
            //#endif
        }

        void centeredText(FormattedCharSequence text, int centerX, int y, int argb) {
            //#if MC >= 26.1
            //$$ this.graphics.centeredText(this.font, text, centerX, y, argb);
            //#else
            this.graphics.drawCenteredString(this.font, text, centerX, y, argb);
            //#endif
        }

        void text(Component text, int x, int y, int argb) {
            this.centeredText(text, x + this.font.width(text) / 2, y, argb);
        }

        /** Left-aligned text, drawn through the centered call whose signature is the same in every 1.21 release. */
        void text(FormattedCharSequence text, int x, int y, int argb) {
            this.centeredText(text, x + this.font.width(text) / 2, y, argb);
        }

        /** Draws a {@link WorldgenIcons} pixel buffer with its top-left corner at x, y; each icon pixel is
         * {@code scale}×{@code scale} GUI pixels. Runs of equal pixels in a row become one fill. */
        void icon(int[] pixels, int x, int y, int scale, boolean dimmed) {
            int[] shown = dimmed ? WorldgenIcons.dimmed(pixels) : pixels;
            if (IconAtlas.INSTANCE.draw(this, shown, x, y, WorldgenIcons.SIZE * scale)) return;
            this.batch(() -> this.iconFills(shown, x, y, scale));
        }

        private void iconFills(int[] pixels, int x, int y, int scale) {
            int size = WorldgenIcons.SIZE;
            for (int row = 0; row < size; row++) {
                int column = 0;
                while (column < size) {
                    int color = pixels[row * size + column];
                    int end = column + 1;
                    while (end < size && pixels[row * size + end] == color) end++;
                    if ((color >>> 24) != 0) {
                        this.fill(x + column * scale, y + row * scale, x + end * scale, y + (row + 1) * scale, color);
                    }
                    column = end;
                }
            }
        }

    }
}
