package com.dafifi.betterworldgen.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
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
    protected BaseScreen(Component title) {
        super(title);
    }

    /** Draws this screen's own content on top of the widgets. */
    protected abstract void renderContents(Canvas canvas);

    //#if MC >= 26.1
    //$$ @Override
    //$$ public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    //$$     super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    //$$     this.renderContents(new Canvas(graphics, this.font));
    //$$ }
    //#else
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderContents(new Canvas(graphics, this.font));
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

        void centeredText(Component text, int centerX, int y, int argb) {
            //#if MC >= 26.1
            //$$ this.graphics.centeredText(this.font, text, centerX, y, argb);
            //#else
            this.graphics.drawCenteredString(this.font, text, centerX, y, argb);
            //#endif
        }
    }
}
