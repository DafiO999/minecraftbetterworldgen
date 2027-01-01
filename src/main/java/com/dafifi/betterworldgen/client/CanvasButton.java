package com.dafifi.betterworldgen.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
//#if MC >= 26.1
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//$$ import net.minecraft.client.input.InputWithModifiers;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif

/** A button that draws itself through {@link BaseScreen.Canvas}, hiding the widget API differences between versions. */
abstract class CanvasButton extends AbstractButton {
    protected CanvasButton(int x, int width, int height, Component name) {
        super(x, 0, width, height, name);
    }

    protected abstract void draw(BaseScreen.Canvas canvas);

    protected abstract void pressed();

    /** Whether the mouse or the keyboard is on it. */
    protected final boolean highlighted() {
        return this.active && (this.isHovered() || this.isFocused());
    }

    //#if MC >= 26.4
    //$$ @Override
    //$$ protected void extractContents(GuiGraphicsExtractor graphics) {
    //$$     this.draw(new BaseScreen.Canvas(graphics, Minecraft.getInstance().font, graphics.mouseX(), graphics.mouseY(), 0.0F));
    //$$ }
    //#elif MC >= 26.1
    //$$ @Override
    //$$ protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    //$$     this.draw(new BaseScreen.Canvas(graphics, Minecraft.getInstance().font, mouseX, mouseY, partialTick));
    //$$ }
    //#else
    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.draw(new BaseScreen.Canvas(graphics, Minecraft.getInstance().font, mouseX, mouseY, partialTick));
    }
    //#endif

    //#if MC >= 26.1
    //$$ @Override
    //$$ public void onPress(InputWithModifiers input) {
    //$$     this.pressed();
    //$$ }
    //#else
    @Override
    public void onPress() {
        this.pressed();
    }
    //#endif

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
