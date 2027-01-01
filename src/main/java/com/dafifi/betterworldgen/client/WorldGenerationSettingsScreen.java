package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
import com.dafifi.betterworldgen.BuiltInPreset;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.ShareCode;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/**
 * The World Generation screen: pages at the side, the cards of the chosen page in the middle and the world preview on
 * the right. It opens on the ready-made presets, each with a small map of what it makes of the player's seed.
 *
 * <p>It is opened from the World tab, or by pressing Create New World, and then goes on to create the world.
 *
 * <p>The layout is computed from the scaled screen size, so it works from the 320×240 minimum (large GUI scales) up to
 * big windows: the preview always stays visible and grows with the space, the cards take as many columns as fit, and
 * the page list and buttons fall back to icons when their names do not fit.
 */
public final class WorldGenerationSettingsScreen extends BaseScreen {
    private static final int HEADER = 30;
    private static final int FOOTER = 30;
    private static final int MARGIN = 6;
    private static final int GAP = 6;
    private static final int BUTTON_HEIGHT = 20;
    /** From this width on the pages at the side show their names. */
    private static final int NAMED_PAGES_WIDTH = 540;
    private static final int ICON_PAGES_WIDTH = 30;
    private static final int MAX_PAGE_HEIGHT = 25;
    private static final int PAGE_GROUP_GAP = 7;
    private static final int MIN_CARDS_WIDTH = 176;
    private static final int PRESET_CARD_WIDTH = 150;
    private static final int OPTION_CARD_WIDTH = 150;
    private static final int SETTING_CARD_WIDTH = 230;
    private static final int PRESET_PICTURE = PresetMaps.PIXELS;
    private static final int PICTURE_WIDTH = SettingPictures.WIDTH / 2;
    private static final int PICTURE_HEIGHT = SettingPictures.HEIGHT / 2;
    private static final int CARD_PADDING = 7;
    private static final int VALUE_BOX_WIDTH = 44;
    private static final int MIN_PREVIEW_SIZE = 48;
    private static final int MAX_PREVIEW_SIZE = WorldPreview.SIZE * 4;
    /** Below the map: the zoom buttons, then Reroll. */
    private static final int PREVIEW_CONTROLS = 2 * (BUTTON_HEIGHT + 4);
    private static final int TEXT_COLOR = 0xFFE0E0E0;
    private static final int MAX_FOOTER_BUTTON_WIDTH = 120;
    private static final Component MY_MIX = Component.translatable("betterworldgen.my_mix");

    /** The pages, in groups: ready-made worlds, the planned layout, Minecraft's own land, and other mods. */
    private enum Page {
        READY_MADE("ready_made", null, 0),
        SAVED("saved_presets", null, 0),
        LAYOUT(null, WorldgenSetting.Category.LAYOUT, 1),
        MOUNTAINS(null, WorldgenSetting.Category.MOUNTAINS, 1),
        LAND_WATER(null, WorldgenSetting.Category.LAND_WATER, 2),
        TERRAIN(null, WorldgenSetting.Category.TERRAIN, 2),
        CLIMATE(null, WorldgenSetting.Category.CLIMATE, 2),
        OTHER_MODS(null, WorldgenSetting.Category.OTHER_MODS, 3);

        final WorldgenSetting.Category category;
        final int group;
        private final String key;

        Page(String id, WorldgenSetting.Category category, int group) {
            this.category = category;
            this.group = group;
            this.key = category == null ? "betterworldgen." + id : category.translationKey();
        }

        Component title() { return Component.translatable(this.key); }
        Component hint() { return Component.translatable(this.key + ".tooltip"); }

        int[] icon() {
            return this.category != null ? WorldgenIcons.page(this.category)
                : WorldgenIcons.page(this == SAVED ? WorldgenIcons.Page.SAVED : WorldgenIcons.Page.READY_MADE);
        }

        static List<Page> available() {
            return Arrays.stream(values()).filter(page -> page.category == null || page.category.isAvailable()).toList();
        }
    }

    private final CreateWorldScreen parent;
    /** Creates the world, when the screen was opened because the player is about to; otherwise null. */
    private final Runnable create;
    private final WorldPreview preview = new WorldPreview();
    private final PresetMaps presetMaps = new PresetMaps();
    private final GuiTexture mapTexture = new GuiTexture("preview", WorldPreview.PIXELS, WorldPreview.PIXELS);
    private int[] mapColors;
    private double fittedSpan = -1;

    private GenerationConfig config;
    /** The player's own settings from before they tried a preset, so trying one loses nothing; null without any. */
    private GenerationConfig mix;
    private Map<String, GenerationConfig> saved = Map.of();
    private String defaultPreset;
    private boolean askWhenCreating;
    private Component currentName = Component.empty();

    private Page page = Page.READY_MADE;
    private String search = "";
    private String newPresetName = "";
    /** The saved preset whose Delete button was pressed once. */
    private String deleting;
    private Component savedStatus = Component.empty();

    private ScrollArea cards;
    private MouseArea scrollbar;
    private final List<SettingRow> settingRows = new ArrayList<>();
    private final List<Decoration> decorations = new ArrayList<>();
    private int sideWidth;
    private int mapX;
    private int mapY;
    private int mapSize;
    private boolean mapCaption;
    private Button zoomIn;
    private Button zoomOut;
    private Button reroll;
    private Button resetPage;
    private Component rerollTooltip;
    private GuiEventListener lastFocused;
    private int scaleSpan = -1;
    private int scaleWidth = -1;
    private Component scaleText;

    private record SettingRow(WorldgenSetting setting, WorldgenSlider slider, EditBox box, Button reset, boolean inactive) {}

    /** An icon drawn over a button, {@code offsetX} from its left edge. */
    private record Decoration(AbstractWidget widget, int[] icon, int offsetX) {
        void draw(Canvas canvas) {
            canvas.icon(this.icon, this.widget.getX() + this.offsetX, this.widget.getY() + 2, !this.widget.active);
        }
    }

    public WorldGenerationSettingsScreen(CreateWorldScreen parent) {
        this(parent, null);
    }

    private WorldGenerationSettingsScreen(CreateWorldScreen parent, Runnable create) {
        super(Component.translatable("betterworldgen.title"));
        this.parent = parent;
        this.create = create;
        this.config = ClientDraftConfigs.get(parent);
        this.reloadSaved();
        if (this.presetName(this.config) == null) this.mix = this.config;
        this.currentName = this.nameOf(this.config);
    }

