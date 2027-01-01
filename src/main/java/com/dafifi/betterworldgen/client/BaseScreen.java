package com.dafifi.betterworldgen.client;

import java.lang.management.ManagementFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//#if MC >= 26.1
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#else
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

    /** This thread's own time, so other programs keeping the computer busy do not count. */
    private static long cpuNanos() {
        return ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
    }

    private void countFrame(long start) {
        this.renderNanos += cpuNanos() - start;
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
        //$$ this.renderBackdrop(new Canvas(graphics, this.font, graphics.mouseX(), graphics.mouseY(), 0.0F));
    //$$ }
    //#elif MC >= 26.1
    //$$ @Override
    //$$ public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //$$ super.extractBackground(graphics, mouseX, mouseY, partialTick);
        //$$ this.renderBackdrop(new Canvas(graphics, this.font, mouseX, mouseY, partialTick));
    //$$ }
    //#elif MC >= 1.20.2
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        this.renderBackdrop(new Canvas(graphics, this.font, mouseX, mouseY, partialTick));
    }
    //#endif

    //#if MC >= 26.4
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphicsExtractor graphics) {
        //$$ long start = cpuNanos();
        //$$ super.extractRenderState(graphics);
        //$$ this.renderContents(new Canvas(graphics, this.font, graphics.mouseX(), graphics.mouseY(), 0.0F));
        //$$ this.countFrame(start);
    //$$ }
    //#elif MC >= 26.1
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //$$ long start = cpuNanos();
        //$$ super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        //$$ this.renderContents(new Canvas(graphics, this.font, mouseX, mouseY, partialTick));
        //$$ this.countFrame(start);
    //$$ }
    //#else
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long start = cpuNanos();
        //#if MC < 1.20.2
        //$$ // Before 1.20.2 screens draw their own background before the widgets.
        //$$ this.renderBackground(graphics);
        //$$ this.renderBackdrop(new Canvas(graphics, this.font, mouseX, mouseY, partialTick));
        //#endif
        super.render(graphics, mouseX, mouseY, partialTick);
        // Otherwise every box and every line of text is sent to the GPU on its own.
        graphics.drawManaged(() -> this.renderContents(new Canvas(graphics, this.font, mouseX, mouseY, partialTick)));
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
        //#if MC >= 26.1
        //$$ private final GuiGraphicsExtractor graphics;
        //#else
        private final GuiGraphics graphics;
        //#endif
        private final Font font;
        private final int mouseX;
        private final int mouseY;
        private final float partialTick;

        //#if MC >= 26.1
        //$$ Canvas(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY, float partialTick) {
        //#else
        Canvas(GuiGraphics graphics, Font font, int mouseX, int mouseY, float partialTick) {
        //#endif
            this.graphics = graphics;
            this.font = font;
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            this.partialTick = partialTick;
        }

        void fill(int x0, int y0, int x1, int y1, int argb) {
            this.graphics.fill(x0, y0, x1, y1, argb);
        }

        /** A one pixel wide frame just inside the given box. */
        void outline(int x0, int y0, int x1, int y1, int argb) {
            this.fill(x0, y0, x1, y0 + 1, argb);
            this.fill(x0, y1 - 1, x1, y1, argb);
            this.fill(x0, y0 + 1, x0 + 1, y1 - 1, argb);
            this.fill(x1 - 1, y0 + 1, x1, y1 - 1, argb);
        }

        void texture(GuiTexture texture, int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1) {
            this.sendCollected();
            texture.draw(this.graphics, x0, y0, x1, y1, u0, v0, u1, v1);
        }

        /** Before 26.1 images are drawn at once, so the boxes and text collected so far have to come first. */
        private void sendCollected() {
            //#if MC < 26.1
            this.graphics.flush();
            //#endif
        }

        /** Runs {@code drawing} with everything outside the box cut off. */
        void clip(int x0, int y0, int x1, int y1, Runnable drawing) {
            this.graphics.enableScissor(x0, y0, x1, y1);
            try {
                drawing.run();
            } finally {
                this.graphics.disableScissor();
            }
        }

        /** Draws a widget the screen does not draw by itself. Without {@code hoverable} it ignores the mouse. */
        void widget(AbstractWidget widget, boolean hoverable) {
            this.sendCollected();
            //#if MC >= 26.4
            //$$ widget.extractRenderState(this.graphics);
            //#elif MC >= 26.1
            //$$ widget.extractRenderState(this.graphics, hoverable ? this.mouseX : -1, hoverable ? this.mouseY : -1, this.partialTick);
            //#else
            widget.render(this.graphics, hoverable ? this.mouseX : -1, hoverable ? this.mouseY : -1, this.partialTick);
            //#endif
        }

        boolean mouseIn(int x0, int y0, int x1, int y1) {
            return this.mouseX >= x0 && this.mouseX < x1 && this.mouseY >= y0 && this.mouseY < y1;
        }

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

        /** Left-aligned text, drawn through the centered call like the other text. */
        void text(FormattedCharSequence text, int x, int y, int argb) {
            this.centeredText(text, x + this.font.width(text) / 2, y, argb);
        }

        /** Draws a button icon with its top left corner at x, y. */
        void icon(int[] pixels, int x, int y, boolean dimmed) {
            TileAtlas.ICONS.draw(this, dimmed ? WorldgenIcons.dimmed(pixels) : pixels, x, y, WorldgenIcons.SIZE, WorldgenIcons.SIZE);
        }

        void pageIcon(int[] pixels, int x, int y) {
            TileAtlas.PAGES.draw(this, pixels, x, y, WorldgenIcons.PAGE_SIZE, WorldgenIcons.PAGE_SIZE);
        }

        /** Draws the picture of a setting. */
        void picture(int[] pixels, int x, int y, boolean faded) {
            TileAtlas.PICTURES.draw(this, faded ? SettingPictures.faded(pixels) : pixels, x, y, SettingPictures.WIDTH / 2, SettingPictures.HEIGHT / 2);
        }
    }
}
