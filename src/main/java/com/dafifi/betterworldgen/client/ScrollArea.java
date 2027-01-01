package com.dafifi.betterworldgen.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;

/**
 * A scrolling part of a screen: widgets, and what is drawn behind and over them, each at a height within the content.
 * The screen adds the widgets to itself for input; this moves and draws them, cut off at the edges of the area.
 */
final class ScrollArea {
    static final int BAR_WIDTH = 6;
    private static final int BAR_COLOR = 0xB0000000;
    private static final int THUMB_COLOR = 0xFFC0C0C0;
    private static final int THUMB_SHADE = 0xFF808080;

    /** Draws something, given where the top of the whole content is at the moment. */
    interface Paint {
        void draw(BaseScreen.Canvas canvas, int top);
    }

    private record Placed(AbstractWidget widget, int y) {}

    private record Drawn(int from, int to, boolean over, Paint paint) {}

    final int x;
    final int y;
    final int width;
    final int height;
    private final List<Placed> widgets = new ArrayList<>();
    private final List<Drawn> drawn = new ArrayList<>();
    private int contentHeight;
    private int scroll;

    ScrollArea(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** Width for content: the area without the scrollbar. */
    int room() {
        return this.width - BAR_WIDTH - 3;
    }

    List<AbstractWidget> widgets() {
        return this.widgets.stream().map(Placed::widget).toList();
    }

    void clear() {
        this.widgets.clear();
        this.drawn.clear();
        this.contentHeight = 0;
    }

    /** Adds a widget whose x is already set, {@code y} below the top of the content. */
    void add(AbstractWidget widget, int y) {
        this.widgets.add(new Placed(widget, y));
        this.contentHeight = Math.max(this.contentHeight, y + widget.getHeight());
        widget.setY(this.y - this.scroll + y);
    }

    /** Draws between two heights of the content, behind the widgets. */
    void paint(int from, int to, Paint paint) {
        this.drawn.add(new Drawn(from, to, false, paint));
        this.contentHeight = Math.max(this.contentHeight, to);
    }

    /** Draws between two heights of the content, over the widgets. */
    void paintOver(int from, int to, Paint paint) {
        this.drawn.add(new Drawn(from, to, true, paint));
    }

    int scroll() {
        return this.scroll;
    }

    int maxScroll() {
        return Math.max(0, this.contentHeight - this.height);
    }

    void scrollTo(int scroll) {
        this.scroll = Math.max(0, Math.min(this.maxScroll(), scroll));
        for (Placed placed : this.widgets) placed.widget().setY(this.y - this.scroll + placed.y());
    }

    /** Scrolls so the scrollbar's thumb is centered on a height on the screen. */
    void scrollToMouse(double mouseY) {
        int thumb = this.thumbHeight();
        double part = (mouseY - this.y - thumb / 2.0) / Math.max(1, this.height - thumb);
        this.scrollTo((int) Math.round(part * this.maxScroll()));
    }

    /** Scrolls just far enough to show a widget of this area, with some room around it. */
    void reveal(Object widget) {
        for (Placed placed : this.widgets) {
            if (placed.widget() != widget) continue;
            int from = placed.y() - 20;
            int to = placed.y() + placed.widget().getHeight() + 20;
            if (from < this.scroll) this.scrollTo(from);
            else if (to > this.scroll + this.height) this.scrollTo(to - this.height);
        }
    }

    void render(BaseScreen.Canvas canvas) {
        canvas.clip(this.x, this.y, this.x + this.width, this.y + this.height, () -> {
            this.drawPaints(canvas, false);
            boolean hoverable = canvas.mouseIn(this.x, this.y, this.x + this.width, this.y + this.height);
            for (Placed placed : this.widgets) {
                if (this.shows(placed.y(), placed.y() + placed.widget().getHeight())) canvas.widget(placed.widget(), hoverable);
            }
            this.drawPaints(canvas, true);
        });
        if (this.maxScroll() == 0) return;
        int left = this.x + this.width - BAR_WIDTH;
        int thumb = this.thumbHeight();
        int thumbY = this.y + (this.height - thumb) * this.scroll / this.maxScroll();
        canvas.fill(left, this.y, left + BAR_WIDTH, this.y + this.height, BAR_COLOR);
        canvas.fill(left, thumbY, left + BAR_WIDTH, thumbY + thumb, THUMB_SHADE);
        canvas.fill(left, thumbY, left + BAR_WIDTH - 1, thumbY + thumb - 1, THUMB_COLOR);
    }

    private void drawPaints(BaseScreen.Canvas canvas, boolean over) {
        for (Drawn one : this.drawn) {
            if (one.over() == over && this.shows(one.from(), one.to())) one.paint().draw(canvas, this.y - this.scroll);
        }
    }

    private boolean shows(int from, int to) {
        return to > this.scroll && from < this.scroll + this.height;
    }

    private int thumbHeight() {
        return Math.max(16, Math.min(this.height, this.height * this.height / Math.max(1, this.contentHeight)));
    }
}