    /** Opens the settings for a Create World screen (called from the World tab's button). */
    public static void open(CreateWorldScreen parent) {
        ClientDraftConfigs.markSeen(parent);
        BaseScreen.show(new WorldGenerationSettingsScreen(parent));
    }

    /**
     * Called when the player is about to create a world: shows this screen first, once, unless they have already been
     * here, have a default preset, asked not to be shown it, or chose a world type the settings do nothing for.
     *
     * @param create creates the world
     * @return whether the screen was opened, so the world must not be created yet
     */
    public static boolean askFirst(CreateWorldScreen parent, Runnable create) {
        if (ClientDraftConfigs.isSeen(parent)) return false;
        ClientDraftConfigs.markSeen(parent);
        if (!(parent.getUiState().getSettings().selectedDimensions().overworld() instanceof NoiseBasedChunkGenerator)) return false;
        if (!PresetRepository.asksWhenCreating() || PresetRepository.loadDefaultName().isPresent()) return false;
        BaseScreen.show(new WorldGenerationSettingsScreen(parent, create));
        return true;
    }

    // ---- Layout ----

    @Override
    protected void init() {
        this.decorations.clear();
        this.lastFocused = null;
        int oldScroll = this.cards == null ? 0 : this.cards.scroll();
        int middle = this.height - HEADER - FOOTER;
        List<Page> pages = Page.available();
        boolean named = this.width >= NAMED_PAGES_WIDTH;
        this.sideWidth = ICON_PAGES_WIDTH;
        if (named) {
            int longest = 0;
            for (Page one : pages) longest = Math.max(longest, this.font.width(one.title()));
            this.sideWidth = Math.max(100, Math.min(Math.min(160, this.width / 4), longest + 39));
        }

        // The preview is as large as the height allows, but leaves the cards most of the width.
        this.mapSize = Math.min(Math.min(middle - 2 * MARGIN - 4 - PREVIEW_CONTROLS, this.width / 4), MAX_PREVIEW_SIZE);
        this.mapSize = Math.min(this.mapSize, this.width - this.sideWidth - MIN_CARDS_WIDTH - 3 * MARGIN);
        this.mapSize = Math.max(MIN_PREVIEW_SIZE, this.mapSize);
        this.mapCaption = middle - 2 * MARGIN - 4 - PREVIEW_CONTROLS - this.mapSize >= 12
            && this.font.width(Component.translatable("betterworldgen.preview")) <= this.mapSize + 4;
        this.mapX = this.width - MARGIN - 2 - this.mapSize;
        this.mapY = HEADER + MARGIN + 2 + (this.mapCaption ? 12 : 0);

        this.initHeader();
        this.initFooter();
        this.initPreviewControls();
        this.initPages(pages, named, middle);

        int left = this.sideWidth + MARGIN;
        this.cards = new ScrollArea(left, HEADER, this.mapX - 2 - MARGIN - left, middle);
        this.scrollbar = new MouseArea(left + this.cards.width - ScrollArea.BAR_WIDTH, HEADER, ScrollArea.BAR_WIDTH, middle,
            mouseY -> this.cards.scrollToMouse(mouseY));
        this.addWidget(this.scrollbar);
        // Cards scrolled under the header and footer must not get the clicks there; these come first in line.
        this.addWidget(new MouseArea(0, 0, this.width, HEADER, mouseY -> {}));
        this.addWidget(new MouseArea(0, this.height - FOOTER, this.width, FOOTER, mouseY -> {}));
        this.fill();
        this.cards.scrollTo(oldScroll);
        this.requestPreview();
    }

    private void initHeader() {
        int boxWidth = Math.max(60, Math.min(150, this.width / 4));
        EditBox box = new EditBox(this.font, this.width - MARGIN - boxWidth, 6, boxWidth, 18, Component.translatable("betterworldgen.search"));
        box.setHint(Component.translatable("betterworldgen.search"));
        box.setMaxLength(50);
        box.setValue(this.search);
        box.setResponder(text -> {
            if (text.equals(this.search)) return;
            this.search = text;
            this.cards.scrollTo(0);
            this.fill();
        });
        this.addRenderableWidget(box);
    }

    private void initPages(List<Page> pages, boolean named, int middle) {
        int gaps = 0;
        for (int i = 1; i < pages.size(); i++) if (pages.get(i).group != pages.get(i - 1).group) gaps++;
        int gap = Math.max(0, Math.min(PAGE_GROUP_GAP, (middle - pages.size() * 18) / Math.max(1, gaps)));
        int pageHeight = Math.min(MAX_PAGE_HEIGHT, (middle - 2 - gaps * gap) / pages.size());
        int y = HEADER + 2;
        for (int i = 0; i < pages.size(); i++) {
            Page one = pages.get(i);
            if (i > 0 && one.group != pages.get(i - 1).group) y += gap;
            SideTab tab = new SideTab(this.font, this.sideWidth, pageHeight, one.icon(), one.title(), one.hint(), named,
                () -> this.search.isBlank() && this.page == one, () -> this.isChanged(one), () -> this.turnTo(one));
            tab.setY(y);
            this.addRenderableWidget(tab);
            y += pageHeight;
        }
    }

    private void initPreviewControls() {
        int below = this.mapY + this.mapSize + 4;
        this.zoomOut = Button.builder(Component.literal("-"), ignored -> this.zoomPreview(1))
            .bounds(this.mapX - 2, below, 20, BUTTON_HEIGHT).tooltip(Tooltip.create(Component.translatable("betterworldgen.preview.zoom_out"))).build();
        this.zoomIn = Button.builder(Component.literal("+"), ignored -> this.zoomPreview(-1))
            .bounds(this.mapX + this.mapSize + 2 - 20, below, 20, BUTTON_HEIGHT).tooltip(Tooltip.create(Component.translatable("betterworldgen.preview.zoom_in"))).build();
        this.addRenderableWidget(this.zoomOut);
        this.addRenderableWidget(this.zoomIn);
        int width = this.mapSize + 4;
        Component label = Component.translatable("betterworldgen.reroll");
        this.reroll = this.iconButton(this.mapX - 2, width, WorldgenIcons.Action.RANDOMIZE, this.fits(width, label) ? label : null,
            ignored -> this.rerollLayout(), null, this.decorations);
        this.reroll.setY(below + BUTTON_HEIGHT + 4);
        this.rerollTooltip = null;
        this.addRenderableWidget(this.reroll);
    }

