package com.dafifi.betterworldgen.client;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A box to tick, with its text beside it. */
final class TickBox extends CanvasButton {
    private static final int BOX = 12;
    /** Height of the tick in each column from its left end. */
    private static final int[] TICK = {5, 6, 7, 6, 5, 4};

    private final List<FormattedCharSequence> lines;
    private final BooleanSupplier ticked;
    private final Runnable action;

    TickBox(Font font, int x, int width, Component text, BooleanSupplier ticked, Runnable action) {
        super(x, width, BOX, text);
        this.lines = font.split(text, width - BOX - 5);
        this.ticked = ticked;
        this.action = action;
        this.height = Math.max(BOX, this.lines.size() * 10 + 2);
    }

    @Override
    protected void pressed() {
        this.action.run();
    }

    @Override
    protected void draw(BaseScreen.Canvas canvas) {
        int x = this.getX();
        int y = this.getY();
        canvas.fill(x, y, x + BOX, y + BOX, 0xFF12161C);
        canvas.outline(x, y, x + BOX, y + BOX, this.highlighted() ? Style.WHITE : 0xFF8A94A0);
        if (this.ticked.getAsBoolean()) {
            for (int i = 0; i < TICK.length; i++) canvas.fill(x + 3 + i, y + TICK[i], x + 4 + i, y + TICK[i] + 2, 0xFF7BE36F);
        }
        for (int i = 0; i < this.lines.size(); i++) canvas.text(this.lines.get(i), x + BOX + 5, y + 2 + i * 10, Style.SOFT);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        super.updateWidgetNarration(output);
        output.add(NarratedElementType.POSITION, this.ticked.getAsBoolean() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }
}
