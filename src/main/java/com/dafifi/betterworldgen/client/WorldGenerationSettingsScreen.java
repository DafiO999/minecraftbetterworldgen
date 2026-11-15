package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BuiltInPreset;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

public final class WorldGenerationSettingsScreen extends BaseScreen {
    private static final int PREVIEW_PIXEL = 2;
    private static final int PREVIEW_SIZE = WorldPreview.SIZE * PREVIEW_PIXEL;
    private static final int WIDE_LAYOUT_WIDTH = 620;
    private static final int SLIDER_LEFT_OFFSET = 254;
    private static final int ROW_WIDTH = 322;
    private static final int VALUE_BOX_WIDTH = 54;
    private static final int PREVIEW_LEFT_OFFSET = 124;
    private static final int CONTENT_TOP = 62;

    private final CreateWorldScreen parent;
    private final WorldPreview preview = new WorldPreview();
    private final List<Row> rows = new ArrayList<>();
    private WorldgenSetting.Category category = WorldgenSetting.Category.LAND_WATER;
    private GenerationConfig config;
    private BuiltInPreset selectedPreset = BuiltInPreset.VANILLA;
    private PresetRepository.NamedPreset defaultPreset;

    private record Row(WorldgenSetting setting, WorldgenSlider slider, EditBox box) {}

    public WorldGenerationSettingsScreen(CreateWorldScreen parent) {
        super(Component.translatable("betterworldgen.title"));
        this.parent = parent;
        this.config = ClientDraftConfigs.get(parent);
    }