    private void initFooter() {
        int each = Math.min(MAX_FOOTER_BUTTON_WIDTH, (this.width - 2 * MARGIN - 3 * 4) / 4);
        this.resetPage = this.footerButton(MARGIN, each, WorldgenIcons.Action.RESET, Component.translatable("betterworldgen.reset_page"),
            Component.translatable("betterworldgen.reset_page.tooltip"), ignored -> this.resetPage());
        this.footerButton(MARGIN + each + 4, each, WorldgenIcons.Action.RANDOMIZE, Component.translatable("betterworldgen.randomize"),
            Component.translatable("betterworldgen.randomize.tooltip"), ignored -> this.randomize());
        int right = this.width - MARGIN - each;
        if (this.create == null) {
            this.footerButton(right, each, WorldgenIcons.Action.DONE, CommonComponents.GUI_DONE, null, ignored -> this.onClose());
        } else {
            this.footerButton(right - each - 4, each, WorldgenIcons.Action.BACK, CommonComponents.GUI_BACK, null, ignored -> this.onClose());
            this.footerButton(right, each, WorldgenIcons.Action.DONE, Component.translatable("selectWorld.create"), null, ignored -> this.createWorld());
        }
    }

    /** Goes back and creates the world the player was about to create. */
    void createWorld() {
        this.onClose();
        this.create.run();
    }

    /** A footer button with its icon and label, only the label, or only the icon, whichever fits. */
    private Button footerButton(int x, int width, WorldgenIcons.Action icon, Component label, Component description, Button.OnPress onPress) {
        int y = this.height - FOOTER + 5;
        Button button;
        if (!this.fits(width, label) && this.font.width(label) + 6 <= width) {
            Button.Builder builder = Button.builder(label, onPress).bounds(x, y, width, BUTTON_HEIGHT);
            if (description != null) builder.tooltip(Tooltip.create(description));
            button = builder.build();
        } else {
            boolean labelled = this.fits(width, label);
            Component tooltip = labelled ? description : description == null ? label : label.copy().append("\n").append(description);
            button = this.iconButton(x, width, icon, labelled ? label : null, onPress, tooltip, this.decorations);
            button.setY(y);
        }
        return this.addRenderableWidget(button);
    }

    /** Whether a button this wide has room for an icon and the label. */
    private boolean fits(int width, Component label) {
        return this.font.width(label) + WorldgenIcons.SIZE + 14 <= width;
    }

    /**
     * A button with an icon: before the label when {@code label} is given (the label is padded with spaces that leave
     * room for the icon), or centered on its own. The icon is added to {@code decorations}.
     */
    private Button iconButton(int x, int width, WorldgenIcons.Action icon, Component label, Button.OnPress onPress,
        Component tooltip, List<Decoration> decorations) {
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
        Button.Builder builder = Button.builder(message, onPress).bounds(x, 0, width, BUTTON_HEIGHT);
        if (tooltip != null) builder.tooltip(Tooltip.create(tooltip));
        Button button = builder.build();
        decorations.add(new Decoration(button, WorldgenIcons.action(icon), offset));
        return button;
    }

    // ---- Cards ----

    /** Fills the middle with the chosen page, or with what was searched for. Keeps the scroll position and the focus. */
    private void fill() {
        List<AbstractWidget> old = this.cards.widgets();
        int focused = this.getFocused() instanceof AbstractWidget widget ? old.indexOf(widget) : -1;
        for (AbstractWidget widget : old) this.removeWidget(widget);
        int scroll = this.cards.scroll();
        this.cards.clear();
        this.settingRows.clear();
        if (!this.search.isBlank()) this.fillSearch();
        else switch (this.page) {
            case READY_MADE -> this.fillReadyMade();
            case SAVED -> this.fillSaved();
            default -> this.fillSettings();
        }
        for (AbstractWidget widget : this.cards.widgets()) this.addWidget(widget);
        this.cards.scrollTo(scroll);
        List<AbstractWidget> now = this.cards.widgets();
        if (focused >= 0) this.setFocused(focused < now.size() ? now.get(focused) : null);
        this.refresh();
    }

    /** The lines of a text within the cards. Returns where the next thing goes. */
    private int text(int y, Component text, int color) {
        List<FormattedCharSequence> lines = this.font.split(text, this.cards.room());
        int bottom = y + lines.size() * 10;
        this.cards.paint(y, bottom, (canvas, top) -> {
            for (int i = 0; i < lines.size(); i++) canvas.text(lines.get(i), this.cards.x, top + y + i * 10, color);
        });
        return bottom;
    }

    /** The top of a page: its icon, its name and what it is for. */
    private int heading(Page page) {
        int indent = WorldgenIcons.PAGE_SIZE + 6;
        List<FormattedCharSequence> hint = this.font.split(page.hint(), this.cards.room() - indent);
        int y = MARGIN + 2;
        int bottom = y + Math.max(WorldgenIcons.PAGE_SIZE, 11 + hint.size() * 10);
        this.cards.paint(y, bottom, (canvas, top) -> {
            canvas.pageIcon(page.icon(), this.cards.x, top + y);
            canvas.text(page.title(), this.cards.x + indent, top + y + 1, Style.WHITE);
            for (int i = 0; i < hint.size(); i++) canvas.text(hint.get(i), this.cards.x + indent, top + y + 12 + i * 10, Style.SOFT);
        });
        return bottom + GAP + 2;
    }

    /** The name of a group of cards, with a line from it to the edge. */
    private int groupHeading(int y, Component name) {
        int from = this.cards.x + this.font.width(name) + 6;
        this.cards.paint(y, y + 10, (canvas, top) -> Style.rule(canvas, from, this.cards.x + this.cards.room(), top + y + 3));
        return this.text(y, name, Style.NOTE) + 3;
    }

    private int columns(int cardWidth, int max) {
        return Math.max(1, Math.min(max, (this.cards.room() + GAP) / (cardWidth + GAP)));
    }

    private int columnWidth(int columns) {
        return (this.cards.room() - GAP * (columns - 1)) / columns;
    }

    /** Lays out cards in rows, each row as high as its highest card. Returns where the next thing goes. */
    private int grid(int y, int columns, List<ChoiceCard> all) {
        int width = this.columnWidth(columns);
        for (int first = 0; first < all.size(); first += columns) {
            List<ChoiceCard> row = all.subList(first, Math.min(all.size(), first + columns));
            ChoiceCard.align(row);
            for (int i = 0; i < row.size(); i++) {
                row.get(i).setX(this.cards.x + i * (width + GAP));
                this.cards.add(row.get(i), y);
            }
            y += row.get(0).getHeight() + GAP;
        }
        return y;
    }

