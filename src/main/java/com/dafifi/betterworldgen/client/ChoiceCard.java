package com.dafifi.betterworldgen.client;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A card to choose something with: a picture, a name and what it is. All of it is a button; the one in use is marked. */
final class ChoiceCard extends CanvasButton {
    private static final int PADDING = 5;

    interface Picture {
        void draw(BaseScreen.Canvas canvas, int x, int y);
    }

    private final int pictureWidth;
    private final int pictureHeight;
    private final Picture picture;
    private final List<FormattedCharSequence> nameLines;
    private final List<FormattedCharSequence> hintLines;
    private final Component hint;
    private final BooleanSupplier chosen;
    private final Runnable action;

    ChoiceCard(Font font, int x, int width, int pictureWidth, int pictureHeight, Picture picture, Component name, Component hint,
        BooleanSupplier chosen, Runnable action) {
        super(x, width, 20, name);
        this.pictureWidth = pictureWidth;
        this.pictureHeight = pictureHeight;
        this.picture = picture;
        this.hint = hint;
        this.chosen = chosen;
        this.action = action;
        int textWidth = width - pictureWidth - 3 * PADDING - 2;
        this.nameLines = font.split(name, textWidth);
        this.hintLines = font.split(hint, textWidth);
        this.height = Math.max(pictureHeight + 2, this.nameLines.size() * 10 + this.hintLines.size() * 9 + 1) + 2 * PADDING;
    }

    /** Makes every card as high as the highest one. */
    static void align(List<ChoiceCard> cards) {
        int height = 0;
        for (ChoiceCard card : cards) height = Math.max(height, card.height);
        for (ChoiceCard card : cards) card.height = height;
    }

    @Override
    protected void pressed() {
        this.action.run();
    }

    @Override
    protected void draw(BaseScreen.Canvas canvas) {
        int x = this.getX();
        int y = this.getY();
        boolean used = this.chosen.getAsBoolean();
        Style.card(canvas, x, y, x + this.width, y + this.height, used, this.highlighted());
        Style.picture(canvas, x + PADDING, y + PADDING, this.pictureWidth, this.pictureHeight, used);
        this.picture.draw(canvas, x + PADDING + 1, y + PADDING + 1);
        int textX = x + this.pictureWidth + 2 * PADDING + 3;
        int textY = y + PADDING + 1;
        for (FormattedCharSequence line : this.nameLines) {
            canvas.text(line, textX, textY, !this.active ? Style.DIM : used ? Style.CHANGED : Style.WHITE);
            textY += 10;
        }
        for (FormattedCharSequence line : this.hintLines) {
            canvas.text(line, textX, textY, this.active ? Style.SOFT : Style.DIM);
            textY += 9;
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        super.updateWidgetNarration(output);
        output.add(NarratedElementType.HINT, this.hint);
        if (this.chosen.getAsBoolean()) {
            output.add(NarratedElementType.POSITION, Component.translatable("narrator.select", this.getMessage()));
        }
    }
}
