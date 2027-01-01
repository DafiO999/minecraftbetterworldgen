package com.dafifi.betterworldgen.client;

import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
//#if MC >= 26.1
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//$$ import net.minecraft.client.input.MouseButtonEvent;
//#else
import net.minecraft.client.gui.GuiGraphics;
//#endif

/**
 * An invisible part of a screen that takes clicks and drags: a scrollbar, or a header that keeps clicks from reaching
 * what is scrolled under it. Skipped by the keyboard.
 */
final class MouseArea extends AbstractWidget {
    private final DoubleConsumer onMouse;

    /** {@code onMouse} gets the mouse's height on the screen when it is pressed and while it is dragged. */
    MouseArea(int x, int y, int width, int height, DoubleConsumer onMouse) {
        super(x, y, width, height, Component.empty());
        this.onMouse = onMouse;
    }

    //#if MC >= 26.1
    //$$ @Override
    //$$ public void onClick(MouseButtonEvent event, boolean doubleClick) {
    //$$     this.onMouse.accept(event.y());
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void onDrag(MouseButtonEvent event, double dx, double dy) {
    //$$     this.onMouse.accept(event.y());
    //$$ }
    //#else
    @Override
    public void onClick(double mouseX, double mouseY) {
        this.onMouse.accept(mouseY);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
        this.onMouse.accept(mouseY);
    }
    //#endif

    //#if MC >= 26.4
    //$$ @Override
    //$$ protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {}
    //#elif MC >= 26.1
    //$$ @Override
    //$$ protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {}
    //#else
    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}
    //#endif

    @Override
    public void playDownSound(SoundManager soundManager) {}

    @Override
    public ComponentPath nextFocusPath(FocusNavigationEvent event) {
        return null;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {}
}