    private ChoiceCard presetCard(int width, Component name, Component hint, GenerationConfig preset) {
        ChoiceCard.Picture picture = (canvas, x, y) -> {
            int[] map = this.presetMaps.get(preset.withModOptionsOf(this.config));
            if (map == null) canvas.fill(x, y, x + PRESET_PICTURE, y + PRESET_PICTURE, 0xFF202020);
            else TileAtlas.MAPS.draw(canvas, map, x, y, PRESET_PICTURE, PRESET_PICTURE);
        };
        return new ChoiceCard(this.font, this.cards.x, width, PRESET_PICTURE, PRESET_PICTURE, picture, name, hint,
            () -> this.isSameWorld(preset), () -> this.applyPreset(preset));
    }

    private ChoiceCard presetCard(int width, BuiltInPreset preset) {
        return this.presetCard(width, Component.translatable(preset.translationKey()),
            Component.translatable(preset.translationKey() + ".tooltip"), preset.config());
    }

    private void fillReadyMade() {
        int y = this.heading(Page.READY_MADE);
        // A default preset already decides for every new world, so the screen is not shown then.
        if (this.defaultPreset == null) {
            TickBox ask = new TickBox(this.font, this.cards.x, this.cards.room(), Component.translatable("betterworldgen.show_when_creating"),
                () -> this.askWhenCreating, this::toggleAsk);
            this.cards.add(ask, y);
            y += ask.getHeight() + GAP + 2;
        }
        int columns = this.columns(PRESET_CARD_WIDTH, 4);
        int width = this.columnWidth(columns);
        for (BuiltInPreset.Group group : BuiltInPreset.Group.values()) {
            List<ChoiceCard> row = new ArrayList<>();
            for (BuiltInPreset preset : BuiltInPreset.values()) {
                if (preset.group() == group) row.add(this.presetCard(width, preset));
            }
            if (group == BuiltInPreset.Group.BASIC && this.mix != null) {
                row.add(this.presetCard(width, MY_MIX, Component.translatable("betterworldgen.my_mix.tooltip"), this.mix));
            }
            if (group != BuiltInPreset.Group.BASIC) y = this.groupHeading(y + 3, Component.translatable(group.translationKey()));
            y = this.grid(y, columns, row);
        }
    }

    private void fillSaved() {
        int room = this.cards.room();
        int x = this.cards.x;
        int y = this.heading(Page.SAVED);

        Component saveLabel = Component.translatable("betterworldgen.save");
        int saveWidth = Math.min(room / 2, Math.max(50, this.font.width(saveLabel) + 12));
        Button save = Button.builder(saveLabel, ignored -> this.savePreset()).bounds(x + room - saveWidth, 0, saveWidth, BUTTON_HEIGHT).build();
        save.active = !this.newPresetName.isBlank();
        EditBox name = new EditBox(this.font, x + 1, 0, room - saveWidth - 6, 18, Component.translatable("betterworldgen.preset_name"));
        name.setHint(Component.translatable("betterworldgen.preset_name"));
        name.setMaxLength(32);
        name.setValue(this.newPresetName);
        name.setResponder(text -> {
            this.newPresetName = text;
            save.active = !text.isBlank();
        });
        this.cards.add(name, y + 1);
        this.cards.add(save, y);
        y += BUTTON_HEIGHT + 4;

        int half = (room - 4) / 2;
        this.cards.add(Button.builder(Component.translatable("betterworldgen.copy_code"), ignored -> this.copyCode()).bounds(x, 0, half, BUTTON_HEIGHT)
            .tooltip(Tooltip.create(Component.translatable("betterworldgen.copy_code.tooltip"))).build(), y);
        this.cards.add(Button.builder(Component.translatable("betterworldgen.paste_code"), ignored -> this.pasteCode()).bounds(x + room - half, 0, half, BUTTON_HEIGHT)
            .tooltip(Tooltip.create(Component.translatable("betterworldgen.paste_code.tooltip"))).build(), y);
        y += BUTTON_HEIGHT + GAP;
        if (!this.savedStatus.getString().isEmpty()) y = this.text(y, this.savedStatus, Style.NOTE) + GAP;
        if (this.saved.isEmpty()) {
            this.text(y, Component.translatable("betterworldgen.saved_presets.empty"), Style.SOFT);
            return;
        }

        int buttons = BUTTON_HEIGHT + 4;
        for (Map.Entry<String, GenerationConfig> entry : this.saved.entrySet()) {
            String preset = entry.getKey();
            boolean isDefault = preset.equals(this.defaultPreset);
            Component hint = Component.translatable(preset.equals(this.deleting) ? "betterworldgen.delete.again"
                : isDefault ? "betterworldgen.saved_presets.default" : "betterworldgen.saved_presets.use");
            ChoiceCard card = this.presetCard(room - buttons, Component.literal(preset), hint, entry.getValue());
            this.cards.add(card, y);
            List<Decoration> icons = new ArrayList<>();
            Button star = this.iconButton(x + room - BUTTON_HEIGHT, BUTTON_HEIGHT, isDefault ? WorldgenIcons.Action.DEFAULT : WorldgenIcons.Action.NOT_DEFAULT, null,
                ignored -> this.toggleDefault(preset, isDefault),
                Component.translatable(isDefault ? "betterworldgen.clear_default" : "betterworldgen.set_default"), icons);
            Button delete = this.iconButton(x + room - BUTTON_HEIGHT, BUTTON_HEIGHT, WorldgenIcons.Action.DELETE, null,
                ignored -> this.deletePreset(preset), Component.translatable("betterworldgen.delete"), icons);
            this.cards.add(star, y);
            this.cards.add(delete, y + BUTTON_HEIGHT + 4);
            int row = y;
            this.cards.paintOver(y, y + card.getHeight(), (canvas, top) -> {
                for (Decoration icon : icons) icon.draw(canvas);
            });
            y += card.getHeight() + GAP;
        }
    }

    private void fillSettings() {
        int y = this.heading(this.page);
        y = this.settingCards(y, this.visibleSettings(this.page));
        String hint = this.config.isDesigned() ? null : switch (this.page) {
            case LAYOUT -> "betterworldgen.natural_hint";
            case MOUNTAINS -> this.config.hasPlannedMountains() ? null : "betterworldgen.mountains_hint";
            default -> null;
        };
        if (hint != null) this.text(y + 2, Component.translatable(hint), Style.SOFT);
    }

