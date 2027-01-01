package com.dafifi.betterworldgen.client;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** One page in the list at the side: its icon, and its name where the window is wide enough. */
final class SideTab extends CanvasButton {
    private final int[] icon;
    private final List<FormattedCharSequence> nameLines;
    private final BooleanSupplier chosen;
    private final BooleanSupplier changed;
    private final Runnable action;

    SideTab(Font font, int width, int height, int[] icon, Component name, Component hint, boolean named,
        BooleanSupplier chosen, BooleanSupplier changed, Runnable action) {
        super(0, width, height, name);
        this.icon = icon;
        this.nameLines = named ? font.split(name, width - 33) : List.of();
        this.chosen = chosen;
        this.changed = changed;
        this.action = action;
        if (!named) this.setTooltip(Tooltip.create(name.copy().append("\n").append(hint)));
    }

    @Override
    protected void pressed() {
        this.action.run();
    }

    @Override
    protected void draw(BaseScreen.Canvas canvas) {
        int x = this.getX();
        int y = this.getY();
        boolean shown = this.chosen.getAsBoolean();
        if (shown) {
            canvas.fill(x, y, x + this.width, y + this.height, 0xB02E5A80);
            canvas.fill(x, y, x + this.width, y + 1, 0x40FFFFFF);
            canvas.fill(x, y, x + 2, y + this.height, Style.NOTE);
        } else if (this.highlighted()) {
            canvas.fill(x, y, x + this.width, y + this.height, 0x30FFFFFF);
        }
        if (this.isFocused()) canvas.outline(x, y, x + this.width, y + this.height, Style.WHITE);
        canvas.pageIcon(this.icon, x + 5, y + (this.height - WorldgenIcons.PAGE_SIZE) / 2);
        boolean marked = this.changed.getAsBoolean();
        int lines = Math.min(2, this.nameLines.size());
        int textY = y + (this.height - lines * 9) / 2 + 1;
        for (int i = 0; i < lines; i++) {
            canvas.text(this.nameLines.get(i), x + 30, textY + i * 9, marked ? Style.CHANGED : shown ? Style.WHITE : Style.SOFT);
        }
        if (lines == 0 && marked) canvas.fill(x + this.width - 4, y + 3, x + this.width - 1, y + 6, Style.CHANGED);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        super.updateWidgetNarration(output);
        if (this.chosen.getAsBoolean()) {
            output.add(NarratedElementType.POSITION, Component.translatable("narrator.select", this.getMessage()));
        }
    }
}
