package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BuiltInPreset;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;

/**
 * The World Generation screen: category tabs on top, the settings of the chosen tab on the left, the world preview on
 * the right and the actions at the bottom.
 *
 * <p>The layout is computed from the scaled screen size, so it works from the 320×240 minimum (large GUI scales) up to
 * big windows: the preview always stays visible and shrinks or grows with the space, the settings list scrolls when it
 * does not fit, and buttons fall back to icons when their labels do not fit.
 */
public final class WorldGenerationSettingsScreen extends BaseScreen {
    private static final int MARGIN = 8;
    private static final int COLUMN_GAP = 12;
    private static final int PANEL_PADDING = 4;
    private static final int ROW_HEIGHT = 20;
    private static final int MIN_ROW_SPACING = 22;
    private static final int MAX_ROW_SPACING = 25;
    private static final int ICON_BOX = 20;
    private static final int VALUE_BOX_WIDTH = 44;
    private static final int SCROLLBAR_WIDTH = 4;
    private static final int MIN_LIST_WIDTH = 160;
    private static final int MAX_LIST_WIDTH = 380;
    private static final int MIN_PREVIEW_SIZE = 48;
    private static final int MAX_PREVIEW_SIZE = WorldPreview.SIZE * 4;
    private static final int ZOOM_ROW = 24;
    /** Height the body is laid out for; taller screens center it vertically instead of leaving a gap at the bottom. */
    private static final int BODY_DESIGN_HEIGHT = 230;
    private static final int CHOICE_CAPTION = 11;
    private static final int TAB_SPACING = 2;
    private static final int TAB_GROUP_GAP = 6;
    private static final int ICON_TAB_WIDTH = 26;
    private static final int FOOTER_BUTTONS = 5;
    private static final int FOOTER_SPACING = 3;
    private static final int MAX_FOOTER_BUTTON_WIDTH = 110;

    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFA0A0A0;
    private static final int DESIGNER_COLOR = 0xFF5B9BE6;
    private static final int ADVANCED_COLOR = 0xFF8A8A8A;
    private static final int OTHER_MODS_COLOR = 0xFF6FBF5A;
    private static final int CHANGED_COLOR = 0xFFFFD25A;
    private static final int PANEL_COLOR = 0x66000000;

    private final CreateWorldScreen parent;
    private final WorldPreview preview = new WorldPreview();
    private final List<Row> rows = new ArrayList<>();
    private final List<Placed> scrolled = new ArrayList<>();
    private final List<IconSlot> iconSlots = new ArrayList<>();
    private final List<Decoration> decorations = new ArrayList<>();
    private final List<AbstractWidget> selectedSegments = new ArrayList<>();
    private WorldgenSetting.Category category = WorldgenSetting.Category.LAYOUT;
    private Layout layout;
    private int[] designerTabs = new int[2];
    private int[] advancedTabs = new int[2];
    private int[] modTabs = new int[2];
    private int[] selectedTab = new int[2];
    private List<FormattedCharSequence> hintLines = List.of();
    private int hintY;
    private final List<Caption> captions = new ArrayList<>();
    private int rowSpacing = MIN_ROW_SPACING;
    private int rowsWidth;
    private int contentHeight;
    private int scroll;
    private double fittedSpan = -1;
    private GenerationConfig config;
    private BuiltInPreset selectedPreset = BuiltInPreset.VANILLA;
    private PresetRepository.NamedPreset defaultPreset;
    /** The preview map as one texture (where supported) and the colors last copied into it. */
    private final GuiTexture mapTexture = new GuiTexture("preview", WorldPreview.SIZE, WorldPreview.SIZE);
    private int[] mapColors;
    // Text that only changes with the config, cached so frames do not re-wrap or re-translate it.
    private GenerationConfig noticeConfig;
    private PresetRepository.NamedPreset noticePreset;
    private List<FormattedCharSequence> noticeLines = List.of();
    private boolean noticeHighlighted;
    private int scaleSpan = -1;
    private int scaleWidth = -1;
    private Component scaleText;

    private record Row(WorldgenSetting setting, WorldgenSlider slider, EditBox box) {}

    /** A widget in the scrolling settings list; {@code rowY} is the top of its row before scrolling. */
    private record Placed(AbstractWidget widget, int baseY, int rowY) {}

    /** The icon box at the start of a setting's row, showing what its value does. */
    private record IconSlot(WorldgenSetting setting, int x, int rowY, boolean dimmed) {}

    /** The line above a choice setting that names it and its current choice; the text is cached per value. */
    private static final class Caption {
        final WorldgenSetting setting;
        final int y;
        double value = Double.NaN;
        Component text;

        Caption(WorldgenSetting setting, int y) {
            this.setting = setting;
            this.y = y;
        }
    }

    /** An icon drawn over a button, {@code offsetX} from its left edge. */
    private record Decoration(AbstractWidget widget, int[] icon, int offsetX) {}

    private record Layout(boolean roomy, int tabY, int bodyTop, int bodyBottom, int listX, int listWidth, int mapX,
        int mapY, int mapSize, boolean previewCaption, int footerY, int noticeY, int noticeLines) {}

    public WorldGenerationSettingsScreen(CreateWorldScreen parent) {
        super(Component.translatable("betterworldgen.title"));
        this.parent = parent;
        this.config = ClientDraftConfigs.get(parent);
    }