    private void fillSearch() {
        String[] words = this.search.toLowerCase(Locale.ROOT).strip().split("\\s+");
        int y = MARGIN + 2;
        int columns = this.columns(PRESET_CARD_WIDTH, 4);
        List<ChoiceCard> presets = new ArrayList<>();
        for (BuiltInPreset preset : BuiltInPreset.values()) {
            if (matches(words, preset.translationKey(), preset.translationKey() + ".tooltip")) presets.add(this.presetCard(this.columnWidth(columns), preset));
        }
        this.saved.forEach((name, preset) -> {
            if (Arrays.stream(words).allMatch(name.toLowerCase(Locale.ROOT)::contains)) {
                presets.add(this.presetCard(this.columnWidth(columns), Component.literal(name), Component.translatable("betterworldgen.saved_presets.use"), preset));
            }
        });
        if (!presets.isEmpty()) y = this.grid(this.groupHeading(y, Page.READY_MADE.title()), columns, presets) + 3;
        boolean found = !presets.isEmpty();
        for (Page one : Page.available()) {
            if (one.category == null) continue;
            List<WorldgenSetting> settings = this.visibleSettings(one).stream().filter(setting -> matches(words, searchKeys(setting))).toList();
            if (settings.isEmpty()) continue;
            found = true;
            y = this.settingCards(this.groupHeading(y, one.title()), settings) + 3;
        }
        if (!found) this.text(y, Component.translatable("betterworldgen.search.none"), Style.SOFT);
    }

    private static String[] searchKeys(WorldgenSetting setting) {
        List<String> keys = new ArrayList<>(List.of(setting.translationKey(), setting.translationKey() + ".tooltip"));
        if (setting.format() == WorldgenSetting.Format.CHOICE) {
            for (int value = (int) setting.min(); value <= (int) setting.max(); value++) keys.add(setting.choiceKey(value));
        }
        return keys.toArray(String[]::new);
    }

    /** Whether every word is somewhere in the translated texts. */
    private static boolean matches(String[] words, String... keys) {
        StringBuilder text = new StringBuilder();
        for (String key : keys) text.append(Component.translatable(key).getString()).append('\n');
        String all = text.toString().toLowerCase(Locale.ROOT);
        return Arrays.stream(words).allMatch(all::contains);
    }

    /** Cards for settings: sliders side by side where there is room, choices over the whole width. */
    private int settingCards(int y, List<WorldgenSetting> settings) {
        int columns = this.columns(SETTING_CARD_WIDTH, 3);
        int width = this.columnWidth(columns);
        List<WorldgenSetting> row = new ArrayList<>();
        for (WorldgenSetting setting : settings) {
            if (setting.format() == WorldgenSetting.Format.CHOICE) {
                y = this.optionCards(this.settingRow(y, width, row), setting);
                continue;
            }
            row.add(setting);
            if (row.size() == columns) y = this.settingRow(y, width, row);
        }
        return this.settingRow(y, width, row);
    }

    /** One row of slider cards of the same height; empties the list. */
    private int settingRow(int y, int width, List<WorldgenSetting> row) {
        if (row.isEmpty()) return y;
        int textWidth = width - 3 * CARD_PADDING - PICTURE_WIDTH - 2;
        int textHeight = PICTURE_HEIGHT + 2;
        for (WorldgenSetting setting : row) textHeight = Math.max(textHeight, 11 + this.font.split(this.description(setting), textWidth).size() * 9);
        int controls = CARD_PADDING + textHeight + 5;
        int height = controls + BUTTON_HEIGHT + CARD_PADDING;
        for (int i = 0; i < row.size(); i++) {
            this.settingCard(row.get(i), this.cards.x + i * (width + GAP), y, width, height, controls, textWidth);
        }
        row.clear();
        return y + height + GAP;
    }

    /** What the setting does, or why it does nothing at the moment. */
    private Component description(WorldgenSetting setting) {
        String inactive = this.inactiveReason(setting);
        return Component.translatable(inactive != null ? inactive : setting.translationKey() + ".tooltip");
    }

    private void settingCard(WorldgenSetting setting, int x, int y, int width, int height, int controls, int textWidth) {
        boolean inactive = this.inactiveReason(setting) != null;
        List<FormattedCharSequence> name = this.font.split(Component.translatable(setting.translationKey()), textWidth);
        List<FormattedCharSequence> lines = this.font.split(this.description(setting), textWidth);
        this.cards.paint(y, y + height, (canvas, top) -> {
            int cardY = top + y;
            double value = this.config.get(setting);
            // Gold marks settings that differ from their default.
            boolean changed = !inactive && !setting.isVanilla(value);
            Style.card(canvas, x, cardY, x + width, cardY + height, false, false);
            int iconX = x + CARD_PADDING;
            int iconY = cardY + CARD_PADDING;
            Style.picture(canvas, iconX, iconY, PICTURE_WIDTH, PICTURE_HEIGHT, changed);
            canvas.picture(SettingPictures.of(setting, value), iconX + 1, iconY + 1, inactive);
            int textX = iconX + PICTURE_WIDTH + 2 + CARD_PADDING;
            canvas.text(name.get(0), textX, iconY, inactive ? Style.DIM : changed ? Style.CHANGED : Style.WHITE);
            for (int i = 0; i < lines.size(); i++) canvas.text(lines.get(i), textX, iconY + 11 + i * 9, inactive ? Style.DIM : Style.SOFT);
        });

        int controlsY = y + controls;
        int resetX = x + width - CARD_PADDING - BUTTON_HEIGHT;
        int boxX = resetX - 3 - VALUE_BOX_WIDTH;
        int sliderX = x + CARD_PADDING;
        WorldgenSlider slider = new WorldgenSlider(sliderX, 0, boxX - 3 - sliderX, setting, () -> this.config, this::updateConfig);
        EditBox box = new EditBox(this.font, boxX + 1, 0, VALUE_BOX_WIDTH - 2, 18, Component.translatable(setting.translationKey()));
        box.setMaxLength(6);
        // Vanilla dropped EditBox.setFilter in 26.1; NeoForge kept it until 26.2. Without it the box checks values on commit.
        //#if MC < 26.1 || LOADER == neoforge && MC < 26.2
        box.setFilter(text -> text.matches("[-+0-9.,%]*"));
        //#endif
        box.setValue(setting.formatEditable(this.config.get(setting)));
        box.setTooltip(Tooltip.create(Component.translatable(setting.format() == WorldgenSetting.Format.PERCENT
            ? "betterworldgen.value_box.percent" : "betterworldgen.value_box.bias",
            setting.formatEditable(setting.min()), setting.formatEditable(setting.max()))));
        List<Decoration> icon = new ArrayList<>();
        Button reset = this.iconButton(resetX, BUTTON_HEIGHT, WorldgenIcons.Action.RESET, null,
            ignored -> this.setConfig(this.config.with(setting, setting.vanilla())), Component.translatable("betterworldgen.reset_setting"), icon);
        if (inactive) {
            // The layout plan or another mod decides this; the slider stays so the page keeps its shape.
            slider.active = false;
            box.setEditable(false);
        }
        SettingRow row = new SettingRow(setting, slider, box, reset, inactive);
        box.setResponder(text -> this.onValueTyped(row, text));
        this.settingRows.add(row);
        this.cards.add(slider, controlsY);
        this.cards.add(box, controlsY + 1);
        this.cards.add(reset, controlsY);
        int mark = sliderX + 4 + (int) Math.round(setting.normalize(setting.vanilla()) * (slider.getWidth() - 8));
        this.cards.paintOver(controlsY, controlsY + BUTTON_HEIGHT, (canvas, top) -> {
            icon.get(0).draw(canvas);
            // Where the slider stands by default.
            canvas.fill(mark - 1, top + controlsY + BUTTON_HEIGHT - 3, mark + 1, top + controlsY + BUTTON_HEIGHT - 1, inactive ? Style.DIM : Style.CHANGED);
        });
    }