    @Override
    protected void init() {
        this.rows.clear();
        this.defaultPreset = PresetRepository.loadDefault().orElse(null);
        int categoryWidth = Math.min(130, (this.width - 40) / 3);
        int categoryStart = this.width / 2 - categoryWidth * 3 / 2;
        WorldgenSetting.Category[] categories = WorldgenSetting.Category.values();
        for (int i = 0; i < categories.length; i++) {
            WorldgenSetting.Category value = categories[i];
            Button button = Button.builder(Component.translatable(value.translationKey()), ignored -> {
                this.category = value;
                this.rebuildWidgets();
            }).bounds(categoryStart + i * categoryWidth, 34, categoryWidth - 2, 20).build();
            button.active = value != this.category;
            this.addRenderableWidget(button);
        }

        boolean wide = this.width >= WIDE_LAYOUT_WIDTH;
        int rowWidth = wide ? ROW_WIDTH : Math.min(420, this.width - 40);
        int rowX = wide ? this.width / 2 - SLIDER_LEFT_OFFSET : this.width / 2 - rowWidth / 2;
        int sliderWidth = rowWidth - VALUE_BOX_WIDTH - 6;
        List<WorldgenSetting> settings = this.category.settings();
        int spacing = this.rowSpacing(settings.size());
        int y = this.contentCenterY() - (20 + (settings.size() - 1) * spacing) / 2;
        for (WorldgenSetting setting : settings) {
            WorldgenSlider slider = new WorldgenSlider(rowX, y, sliderWidth, setting, () -> this.config, this::onSliderChanged);
            EditBox box = new EditBox(this.font, rowX + sliderWidth + 7, y + 1, VALUE_BOX_WIDTH - 2, 18,
                Component.translatable(setting.translationKey()));
            box.setMaxLength(6);
            //#if MC < 26.2
            box.setFilter(text -> text.matches("[-+0-9.,%]*"));
            //#endif
            box.setValue(setting.formatEditable(this.config.get(setting)));
            box.setTooltip(Tooltip.create(Component.translatable(setting.format() == WorldgenSetting.Format.PERCENT
                ? "betterworldgen.value_box.percent" : "betterworldgen.value_box.bias",
                setting.formatEditable(setting.min()), setting.formatEditable(setting.max()))));
            Row row = new Row(setting, slider, box);
            box.setResponder(text -> this.onValueTyped(row, text));
            this.rows.add(row);
            this.addRenderableWidget(slider);
            this.addRenderableWidget(box);
            y += spacing;
        }

        if (wide) {
            int left = this.width / 2 + PREVIEW_LEFT_OFFSET;
            int below = this.previewTop() + PREVIEW_SIZE + 4;
            Button zoomOut = Button.builder(Component.literal("-"), ignored -> this.zoomPreview(1))
                .bounds(left, below, 20, 20).tooltip(Tooltip.create(Component.translatable("betterworldgen.preview.zoom_out"))).build();
            zoomOut.active = this.preview.canZoomOut();
            this.addRenderableWidget(zoomOut);
            Button zoomIn = Button.builder(Component.literal("+"), ignored -> this.zoomPreview(-1))
                .bounds(left + PREVIEW_SIZE - 20, below, 20, 20).tooltip(Tooltip.create(Component.translatable("betterworldgen.preview.zoom_in"))).build();
            zoomIn.active = this.preview.canZoomIn();
            this.addRenderableWidget(zoomIn);
            if (this.preview.colors() == null) this.requestPreview();
        }

        int bottom = this.height - 26;
        int actionWidth = Math.min(112, (this.width - 30) / 5);
        int actionStart = this.width / 2 - actionWidth * 5 / 2;
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, ignored -> this.onClose())
            .bounds(actionStart, bottom, actionWidth - 2, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("betterworldgen.reset"), ignored -> this.setConfig(GenerationConfig.VANILLA))
            .bounds(actionStart + actionWidth, bottom, actionWidth - 2, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("betterworldgen.randomize"), ignored -> this.randomize())
            .bounds(actionStart + actionWidth * 2, bottom, actionWidth - 2, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("betterworldgen.saved_presets"), ignored ->
            BaseScreen.show(new PresetLibraryScreen(this)))
            .bounds(actionStart + actionWidth * 3, bottom, actionWidth - 2, 20).build());
        // A plain button rather than CycleButton, whose builder changed in 1.21.11: one compiled jar fits all 1.21.x.
        this.addRenderableWidget(Button.builder(Component.translatable("betterworldgen.built_in")
                .append(": ").append(Component.translatable(this.selectedPreset.translationKey())), ignored -> {
                    BuiltInPreset[] presets = BuiltInPreset.values();
                    this.selectedPreset = presets[(this.selectedPreset.ordinal() + 1) % presets.length];
                    this.setConfig(this.selectedPreset.config());
                })
            .bounds(actionStart + actionWidth * 4, bottom, actionWidth - 2, 20)
            .tooltip(Tooltip.create(Component.translatable("betterworldgen.built_in.tooltip")))
            .build());
    }

    private int rowSpacing(int rows) {
        if (rows <= 1) return 0;
        int available = this.height - 48 - CONTENT_TOP - 20;
        return Math.max(22, Math.min(32, available / (rows - 1)));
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

    private void onSliderChanged(GenerationConfig config) {
        this.updateConfig(config);
        for (Row row : this.rows) {
            if (!row.box().isFocused()) row.box().setValue(row.setting().formatEditable(config.get(row.setting())));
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
        if (this.width < WIDE_LAYOUT_WIDTH) return;
        this.preview.request(this.parent.getUiState().getSettings(), this.parent.getUiState().getSettings().options().seed(), this.config);
    }

    private void zoomPreview(int direction) {
        this.preview.zoom(direction);
        this.requestPreview();
        this.rebuildWidgets();
    }

    private void randomize() {
        RandomSource random = RandomSource.create();
        GenerationConfig randomized = GenerationConfig.VANILLA;
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            double normalized = 0.08 + random.nextDouble() * 0.84;
            randomized = randomized.with(setting, setting.denormalize(normalized));
        }
        this.setConfig(randomized);
    }

    @Override
    public void onClose() {
        this.preview.cancel();
        ClientDraftConfigs.set(this.parent, this.config);
        BaseScreen.show(this.parent);
    }

    @Override
    protected void renderContents(Canvas canvas) {
        canvas.centeredText(this.title, this.width / 2, 12, 0xFFFFFFFF);
        if (this.width >= WIDE_LAYOUT_WIDTH) this.renderPreview(canvas);
        boolean usingDefaultPreset = this.defaultPreset != null && this.defaultPreset.config().sameValues(this.config);
        Component notice = usingDefaultPreset
            ? Component.translatable("betterworldgen.default_preset_notice", this.defaultPreset.name())
            : this.defaultPreset != null
                ? Component.translatable("betterworldgen.default_preset_overridden_notice", this.defaultPreset.name())
                : this.config.isVanilla()
                    ? Component.translatable("betterworldgen.vanilla_notice")
                    : Component.translatable("betterworldgen.custom_notice");
        canvas.centeredText(notice, this.width / 2, this.height - 39,
            usingDefaultPreset || !this.config.isVanilla() ? 0xFF80E080 : 0xFFA0A0A0);
    }

    private void renderPreview(Canvas canvas) {
        this.preview.tick();
        int left = this.width / 2 + PREVIEW_LEFT_OFFSET;
        int top = this.previewTop();
        canvas.centeredText(Component.translatable("betterworldgen.preview"), left + PREVIEW_SIZE / 2, top - 12, 0xFFFFFFFF);
        canvas.fill(left - 2, top - 2, left + PREVIEW_SIZE + 2, top + PREVIEW_SIZE + 2, 0xFF606060);
        canvas.fill(left, top, left + PREVIEW_SIZE, top + PREVIEW_SIZE, 0xFF202020);
        int[] colors = this.preview.colors();
        if (this.preview.unavailable()) {
            canvas.centeredText(Component.translatable("betterworldgen.preview.unavailable"),
                left + PREVIEW_SIZE / 2, top + PREVIEW_SIZE / 2 - 4, 0xFFA0A0A0);
        } else if (colors != null) {
            for (int z = 0; z < WorldPreview.SIZE; z++) {
                for (int x = 0; x < WorldPreview.SIZE; x++) {
                    int px = left + x * PREVIEW_PIXEL;
                    int pz = top + z * PREVIEW_PIXEL;
                    canvas.fill(px, pz, px + PREVIEW_PIXEL, pz + PREVIEW_PIXEL, colors[z * WorldPreview.SIZE + x]);
                }
            }
            // Spawn area marker at the world origin.
            int center = PREVIEW_SIZE / 2;
            canvas.fill(left + center - 1, top + center - 1, left + center + 1, top + center + 1, 0xFFFF3030);
        }
        float progress = this.preview.progress();
        if (progress < 1.0F && !this.preview.unavailable()) {
            canvas.fill(left, top + PREVIEW_SIZE - 3, left + (int) (PREVIEW_SIZE * progress), top + PREVIEW_SIZE, 0xFF80E080);
        }
        int span = this.preview.blocksPerPixel() * WorldPreview.SIZE;
        canvas.centeredText(Component.translatable("betterworldgen.preview.scale", span, span),
            left + PREVIEW_SIZE / 2, top + PREVIEW_SIZE + 10, 0xFF909090);
    }

    private int previewTop() {
        return Math.max(CONTENT_TOP + 10, this.contentCenterY() - PREVIEW_SIZE / 2 - 12);
    }

    private int contentCenterY() {
        return CONTENT_TOP + (this.height - 48 - CONTENT_TOP) / 2;
    }
}