    @Override
    protected void init() {
        this.rows.clear();
        this.scrolled.clear();
        this.iconSlots.clear();
        this.decorations.clear();
        this.selectedSegments.clear();
        this.captions.clear();
        this.noticeConfig = null;
        if (!this.category.isAvailable()) this.category = WorldgenSetting.Category.LAYOUT;
        this.layout = this.computeLayout();
        this.initTabs();
        this.initSettings();
        this.initPreviewControls();
        this.initFooter();
        this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll));
        this.applyScroll();
        if (this.preview.colors() == null) this.requestPreview();
    }

    /** Reads the default preset from disk once each time the screen is shown, not on every rebuild of its widgets. */
    @Override
    public void added() {
        super.added();
        this.defaultPreset = PresetRepository.loadDefault().orElse(null);
    }

    /** Frees the preview and icon textures; they are rebuilt when the screen is shown again. */
    @Override
    public void removed() {
        super.removed();
        this.mapTexture.close();
        this.mapColors = null;
        IconAtlas.INSTANCE.release();
    }

    private Layout computeLayout() {
        boolean roomy = this.height >= 300;
        int tabY = roomy ? 30 : 17;
        int bodyTop = tabY + 23 + (roomy ? 8 : 5);
        int footerY = this.height - MARGIN - ROW_HEIGHT;
        int inner = this.width - 2 * MARGIN;
        int noticeLines = this.noticeLineCount(inner);
        int noticeY = footerY - 3 - noticeLines * 10;
        int bodyBottom = noticeY - 3 - PANEL_PADDING;
        int bodyHeight = bodyBottom - bodyTop;

        // The preview is as large as the body allows, but never squeezes the settings below a usable width.
        int mapSize = Math.min(bodyHeight - ZOOM_ROW, MAX_PREVIEW_SIZE);
        mapSize = Math.min(mapSize, Math.min(inner - COLUMN_GAP - MIN_LIST_WIDTH - 4, inner / 2));
        mapSize = Math.max(MIN_PREVIEW_SIZE, mapSize);
        boolean caption = bodyHeight - ZOOM_ROW - mapSize >= 12;
        int panelHeight = (caption ? 11 : 0) + 2 + mapSize + ZOOM_ROW;
        int offset = Math.max(0, (bodyHeight - Math.max(panelHeight, BODY_DESIGN_HEIGHT)) / 2);
        bodyTop += offset;
        bodyBottom -= offset;
        int panelWidth = mapSize + 4;
        int listWidth = Math.max(MIN_LIST_WIDTH, Math.min(MAX_LIST_WIDTH, inner - COLUMN_GAP - panelWidth));
        int total = listWidth + COLUMN_GAP + panelWidth;
        int listX = Math.max(MARGIN, (this.width - total) / 2);
        int mapX = listX + listWidth + COLUMN_GAP + 2;
        int mapY = bodyTop + 2 + (caption ? 11 : 0);
        return new Layout(roomy, tabY, bodyTop, bodyBottom, listX, listWidth, mapX, mapY, mapSize, caption, footerY,
            noticeY, noticeLines);
    }

    // ---- Tabs ----

    private void initTabs() {
        WorldgenSetting.Category[] categories = Arrays.stream(WorldgenSetting.Category.values())
            .filter(WorldgenSetting.Category::isAvailable).toArray(WorldgenSetting.Category[]::new);
        int count = categories.length;
        int groups = 1;
        for (int i = 1; i < count; i++) {
            if (tabGroup(categories[i]) != tabGroup(categories[i - 1])) groups++;
        }
        int gaps = TAB_GROUP_GAP * (groups - 1) + TAB_SPACING * (count - groups);
        int available = this.width - 2 * MARGIN - gaps;
        Component[] labels = new Component[count];
        int[] natural = new int[count];
        int sum = 0;
        for (int i = 0; i < count; i++) {
            labels[i] = Component.translatable(categories[i].translationKey());
            natural[i] = this.labelledWidth(labels[i]);
            sum += natural[i];
        }
        // Every tab labelled when they fit; otherwise only the selected tab keeps its label and the others show icons.
        int[] widths = new int[count];
        boolean[] labelled = new boolean[count];
        if (sum <= available) {
            int extra = Math.min(30, (available - sum) / count);
            for (int i = 0; i < count; i++) {
                widths[i] = natural[i] + extra;
                labelled[i] = true;
            }
        } else {
            int selected = Arrays.asList(categories).indexOf(this.category);
            for (int i = 0; i < count; i++) widths[i] = ICON_TAB_WIDTH;
            int room = available - ICON_TAB_WIDTH * (count - 1);
            if (room >= natural[selected]) {
                widths[selected] = natural[selected];
                labelled[selected] = true;
            }
        }
        int total = gaps;
        for (int width : widths) total += width;
        int x = (this.width - total) / 2;
        int y = this.layout.tabY();
        this.designerTabs = new int[] {Integer.MAX_VALUE, 0};
        this.advancedTabs = new int[] {Integer.MAX_VALUE, 0};
        this.modTabs = new int[] {Integer.MAX_VALUE, 0};
        for (int i = 0; i < count; i++) {
            WorldgenSetting.Category value = categories[i];
            if (i > 0) x += tabGroup(value) != tabGroup(categories[i - 1]) ? TAB_GROUP_GAP : TAB_SPACING;
            // Each tab explains what it changes, so the names can stay short.
            Component tooltip = (tabGroup(value) == 1 ? Component.translatable("betterworldgen.advanced").append(": ").append(labels[i])
                : labels[i].copy()).append("\n").append(Component.translatable(value.translationKey() + ".tooltip"));
            Button tab = this.iconButton(x, y, widths[i], WorldgenIcons.category(value), labelled[i] ? labels[i] : null,
                ignored -> {
                    this.category = value;
                    this.scroll = 0;
                    this.rebuildWidgets();
                }, tooltip);
            tab.active = value != this.category;
            this.addRenderableWidget(tab);
            int[] group = switch (tabGroup(value)) {
                case 0 -> this.designerTabs;
                case 1 -> this.advancedTabs;
                default -> this.modTabs;
            };
            group[0] = Math.min(group[0], x);
            group[1] = Math.max(group[1], x + widths[i]);
            if (value == this.category) this.selectedTab = new int[] {x, x + widths[i]};
            x += widths[i];
        }
    }

    /** The group a tab belongs to: 0 designer, 1 Advanced, 2 other mods. */
    private static int tabGroup(WorldgenSetting.Category category) {
        if (category.isDesigner()) return 0;
        return category == WorldgenSetting.Category.OTHER_MODS ? 2 : 1;
    }

    // ---- Settings list ----

    private void initSettings() {
        Layout l = this.layout;
        List<WorldgenSetting> settings = this.visibleSettings();
        boolean reroll = this.config.isDesigned() ? this.category == WorldgenSetting.Category.LAYOUT
            : this.config.hasPlannedMountains() && this.category == WorldgenSetting.Category.MOUNTAINS;
        String hintKey = this.config.isDesigned() ? null : switch (this.category) {
            case LAYOUT -> "betterworldgen.natural_hint";
            case MOUNTAINS -> this.config.hasPlannedMountains() ? null : "betterworldgen.mountains_hint";
            default -> null;
        };
        boolean hint = hintKey != null;
        int bodyHeight = l.bodyBottom() - l.bodyTop();
        this.hintLines = hint ? this.font.split(Component.translatable(hintKey), l.listWidth() - 8) : List.of();
        int hintHeight = hint ? 6 + this.hintLines.size() * 10 : 0;
        int rowCount = settings.size() + (reroll ? 1 : 0);
        int captions = 0;
        // Choices are measured at the narrowest the list can get (with a scrollbar), so the row count stays the same.
        int choiceWidth = l.listWidth() - SCROLLBAR_WIDTH - 2 - ICON_BOX - 3;
        for (WorldgenSetting setting : settings) {
            if (setting.format() != WorldgenSetting.Format.CHOICE) continue;
            captions += CHOICE_CAPTION;
            rowCount += this.choiceRows(setting, choiceWidth) - 1;
        }
        int extra = hintHeight + captions;
        int fitting = rowCount <= 0 ? MIN_ROW_SPACING : (bodyHeight - extra + (MIN_ROW_SPACING - ROW_HEIGHT)) / rowCount;
        this.rowSpacing = Math.max(MIN_ROW_SPACING, Math.min(MAX_ROW_SPACING, fitting));
        this.contentHeight = Math.max(0, rowCount * this.rowSpacing - (this.rowSpacing - ROW_HEIGHT)) + extra;
        boolean scrolls = this.contentHeight > bodyHeight;
        this.rowsWidth = l.listWidth() - (scrolls ? SCROLLBAR_WIDTH + 2 : 0);

        int controlX = l.listX() + ICON_BOX + 3;
        int right = l.listX() + this.rowsWidth;
        int valueX = right - VALUE_BOX_WIDTH;
        int sliderWidth = valueX - 3 - controlX;
        int y = l.bodyTop();
        for (WorldgenSetting setting : settings) {
            String inactive = this.inactiveReason(setting);
            boolean replaced = inactive != null;
            if (setting.format() == WorldgenSetting.Format.CHOICE) {
                // A caption names the setting and its current choice; the segments below may only show icons.
                this.captions.add(new Caption(setting, y));
                y += CHOICE_CAPTION;
                this.iconSlots.add(new IconSlot(setting, l.listX(), y, replaced));
                int choiceRows = this.choiceRows(setting, choiceWidth);
                this.addChoiceSegments(setting, controlX, y, right - controlX, inactive, choiceRows);
                y += this.rowSpacing * choiceRows;
                continue;
            }
            this.iconSlots.add(new IconSlot(setting, l.listX(), y, replaced));
            WorldgenSlider slider = new WorldgenSlider(controlX, y, sliderWidth, setting, () -> this.config, this::onSliderChanged);
            EditBox box = new EditBox(this.font, valueX + 1, y + 1, VALUE_BOX_WIDTH - 2, 18, Component.translatable(setting.translationKey()));
            box.setMaxLength(6);
            // Vanilla dropped EditBox.setFilter in 26.1; NeoForge kept it until 26.2. Without it the box checks values on commit.
            //#if MC < 26.1 || LOADER == neoforge && MC < 26.2
            box.setFilter(text -> text.matches("[-+0-9.,%]*"));
            //#endif
            box.setValue(setting.formatEditable(this.config.get(setting)));
            box.setTooltip(Tooltip.create(Component.translatable(setting.format() == WorldgenSetting.Format.PERCENT
                ? "betterworldgen.value_box.percent" : "betterworldgen.value_box.bias",
                setting.formatEditable(setting.min()), setting.formatEditable(setting.max()))));
            if (replaced) {
                // The layout plan or another mod decides this; the slider stays visible but disabled so the tab keeps its shape.
                slider.active = false;
                box.setEditable(false);
                slider.setTooltip(Tooltip.create(Component.translatable(inactive)));
            }
            Row row = new Row(setting, slider, box);
            box.setResponder(text -> this.onValueTyped(row, text));
            this.rows.add(row);
            this.place(slider, y, y);
            this.place(box, y + 1, y);
            y += this.rowSpacing;
        }
        if (reroll) {
            String key = this.config.isDesigned() ? "betterworldgen.reroll" : "betterworldgen.reroll_ranges";
            Component label = Component.translatable(key);
            Button button = this.iconButton(l.listX(), y, this.rowsWidth, WorldgenIcons.action(WorldgenIcons.Action.RANDOMIZE),
                this.fits(this.rowsWidth, label) ? label : null, ignored -> this.rerollLayout(),
                Component.translatable(key + ".tooltip"));
            this.place(button, y, y);
            y += this.rowSpacing;
        }
        this.hintY = y - (this.rowSpacing - ROW_HEIGHT) + 6;
    }

    /** Why a setting does nothing with the current settings and mods (a translation key), or {@code null} when it applies. */
    private String inactiveReason(WorldgenSetting setting) {
        if (!this.config.hasEffect(setting)) {
            return this.config.tectonicFollowsLayout() ? "betterworldgen.other_mods.tectonic_own" : "betterworldgen.other_mods.tectonic_keeps";
        }
        if (this.config.isDesigned() && setting.isReplacedByDesigner()) return "betterworldgen.advanced.replaced";
        return null;
    }

    /**
     * A choice setting as one button per value, each showing the value's icon (World Shape) or its name; the chosen one
     * is pressed in. When {@code inactive} names a reason, the setting does nothing right now and every button is disabled.
     */
    private void addChoiceSegments(WorldgenSetting setting, int x, int y, int width, String inactive, int rows) {
        boolean icons = setting == WorldgenSetting.WORLD_SHAPE;
        int first = (int) setting.min();
        int count = (int) setting.max() - first + 1;
        int columns = (count + rows - 1) / rows;
        int each = (width - TAB_SPACING * (columns - 1)) / columns;
        boolean iconsAndText = true;
        boolean textOnly = true;
        for (int i = 0; i < count; i++) {
            Component name = Component.translatable(setting.choiceKey(first + i));
            iconsAndText &= this.fits(each, name);
            textOnly &= this.font.width(name) + 8 <= each;
        }
        int current = (int) Math.round(this.config.get(setting));
        int rowTop = y;
        for (int i = 0; i < count; i++) {
            int value = first + i;
            int column = i % columns;
            y = rowTop + i / columns * this.rowSpacing;
            Component name = Component.translatable(setting.choiceKey(value));
            // Each choice explains itself: what it does, not just what the setting is.
            Component tooltip = name.copy().append("\n").append(Component.translatable(setting.choiceKey(value) + ".tooltip"));
            if (inactive != null) tooltip = Component.translatable(inactive);
            int bx = x + column * (each + TAB_SPACING);
            int bw = column == columns - 1 ? x + width - bx : each;
            Button.OnPress press = ignored -> this.setConfig(this.config.with(setting, value));
            Button button = !icons || !iconsAndText && textOnly
                ? Button.builder(name, press).bounds(bx, y, bw, ROW_HEIGHT).tooltip(Tooltip.create(tooltip)).build()
                : this.iconButton(bx, y, bw, WorldgenIcons.shape(value), iconsAndText ? name : null, press, tooltip);
            button.active = value != current && inactive == null;
            if (value == current) this.selectedSegments.add(button);
            this.place(button, y, y);
        }
    }

    /**
     * Rows a choice setting takes: one, or two when the names of its choices only fit with half as many per row (so
     * every choice keeps its name rather than becoming a bare icon).
     */
    private int choiceRows(WorldgenSetting setting, int width) {
        int first = (int) setting.min();
        int count = (int) setting.max() - first + 1;
        if (count < 4 || this.choiceNamesFit(setting, width, count)) return 1;
        return this.choiceNamesFit(setting, width, (count + 1) / 2) ? 2 : 1;
    }

    private boolean choiceNamesFit(WorldgenSetting setting, int width, int columns) {
        int each = (width - TAB_SPACING * (columns - 1)) / columns;
        boolean icons = setting == WorldgenSetting.WORLD_SHAPE;
        for (int value = (int) setting.min(); value <= (int) setting.max(); value++) {
            Component name = Component.translatable(setting.choiceKey(value));
            if (icons ? !this.fits(each, name) : this.font.width(name) + 8 > each) return false;
        }
        return true;
    }

    private void place(AbstractWidget widget, int baseY, int rowY) {
        this.scrolled.add(new Placed(widget, baseY, rowY));
        this.addRenderableWidget(widget);
    }

    private int maxScroll() {
        return Math.max(0, this.contentHeight - (this.layout.bodyBottom() - this.layout.bodyTop()));
    }

    /** Moves the list widgets to the scroll position and hides rows that are not fully inside the list. */
    private void applyScroll() {
        for (Placed placed : this.scrolled) {
            placed.widget().setY(placed.baseY() - this.scroll);
            setVisible(placed.widget(), this.rowVisible(placed.rowY()));
        }
    }

    // Minecraft 26.4 made AbstractWidget.visible protected; the accessors don't exist on every older version.
    private static boolean isVisible(AbstractWidget widget) {
        //#if MC >= 26.4
        //$$ return widget.isVisible();
        //#else
        return widget.visible;
        //#endif
    }

    private static void setVisible(AbstractWidget widget, boolean visible) {
        //#if MC >= 26.4
        //$$ widget.setVisible(visible);
        //#else
        widget.visible = visible;
        //#endif
    }

    private boolean rowVisible(int rowY) {
        int y = rowY - this.scroll;
        return y >= this.layout.bodyTop() && y + ROW_HEIGHT <= this.layout.bodyBottom();
    }

    //#if MC < 1.20.2
    //$$ @Override
    //$$ public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
    //$$     return this.scrolled(mouseX, mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollY);
    //$$ }
    //#else
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return this.scrolled(mouseX, mouseY, scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    //#endif

    /** Zooms the preview or scrolls the settings list under the mouse; false if neither is there. */
    private boolean scrolled(double mouseX, double mouseY, double scrollY) {
        Layout l = this.layout;
        if (l != null && scrollY != 0) {
            if (mouseX >= l.mapX() && mouseX < l.mapX() + l.mapSize() && mouseY >= l.mapY() && mouseY < l.mapY() + l.mapSize()) {
                if (scrollY > 0 ? this.preview.canZoomIn() : this.preview.canZoomOut()) this.zoomPreview(scrollY > 0 ? -1 : 1);
                return true;
            }
            boolean overList = mouseX >= l.listX() - PANEL_PADDING && mouseX < l.listX() + l.listWidth() + PANEL_PADDING
                && mouseY >= l.bodyTop() && mouseY < l.bodyBottom();
            if (overList && this.maxScroll() > 0) {
                this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - (int) Math.round(scrollY * this.rowSpacing)));
                this.applyScroll();
                return true;
            }
        }
        return false;
    }

    // ---- Preview and footer ----

    private void initPreviewControls() {
        Layout l = this.layout;
        int below = l.mapY() + l.mapSize() + 4;
        Button zoomOut = Button.builder(Component.literal("-"), ignored -> this.zoomPreview(1))
            .bounds(l.mapX() - 2, below, 20, 20).tooltip(Tooltip.create(Component.translatable("betterworldgen.preview.zoom_out"))).build();
        zoomOut.active = this.preview.canZoomOut();
        this.addRenderableWidget(zoomOut);
        Button zoomIn = Button.builder(Component.literal("+"), ignored -> this.zoomPreview(-1))
            .bounds(l.mapX() + l.mapSize() + 2 - 20, below, 20, 20).tooltip(Tooltip.create(Component.translatable("betterworldgen.preview.zoom_in"))).build();
        zoomIn.active = this.preview.canZoomIn();
        this.addRenderableWidget(zoomIn);
    }

    private void initFooter() {
        int inner = this.width - 2 * MARGIN;
        int each = Math.min(MAX_FOOTER_BUTTON_WIDTH, (inner - FOOTER_SPACING * (FOOTER_BUTTONS - 1)) / FOOTER_BUTTONS);
        int x = (this.width - each * FOOTER_BUTTONS - FOOTER_SPACING * (FOOTER_BUTTONS - 1)) / 2;
        int y = this.layout.footerY();
        int step = each + FOOTER_SPACING;
        Component presetName = Component.translatable(this.selectedPreset.translationKey());
        this.footerButton(x, y, each, WorldgenIcons.Action.DONE, CommonComponents.GUI_DONE, null, null, ignored -> this.onClose());
        this.footerButton(x + step, y, each, WorldgenIcons.Action.RESET, Component.translatable("betterworldgen.reset"), null, null,
            ignored -> {
                this.selectedPreset = BuiltInPreset.VANILLA;
                this.applyPreset(GenerationConfig.VANILLA);
            });
        this.footerButton(x + step * 2, y, each, WorldgenIcons.Action.RANDOMIZE, Component.translatable("betterworldgen.randomize"),
            null, null, ignored -> this.randomize());
        this.footerButton(x + step * 3, y, each, WorldgenIcons.Action.PRESETS, Component.translatable("betterworldgen.saved_presets"),
            null, null, ignored -> BaseScreen.show(new PresetLibraryScreen(this)));
        // A plain button rather than CycleButton, whose builder changed in 1.21.11: one compiled jar fits all 1.21.x.
        this.footerButton(x + step * 4, y, each, WorldgenIcons.Action.BUILT_IN,
            Component.translatable("betterworldgen.built_in").append(": ").append(presetName), presetName,
            Component.translatable("betterworldgen.built_in.tooltip"), ignored -> {
                BuiltInPreset[] presets = BuiltInPreset.values();
                this.selectedPreset = presets[(this.selectedPreset.ordinal() + 1) % presets.length];
                this.applyPreset(this.selectedPreset.config());
            });
    }

    /** A footer button with an icon and its full label, a shorter label, or only the icon, whichever fits. */
    private void footerButton(int x, int y, int width, WorldgenIcons.Action icon, Component full, Component shorter,
        Component description, Button.OnPress onPress) {
        Component label = this.fits(width, full) ? full : shorter != null && this.fits(width, shorter) ? shorter : null;
        Component tooltip = description;
        if (label != full) tooltip = description == null ? full : full.copy().append("\n").append(description);
        this.addRenderableWidget(this.iconButton(x, y, width, WorldgenIcons.action(icon), label, onPress, tooltip));
    }

    /** Width of a button showing an icon and {@code label}. */
    private int labelledWidth(Component label) {
        return this.font.width(label) + WorldgenIcons.SIZE + 14;
    }

    private boolean fits(int width, Component label) {
        return this.labelledWidth(label) <= width;
    }

    /**
     * A button with an icon: before the label when {@code label} is given (the label is padded with spaces that leave
     * room for the icon), or centered on its own.
     */
    private Button iconButton(int x, int y, int width, int[] icon, Component label, Button.OnPress onPress, Component tooltip) {
        Component message;
        int offset;
        if (label == null) {
            message = Component.empty();
            offset = (width - WorldgenIcons.SIZE) / 2;
        } else {
            int spaceWidth = Math.max(1, this.font.width(" "));
            int spaces = (WorldgenIcons.SIZE + 3 + spaceWidth - 1) / spaceWidth;
            message = Component.literal(" ".repeat(spaces)).append(label);
            int textX = width / 2 - this.font.width(message) / 2;
            offset = textX + (spaces * spaceWidth - WorldgenIcons.SIZE) / 2 - 1;
        }
        Button.Builder builder = Button.builder(message, onPress).bounds(x, y, width, ROW_HEIGHT);
        if (tooltip != null) builder.tooltip(Tooltip.create(tooltip));
        Button button = builder.build();
        this.decorations.add(new Decoration(button, icon, offset));
        return button;
    }

    /** The settings shown in the current tab; designer options that do not apply to the chosen shape are hidden. */
    private List<WorldgenSetting> visibleSettings() {
        List<WorldgenSetting> visible = new ArrayList<>();
        int shape = this.config.worldShape();
        for (WorldgenSetting setting : this.category.settings()) {
            if (setting == WorldgenSetting.LAYOUT_SEED || !setting.isAvailable()) continue;
            // A Natural world shows only the layout choice and, when planned mountains are on, the mountain options.
            if (setting.isDesigner() && !this.config.uses(setting)) continue;
            boolean endless = shape == WorldgenSetting.SHAPE_ENDLESS;
            if (endless && (setting == WorldgenSetting.WORLD_SIZE || setting == WorldgenSetting.CONTINENT_COUNT)) continue;
            if (!endless && setting == WorldgenSetting.OCEAN_GAP) continue;
            visible.add(setting);
        }
        return visible;
    }

    private void rerollLayout() {
        double current = this.config.get(WorldgenSetting.LAYOUT_SEED);
        double next = current;
        RandomSource random = RandomSource.create();
        while (next == current) next = random.nextInt((int) WorldgenSetting.LAYOUT_SEED.max() + 1);
        this.setConfig(this.config.with(WorldgenSetting.LAYOUT_SEED, next));
    }

    /** Opens the settings for a Create World screen (called from the World tab's button). */
    public static void open(CreateWorldScreen parent) {
        BaseScreen.show(new WorldGenerationSettingsScreen(parent));
    }

    /** 1 once the preview finished (or cannot be shown); used by the client self-test. */
    float previewProgress() {
        if (this.preview.unavailable()) return 1.0F;
        return this.preview.colors() == null ? 0.0F : this.preview.progress();
    }

    /** Switches tabs; used by the client self-test. */
    void selectCategory(WorldgenSetting.Category category) {
        this.category = category;
        this.scroll = 0;
        this.rebuildWidgets();
    }

    public GenerationConfig getConfig() {
        return this.config;
    }

    public CreateWorldScreen parent() {
        return this.parent;
    }

    public void setConfig(GenerationConfig config) {
        this.updateConfig(config);
        this.rebuildWidgets();
    }

    /** Applies a preset or share code but keeps the choices for other installed mods, which presets are not about. */
    public void applyPreset(GenerationConfig config) {
        this.setConfig(config.withModOptionsOf(this.config));
    }

    private void onSliderChanged(GenerationConfig config) {
        this.updateConfig(config);
        // Only the dragged setting changes; leave the other boxes alone instead of resetting every one per mouse move.
        for (Row row : this.rows) {
            String text = row.setting().formatEditable(config.get(row.setting()));
            if (!row.box().isFocused() && !text.equals(row.box().getValue())) row.box().setValue(text);
        }
    }

    private void onValueTyped(Row row, String text) {
        if (!row.box().isFocused()) return;
        double value = row.setting().parseEditable(text);
        boolean valid = !Double.isNaN(value);
        row.box().setTextColor(valid ? 0xE0E0E0 : 0xFF6060);
        if (valid && value != this.config.get(row.setting())) {
            this.updateConfig(this.config.with(row.setting(), value));
            row.slider().syncFromConfig();
        }
    }

    private void updateConfig(GenerationConfig config) {
        this.config = config;
        ClientDraftConfigs.set(this.parent, config);
        this.requestPreview();
    }

    private void requestPreview() {
        double span = this.designSpan();
        if (span > 0 && span != this.fittedSpan) {
            // Zoom so the whole designed area (or a few endless continents) fits the map.
            this.fittedSpan = span;
            this.preview.fit(span);
        }
        this.preview.request(this.parent.getUiState().getSettings(), this.parent.getUiState().getSettings().options().seed(), this.config);
    }

    /** Milliseconds the last finished preview took; used by the client self-test. */
    long lastPreviewMillis() {
        return this.preview.lastDurationNanos() / 1_000_000L;
    }

    /** Milliseconds until the last preview's coarse first pass was shown; used by the client self-test. */
    long lastCoarsePreviewMillis() {
        return this.preview.lastCoarseNanos() / 1_000_000L;
    }

    void zoomPreview(int direction) {
        this.preview.zoom(direction);
        this.requestPreview();
        this.rebuildWidgets();
    }

    /** Blocks the preview should show for the current design, or -1 for Classic worlds. */
    private double designSpan() {
        if (!this.config.isDesigned()) return -1;
        if (this.config.worldShape() == WorldgenSetting.SHAPE_ENDLESS) {
            return 2.5 * (2.0 * this.config.get(WorldgenSetting.CONTINENT_RADIUS) + this.config.get(WorldgenSetting.OCEAN_GAP));
        }
        return this.config.get(WorldgenSetting.WORLD_SIZE) * 1.15;
    }

    /** Randomizes the designer options of a designed world, or the Advanced options of a Classic one. */
    private void randomize() {
        RandomSource random = RandomSource.create();
        boolean designed = this.config.isDesigned();
        GenerationConfig randomized = designed ? GenerationConfig.VANILLA.with(WorldgenSetting.WORLD_SHAPE, this.config.worldShape())
            : GenerationConfig.VANILLA;
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            if (setting == WorldgenSetting.WORLD_SHAPE || setting.isDesigner() != designed || setting.isModOption()) continue;
            double normalized = 0.08 + random.nextDouble() * 0.84;
            randomized = randomized.with(setting, setting.denormalize(normalized));
        }
        this.applyPreset(randomized);
    }

    @Override
    public void onClose() {
        this.preview.cancel();
        ClientDraftConfigs.set(this.parent, this.config);
        BaseScreen.show(this.parent);
    }

    // ---- Rendering ----

    private Component notice() {
        if (this.defaultPreset != null && this.defaultPreset.config().sameValues(this.config)) {
            return Component.translatable("betterworldgen.default_preset_notice", this.defaultPreset.name());
        }
        if (this.defaultPreset != null) {
            return Component.translatable("betterworldgen.default_preset_overridden_notice", this.defaultPreset.name());
        }
        return Component.translatable(this.config.isVanilla() ? "betterworldgen.vanilla_notice" : "betterworldgen.custom_notice");
    }

    /** Lines to reserve for the notice: enough for the current one and for the Vanilla/Custom ones it switches between. */
    private int noticeLineCount(int width) {
        int lines = this.font.split(this.notice(), width).size();
        lines = Math.max(lines, this.font.split(Component.translatable("betterworldgen.vanilla_notice"), width).size());
        lines = Math.max(lines, this.font.split(Component.translatable("betterworldgen.custom_notice"), width).size());
        return Math.max(1, Math.min(2, lines));
    }

    @Override
    protected void renderBackdrop(Canvas canvas) {
        Layout l = this.layout;
        if (l == null) return;
        int listBottom = Math.min(l.bodyBottom(), l.bodyTop() + this.contentHeight);
        canvas.fill(l.listX() - PANEL_PADDING, l.bodyTop() - PANEL_PADDING, l.listX() + l.listWidth() + PANEL_PADDING,
            listBottom + PANEL_PADDING, PANEL_COLOR);
        int panelBottom = l.mapY() + l.mapSize() + ZOOM_ROW + PANEL_PADDING;
        canvas.fill(l.mapX() - 2 - PANEL_PADDING, l.bodyTop() - PANEL_PADDING, l.mapX() + l.mapSize() + 2 + PANEL_PADDING,
            panelBottom, PANEL_COLOR);
    }

    @Override
    protected void renderContents(Canvas canvas) {
        Layout l = this.layout;
        IconAtlas.INSTANCE.nextFrame();
        canvas.centeredText(this.title, this.width / 2, 6, WHITE);

        // Tab groups: a colored strip under the designer and the Advanced tabs, white under the selected tab.
        int strip = l.tabY() + 21;
        if (l.roomy()) {
            canvas.centeredText(Component.translatable("betterworldgen.designer"), (this.designerTabs[0] + this.designerTabs[1]) / 2,
                l.tabY() - 11, 0xFFA0C8FF);
            canvas.centeredText(Component.translatable("betterworldgen.advanced"), (this.advancedTabs[0] + this.advancedTabs[1]) / 2,
                l.tabY() - 11, GRAY);
        }
        canvas.fill(this.designerTabs[0], strip, this.designerTabs[1], strip + 2, DESIGNER_COLOR);
        canvas.fill(this.advancedTabs[0], strip, this.advancedTabs[1], strip + 2, ADVANCED_COLOR);
        if (this.modTabs[0] < this.modTabs[1]) canvas.fill(this.modTabs[0], strip, this.modTabs[1], strip + 2, OTHER_MODS_COLOR);
        canvas.fill(this.selectedTab[0], strip, this.selectedTab[1], strip + 2, WHITE);

        for (Decoration decoration : this.decorations) {
            AbstractWidget widget = decoration.widget();
            if (isVisible(widget)) canvas.icon(decoration.icon(), widget.getX() + decoration.offsetX(), widget.getY() + 2, 1, false);
        }
        for (AbstractWidget segment : this.selectedSegments) {
            if (isVisible(segment)) {
                canvas.fill(segment.getX() + 2, segment.getY() + ROW_HEIGHT - 3, segment.getX() + segment.getWidth() - 2,
                    segment.getY() + ROW_HEIGHT - 2, CHANGED_COLOR);
            }
        }
        for (IconSlot slot : this.iconSlots) {
            if (!this.rowVisible(slot.rowY())) continue;
            int x = slot.x();
            int y = slot.rowY() - this.scroll;
            double value = this.config.get(slot.setting());
            // A gold frame marks settings that differ from their default.
            boolean changed = !slot.setting().isVanilla(value) && !slot.dimmed();
            canvas.fill(x, y, x + ICON_BOX, y + ICON_BOX, changed ? CHANGED_COLOR : 0xFF505050);
            canvas.fill(x + 1, y + 1, x + ICON_BOX - 1, y + ICON_BOX - 1, 0xFF000000);
            canvas.icon(WorldgenIcons.setting(slot.setting(), value), x + 2, y + 2, 1, slot.dimmed());
        }
        for (Caption caption : this.captions) {
            int y = caption.y - this.scroll;
            if (y >= l.bodyTop() && this.rowVisible(caption.y + CHOICE_CAPTION)) {
                double value = this.config.get(caption.setting);
                if (caption.text == null || value != caption.value) {
                    caption.value = value;
                    caption.text = Component.translatable(caption.setting.translationKey()).append(": ")
                        .append(Component.translatable(caption.setting.choiceKey(value)));
                }
                canvas.text(caption.text, l.listX() + 1, y + 1, WHITE);
            }
        }
        for (int i = 0; i < this.hintLines.size(); i++) {
            int y = this.hintY + i * 10 - this.scroll;
            if (y >= l.bodyTop() && y + 9 <= l.bodyBottom()) {
                canvas.centeredText(this.hintLines.get(i), l.listX() + l.listWidth() / 2, y, GRAY);
            }
        }
        this.renderScrollbar(canvas);
        this.renderPreview(canvas);

        if (this.noticeConfig != this.config || this.noticePreset != this.defaultPreset) {
            this.noticeConfig = this.config;
            this.noticePreset = this.defaultPreset;
            this.noticeLines = this.font.split(this.notice(), this.width - 2 * MARGIN);
            this.noticeHighlighted = (this.defaultPreset != null && this.defaultPreset.config().sameValues(this.config))
                || !this.config.isVanilla();
        }
        for (int i = 0; i < Math.min(l.noticeLines(), this.noticeLines.size()); i++) {
            canvas.centeredText(this.noticeLines.get(i), this.width / 2, l.noticeY() + 1 + i * 10, this.noticeHighlighted ? 0xFF80E080 : GRAY);
        }
    }

    /** The map cell by cell, for versions without the texture path: cell edges rounded to whole pixels, equal neighbours as one fill. */
    private void mapFills(Canvas canvas, int[] colors, int left, int top, int size) {
        int cells = WorldPreview.SIZE;
        for (int z = 0; z < cells; z++) {
            int y0 = top + z * size / cells;
            int y1 = top + (z + 1) * size / cells;
            if (y1 == y0) continue;
            int x = 0;
            while (x < cells) {
                int color = colors[z * cells + x];
                int end = x + 1;
                while (end < cells && colors[z * cells + end] == color) end++;
                canvas.fill(left + x * size / cells, y0, left + end * size / cells, y1, color);
                x = end;
            }
        }
    }

    private void renderScrollbar(Canvas canvas) {
        int max = this.maxScroll();
        if (max <= 0) return;
        Layout l = this.layout;
        int x = l.listX() + l.listWidth() - SCROLLBAR_WIDTH;
        int top = l.bodyTop();
        int height = l.bodyBottom() - top;
        int thumb = Math.max(12, height * height / this.contentHeight);
        int thumbY = top + (height - thumb) * this.scroll / max;
        canvas.fill(x, top, x + SCROLLBAR_WIDTH, top + height, 0x40FFFFFF);
        canvas.fill(x, thumbY, x + SCROLLBAR_WIDTH, thumbY + thumb, 0xFFB0B0B0);
    }

    private void renderPreview(Canvas canvas) {
        this.preview.tick();
        Layout l = this.layout;
        int left = l.mapX();
        int top = l.mapY();
        int size = l.mapSize();
        int cells = WorldPreview.SIZE;
        if (l.previewCaption()) canvas.centeredText(Component.translatable("betterworldgen.preview"), left + size / 2, top - 11, WHITE);
        canvas.fill(left - 2, top - 2, left + size + 2, top + size + 2, 0xFF606060);
        canvas.fill(left, top, left + size, top + size, 0xFF202020);
        int[] colors = this.preview.colors();
        if (this.preview.unavailable()) {
            List<FormattedCharSequence> lines = this.font.split(Component.translatable("betterworldgen.preview.unavailable"), size - 6);
            for (int i = 0; i < lines.size(); i++) {
                canvas.centeredText(lines.get(i), left + size / 2, top + size / 2 - lines.size() * 5 + i * 10, GRAY);
            }
        } else if (colors != null) {
            if (colors != this.mapColors) {
                for (int i = 0; i < colors.length; i++) this.mapTexture.set(i % cells, i / cells, colors[i]);
                this.mapColors = colors;
            }
            if (!canvas.texture(this.mapTexture, left, top, left + size, top + size, 0, 0, cells, cells)) {
                canvas.batch(() -> this.mapFills(canvas, colors, left, top, size));
            }
            // Outline of the designed area, then the spawn marker at the world origin.
            int center = size / 2;
            if (this.config.isDesigned() && this.config.worldShape() != WorldgenSetting.SHAPE_ENDLESS) {
                double pixelsPerBlock = (double) size / cells / this.preview.blocksPerPixel();
                int half = (int) Math.round(this.config.get(WorldgenSetting.WORLD_SIZE) / 2.0 * pixelsPerBlock);
                if (half < center) {
                    int x0 = left + center - half;
                    int x1 = left + center + half;
                    int z0 = top + center - half;
                    int z1 = top + center + half;
                    canvas.fill(x0, z0, x1, z0 + 1, 0x80FFFFFF);
                    canvas.fill(x0, z1 - 1, x1, z1, 0x80FFFFFF);
                    canvas.fill(x0, z0, x0 + 1, z1, 0x80FFFFFF);
                    canvas.fill(x1 - 1, z0, x1, z1, 0x80FFFFFF);
                }
            }
            int marker = size >= 120 ? 2 : 1;
            canvas.fill(left + center - marker, top + center - marker, left + center + marker, top + center + marker, 0xFFFF3030);
        }
        // Scale between the zoom buttons; just the numbers when the sentence does not fit.
        int span = this.preview.blocksPerPixel() * cells;
        if (span != this.scaleSpan || size != this.scaleWidth) {
            this.scaleSpan = span;
            this.scaleWidth = size;
            this.scaleText = Component.translatable("betterworldgen.preview.scale", span, span);
            if (this.font.width(this.scaleText) > size + 4 - 44) this.scaleText = Component.literal(span + "×" + span);
        }
        canvas.centeredText(this.scaleText, left + size / 2, top + size + 10, 0xFF909090);
    }
}