    /** A choice setting: its name, then a card for each choice that says what it does. */
    private int optionCards(int y, WorldgenSetting setting) {
        String inactive = this.inactiveReason(setting);
        y = this.groupHeading(y, Component.translatable(setting.translationKey()));
        if (inactive != null) y = this.text(y, Component.translatable(inactive), Style.DIM) + 3;
        int columns = this.columns(OPTION_CARD_WIDTH, 2);
        List<ChoiceCard> options = new ArrayList<>();
        for (int value = (int) setting.min(); value <= (int) setting.max(); value++) {
            int choice = value;
            int[] picture = SettingPictures.of(setting, choice);
            ChoiceCard card = new ChoiceCard(this.font, this.cards.x, this.columnWidth(columns), PICTURE_WIDTH, PICTURE_HEIGHT,
                (canvas, left, top) -> canvas.picture(picture, left, top, inactive != null),
                Component.translatable(setting.choiceKey(choice)), Component.translatable(setting.choiceKey(choice) + ".tooltip"),
                () -> Math.round(this.config.get(setting)) == choice, () -> this.setConfig(this.config.with(setting, choice)));
            card.active = inactive == null;
            options.add(card);
        }
        return this.grid(y, columns, options);
    }

    /** Why a setting does nothing with the current settings and mods (a translation key), or {@code null} when it applies. */
    private String inactiveReason(WorldgenSetting setting) {
        if (!this.config.hasEffect(setting)) {
            return this.config.tectonicFollowsLayout() ? "betterworldgen.other_mods.tectonic_own" : "betterworldgen.other_mods.tectonic_keeps";
        }
        if (this.config.isDesigned() && setting.isReplacedByDesigner()) return "betterworldgen.advanced.replaced";
        return null;
    }

    /** The settings shown on a page; designer options that do not apply to the chosen layout are hidden. */
    private List<WorldgenSetting> visibleSettings(Page page) {
        List<WorldgenSetting> visible = new ArrayList<>();
        boolean endless = this.config.worldShape() == WorldgenSetting.SHAPE_ENDLESS;
        for (WorldgenSetting setting : page.category.settings()) {
            if (setting == WorldgenSetting.LAYOUT_SEED || !setting.isAvailable()) continue;
            // A Natural world shows only the layout choice and, when planned mountains are on, the mountain options.
            if (setting.isDesigner() && !this.config.uses(setting)) continue;
            if (endless && (setting == WorldgenSetting.WORLD_SIZE || setting == WorldgenSetting.CONTINENT_COUNT)) continue;
            if (!endless && setting == WorldgenSetting.OCEAN_GAP) continue;
            visible.add(setting);
        }
        return visible;
    }

    // ---- Changing settings ----

    private void turnTo(Page page) {
        this.page = page;
        this.deleting = null;
        this.savedStatus = Component.empty();
        this.cards.scrollTo(0);
        if (this.search.isEmpty()) this.fill();
        else {
            this.search = "";
            this.rebuildWidgets();
        }
    }

    private boolean isChanged(Page page) {
        return page.category != null && this.visibleSettings(page).stream()
            .anyMatch(setting -> !this.config.isVanilla(setting) && this.inactiveReason(setting) == null);
    }

    /** Whether a preset gives the world that is set up now. Which arrangement of the layout was rolled does not matter. */
    private boolean isSameWorld(GenerationConfig preset) {
        return sameWorld(preset.withModOptionsOf(this.config), this.config);
    }

    private static boolean sameWorld(GenerationConfig one, GenerationConfig other) {
        return one.with(WorldgenSetting.LAYOUT_SEED, 0).sameValues(other.with(WorldgenSetting.LAYOUT_SEED, 0));
    }

    /** The name of the preset with these settings, or null. */
    private Component presetName(GenerationConfig config) {
        for (BuiltInPreset preset : BuiltInPreset.values()) {
            if (sameWorld(preset.config().withModOptionsOf(config), config)) return Component.translatable(preset.translationKey());
        }
        for (Map.Entry<String, GenerationConfig> entry : this.saved.entrySet()) {
            if (sameWorld(entry.getValue().withModOptionsOf(config), config)) return Component.literal(entry.getKey());
        }
        return null;
    }

    private Component nameOf(GenerationConfig config) {
        Component name = this.presetName(config);
        return Component.translatable("betterworldgen.for_new_world", name == null ? MY_MIX : name);
    }

    public GenerationConfig getConfig() {
        return this.config;
    }

    /** Applies settings and shows them, whatever page is open. */
    public void setConfig(GenerationConfig config) {
        this.updateConfig(config);
        this.fill();
    }

    /** Applies a preset or share code but keeps the choices for other installed mods, which presets are not about. */
    public void applyPreset(GenerationConfig config) {
        this.setConfig(config.withModOptionsOf(this.config));
    }

    private void updateConfig(GenerationConfig config) {
        this.config = config;
        ClientDraftConfigs.set(this.parent, config);
        if (this.presetName(config) == null) this.mix = config;
        this.currentName = this.nameOf(config);
        this.requestPreview();
        this.refresh();
    }

    /** Brings the sliders, value boxes and buttons in line with the settings. */
    private void refresh() {
        for (SettingRow row : this.settingRows) {
            double value = this.config.get(row.setting());
            String text = row.setting().formatEditable(value);
            if (!row.box().isFocused()) {
                if (!text.equals(row.box().getValue())) row.box().setValue(text);
                row.box().setTextColor(TEXT_COLOR);
            }
            row.reset().active = !row.inactive() && !row.setting().isVanilla(value);
        }
        this.resetPage.active = this.search.isBlank() && this.isChanged(this.page);
        this.zoomIn.active = this.preview.canZoomIn();
        this.zoomOut.active = this.preview.canZoomOut();
        this.reroll.active = this.config.hasPlan();
        Component tooltip = Component.translatable(!this.config.hasPlan() ? "betterworldgen.reroll.natural"
            : this.config.isDesigned() ? "betterworldgen.reroll.tooltip" : "betterworldgen.reroll_ranges.tooltip");
        if (!tooltip.equals(this.rerollTooltip)) {
            this.rerollTooltip = tooltip;
            this.reroll.setTooltip(Tooltip.create(tooltip));
        }
    }

    private void onValueTyped(SettingRow row, String text) {
        if (!row.box().isFocused()) return;
        double value = row.setting().parseEditable(text);
        boolean valid = !Double.isNaN(value);
        row.box().setTextColor(valid ? TEXT_COLOR : 0xFFFF6060);
        if (valid && value != this.config.get(row.setting())) {
            this.updateConfig(this.config.with(row.setting(), value));
            row.slider().syncFromConfig();
        }
    }

    private void resetPage() {
        GenerationConfig reset = this.config;
        for (WorldgenSetting setting : this.page.category.settings()) reset = reset.with(setting, setting.vanilla());
        this.setConfig(reset);
    }

    private void rerollLayout() {
        double current = this.config.get(WorldgenSetting.LAYOUT_SEED);
        double next = current;
        RandomSource random = RandomSource.create();
        while (next == current) next = random.nextInt((int) WorldgenSetting.LAYOUT_SEED.max() + 1);
        this.setConfig(this.config.with(WorldgenSetting.LAYOUT_SEED, next));
    }

    /** Randomizes the designer options of a designed world, or the noise settings of a Natural one; the rest stays. */
    private void randomize() {
        RandomSource random = RandomSource.create();
        boolean designed = this.config.isDesigned();
        GenerationConfig randomized = this.config;
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            if (setting == WorldgenSetting.WORLD_SHAPE || setting.isDesigner() != designed || setting.isModOption()) continue;
            double normalized = 0.08 + random.nextDouble() * 0.84;
            randomized = randomized.with(setting, setting.denormalize(normalized));
        }
        this.setConfig(randomized);
    }

    // ---- Saved presets and share codes ----

    private void reloadSaved() {
        this.saved = PresetRepository.load();
        this.defaultPreset = PresetRepository.loadDefaultName().orElse(null);
        this.askWhenCreating = PresetRepository.asksWhenCreating();
    }

    private interface StorageAction {
        void run() throws IOException;
    }

    /** Changes the stored presets and says how it went. */
    private void store(StorageAction action, Component done) {
        try {
            action.run();
            this.savedStatus = done;
        } catch (IOException exception) {
            BetterWorldGeneration.LOGGER.warn("Could not save the world generation presets", exception);
            this.savedStatus = Component.translatable("betterworldgen.save_failed").withStyle(style -> style.withColor(0xFF7070));
        }
        this.deleting = null;
        this.reloadSaved();
        this.currentName = this.nameOf(this.config);
        this.fill();
    }

    private void savePreset() {
        String name = this.newPresetName.strip();
        if (name.isEmpty()) return;
        this.newPresetName = "";
        this.store(() -> PresetRepository.save(name, this.config), Component.translatable("betterworldgen.saved"));
    }

    private void toggleDefault(String name, boolean isDefault) {
        if (isDefault) this.store(PresetRepository::clearDefault, Component.translatable("betterworldgen.default_cleared"));
        else this.store(() -> PresetRepository.setDefault(name), Component.translatable("betterworldgen.default_set", name));
    }

    /** Asks once more before deleting: the first press only marks the preset. */
    private void deletePreset(String name) {
        if (!name.equals(this.deleting)) {
            this.deleting = name;
            this.fill();
            return;
        }
        this.store(() -> PresetRepository.delete(name),
            Component.translatable(name.equals(this.defaultPreset) ? "betterworldgen.deleted_default" : "betterworldgen.deleted"));
    }

    private void toggleAsk() {
        boolean ask = !this.askWhenCreating;
        this.store(() -> PresetRepository.setAsksWhenCreating(ask), Component.empty());
    }

    private void copyCode() {
        Minecraft.getInstance().keyboardHandler.setClipboard(ShareCode.encode(this.config));
        this.savedStatus = Component.translatable("betterworldgen.code_copied");
        this.fill();
    }

    private void pasteCode() {
        GenerationConfig pasted = ShareCode.decode(Minecraft.getInstance().keyboardHandler.getClipboard()).orElse(null);
        this.savedStatus = pasted != null ? Component.translatable("betterworldgen.code_pasted")
            : Component.translatable("betterworldgen.code_invalid").withStyle(style -> style.withColor(0xFF7070));
        if (pasted != null) this.applyPreset(pasted);
        else this.fill();
    }

    // ---- Preview ----

    private void requestPreview() {
        double span = WorldPreview.span(this.config);
        if (span != this.fittedSpan) {
            // Zoom so the whole designed area (or a few endless continents) fits the map.
            this.fittedSpan = span;
            this.preview.fit(span);
        }
        var context = this.parent.getUiState().getSettings();
        this.presetMaps.use(context, context.options().seed());
        this.preview.request(context, context.options().seed(), this.config);
    }

    void zoomPreview(int direction) {
        this.preview.zoom(direction);
        this.requestPreview();
        this.refresh();
    }

    /** 1 once the preview finished (or cannot be shown); used by the client self-test. */
    float previewProgress() {
        if (this.preview.unavailable()) return 1.0F;
        return this.preview.colors() == null ? 0.0F : this.preview.progress();
    }

    /** Whether the small maps of all presets shown so far are finished; used by the client self-test. */
    boolean presetMapsComplete() {
        return this.presetMaps.complete();
    }

    /** Milliseconds the last finished preview took; used by the client self-test. */
    long lastPreviewMillis() {
        return this.preview.lastDurationNanos() / 1_000_000L;
    }

    /** Milliseconds until the last preview's coarse first pass was shown; used by the client self-test. */
    long lastCoarsePreviewMillis() {
        return this.preview.lastCoarseNanos() / 1_000_000L;
    }

    /** Turns to a settings page, or to the ready-made presets for null; used by the client self-test. */
    void selectCategory(WorldgenSetting.Category category) {
        for (Page one : Page.values()) {
            if (one.category == category) {
                this.turnTo(one);
                return;
            }
        }
    }

    /** Searches, or shows the saved presets for an empty text; used by the client self-test. */
    void showSearch(String text) {
        this.search = text;
        if (text.isEmpty()) this.page = Page.SAVED;
        this.rebuildWidgets();
    }

    /** Scrolls the cards; used by the client self-test. */
    void scrollCards(int scroll) {
        this.cards.scrollTo(scroll);
    }

    // ---- Input and closing ----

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

    /** Zooms the preview or scrolls the cards under the mouse; false if neither is there. */
    private boolean scrolled(double mouseX, double mouseY, double scrollY) {
        if (scrollY == 0 || mouseY < HEADER || mouseY >= this.height - FOOTER) return false;
        if (mouseX >= this.mapX && mouseX < this.mapX + this.mapSize && mouseY >= this.mapY && mouseY < this.mapY + this.mapSize) {
            if (scrollY > 0 ? this.preview.canZoomIn() : this.preview.canZoomOut()) this.zoomPreview(scrollY > 0 ? -1 : 1);
            return true;
        }
        if (mouseX < this.cards.x || mouseX >= this.cards.x + this.cards.width || this.cards.maxScroll() == 0) return false;
        this.cards.scrollTo(this.cards.scroll() - (int) Math.round(scrollY * 30));
        return true;
    }

    /** The choices are kept: they belong to the Create World screen until a world is created with them. */
    @Override
    public void onClose() {
        this.preview.cancel();
        this.presetMaps.cancel();
        BaseScreen.show(this.parent);
    }

    /** Frees the preview and icon textures; they are rebuilt when the screen is shown again. */
    @Override
    public void removed() {
        super.removed();
        this.mapTexture.close();
        this.mapColors = null;
        TileAtlas.release();
    }

    // ---- Rendering ----

    @Override
    protected void renderBackdrop(Canvas canvas) {
        int bottom = this.height - FOOTER;
        canvas.fill(0, 0, this.width, this.height, 0x60000000);
        canvas.fill(0, HEADER - 2, this.width, HEADER - 1, 0x40FFFFFF);
        canvas.fill(0, HEADER - 1, this.width, HEADER, 0xC0000000);
        canvas.fill(0, bottom, this.width, bottom + 1, 0xC0000000);
        canvas.fill(0, bottom + 1, this.width, bottom + 2, 0x40FFFFFF);
        canvas.fill(0, HEADER, this.sideWidth, bottom, 0x40000000);
        canvas.fill(this.sideWidth, HEADER, this.sideWidth + 1, bottom, 0x30FFFFFF);
    }

    @Override
    protected void renderContents(Canvas canvas) {
        TileAtlas.nextFrame();
        canvas.pageIcon(WorldgenIcons.page(WorldgenIcons.Page.LAYOUT), 5, 4);
        canvas.text(this.title, 30, 5, Style.WHITE);
        canvas.text(this.currentName, 30, 16, Style.SOFT);

        GuiEventListener focused = this.getFocused();
        if (focused != this.lastFocused) {
            this.lastFocused = focused;
            if (focused != null && Minecraft.getInstance().getLastInputType().isKeyboard()) this.cards.reveal(focused);
            // A value box that was left shows the value that was understood.
            this.refresh();
        }
        this.cards.render(canvas);
        this.renderPreview(canvas);
        for (Decoration decoration : this.decorations) decoration.draw(canvas);
    }

    private void renderPreview(Canvas canvas) {
        this.preview.tick();
        int left = this.mapX;
        int top = this.mapY;
        int size = this.mapSize;
        int cells = WorldPreview.PIXELS;
        if (this.mapCaption) canvas.centeredText(Component.translatable("betterworldgen.preview"), left + size / 2, top - 12, Style.WHITE);
        canvas.fill(left - 2, top - 2, left + size + 2, top + size + 2, 0xFF10141A);
        canvas.outline(left - 1, top - 1, left + size + 1, top + size + 1, 0xFF465464);
        canvas.fill(left, top, left + size, top + size, 0xFF202020);
        int[] colors = this.preview.colors();
        if (this.preview.unavailable()) {
            List<FormattedCharSequence> lines = this.font.split(Component.translatable("betterworldgen.preview.unavailable"), size - 6);
            for (int i = 0; i < lines.size(); i++) {
                canvas.centeredText(lines.get(i), left + size / 2, top + size / 2 - lines.size() * 5 + i * 10, Style.SOFT);
            }
        } else if (colors != null) {
            if (colors != this.mapColors) {
                for (int i = 0; i < colors.length; i++) this.mapTexture.set(i % cells, i / cells, colors[i]);
                this.mapColors = colors;
            }
            canvas.texture(this.mapTexture, left, top, left + size, top + size, 0, 0, cells, cells);
            // Outline of the designed area, then the spawn marker at the world origin.
            int center = size / 2;
            if (this.config.isDesigned() && this.config.worldShape() != WorldgenSetting.SHAPE_ENDLESS) {
                double pixelsPerBlock = (double) size / WorldPreview.SIZE / this.preview.blocksPerPixel();
                int half = (int) Math.round(this.config.get(WorldgenSetting.WORLD_SIZE) / 2.0 * pixelsPerBlock);
                if (half < center) canvas.outline(left + center - half, top + center - half, left + center + half, top + center + half, 0x80FFFFFF);
            }
            int arm = size >= 120 ? 4 : 3;
            int middleX = left + center;
            int middleY = top + center;
            canvas.fill(middleX - arm - 1, middleY - 1, middleX + arm + 2, middleY + 2, 0xC0000000);
            canvas.fill(middleX - 1, middleY - arm - 1, middleX + 2, middleY + arm + 2, 0xC0000000);
            canvas.fill(middleX - arm, middleY, middleX + arm + 1, middleY + 1, 0xFFFF4A3D);
            canvas.fill(middleX, middleY - arm, middleX + 1, middleY + arm + 1, 0xFFFF4A3D);
        }
        // Scale between the zoom buttons; just the numbers when the sentence does not fit.
        int span = this.preview.blocksPerPixel() * WorldPreview.SIZE;
        if (span != this.scaleSpan || size != this.scaleWidth) {
            this.scaleSpan = span;
            this.scaleWidth = size;
            this.scaleText = Component.translatable("betterworldgen.preview.scale", span, span);
            if (this.font.width(this.scaleText) > size + 4 - 44) this.scaleText = Component.literal(span + "×" + span);
            if (this.font.width(this.scaleText) > size + 4 - 44) this.scaleText = Component.literal(Integer.toString(span));
        }
        canvas.centeredText(this.scaleText, left + size / 2, top + size + 10, Style.SOFT);
    }
}
