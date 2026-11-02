package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BuiltInPreset;
import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.GenerationSampler;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

public final class WorldGenerationSettingsScreen extends Screen {
    private static final int PREVIEW_SAMPLES = 36;
    private static final int WIDE_SLIDER_WIDTH = 322;
    private static final int WIDE_SLIDER_LEFT_OFFSET = 254;
    private static final int PREVIEW_LEFT_OFFSET = 124;
    private static final int SLIDER_HEIGHT = 20;
    private static final int SLIDER_SPACING = 34;
    private static final int CONTENT_CENTER_Y_OFFSET = -8;
    private final CreateWorldScreen parent;
    private WorldgenSetting.Category category = WorldgenSetting.Category.LAND_WATER;
    private GenerationConfig config;
    private BuiltInPreset selectedPreset = BuiltInPreset.VANILLA;
    private PresetRepository.NamedPreset defaultPreset;
    private int[] previewColors;

    public WorldGenerationSettingsScreen(CreateWorldScreen parent) {
        super(Component.translatable("betterworldgen.title"));
        this.parent = parent;
        this.config = ClientDraftConfigs.get(parent);
    }

    @Override
    protected void init() {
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

        boolean showPreview = this.width >= 620;
        int sliderWidth = showPreview ? WIDE_SLIDER_WIDTH : Math.min(420, this.width - 40);
        int sliderX = showPreview ? this.width / 2 - WIDE_SLIDER_LEFT_OFFSET : this.width / 2 - sliderWidth / 2;
        var settings = this.category.settings();
        int sliderBlockHeight = SLIDER_HEIGHT + (settings.size() - 1) * SLIDER_SPACING;
        int y = this.contentCenterY() - sliderBlockHeight / 2;
        for (WorldgenSetting setting : settings) {
            this.addRenderableWidget(new WorldgenSlider(sliderX, y, sliderWidth, setting, () -> this.config, this::updateConfig));
            y += SLIDER_SPACING;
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
            this.minecraft.setScreen(new PresetLibraryScreen(this)))
            .bounds(actionStart + actionWidth * 3, bottom, actionWidth - 2, 20).build());

        this.addRenderableWidget(CycleButton.<BuiltInPreset>builder(preset -> Component.translatable(preset.translationKey()))
            .withValues(Arrays.asList(BuiltInPreset.values()))
            .withInitialValue(this.selectedPreset)
            .create(actionStart + actionWidth * 4, bottom, actionWidth - 2, 20,
                Component.translatable("betterworldgen.built_in"), (button, preset) -> {
                    this.selectedPreset = preset;
                    this.setConfig(preset.config());
                }));
    }

    public GenerationConfig getConfig() {
        return this.config;
    }

    public void setConfig(GenerationConfig config) {
        this.updateConfig(config);
        this.rebuildWidgets();
    }

    private void updateConfig(GenerationConfig config) {
        this.config = config;
        this.previewColors = null;
        ClientDraftConfigs.set(this.parent, config);
    }

    private void randomize() {
        RandomSource random = RandomSource.create();
        GenerationConfig randomized = GenerationConfig.VANILLA;
        for (WorldgenSetting setting : WorldgenSetting.values()) {
            double normalized = 0.08 + random.nextDouble() * 0.84;
            randomized = randomized.with(setting, setting.denormalize(normalized));
        }
        this.setConfig(randomized);
    }

    @Override
    public void onClose() {
        ClientDraftConfigs.set(this.parent, this.config);
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        if (this.width >= 620) this.renderPreview(graphics);
        boolean usingDefaultPreset = this.defaultPreset != null && this.defaultPreset.config().equals(this.config);
        Component notice = usingDefaultPreset
            ? Component.translatable("betterworldgen.default_preset_notice", this.defaultPreset.name())
            : this.defaultPreset != null
                ? Component.translatable("betterworldgen.default_preset_overridden_notice", this.defaultPreset.name())
                : this.config.isVanilla()
                    ? Component.translatable("betterworldgen.vanilla_notice")
                    : Component.translatable("betterworldgen.custom_notice");
        graphics.drawCenteredString(this.font, notice, this.width / 2, this.height - 39,
            usingDefaultPreset || !this.config.isVanilla() ? 0x80E080 : 0xA0A0A0);
    }

    private void renderPreview(GuiGraphics graphics) {
        int pixel = 4;
        int size = PREVIEW_SAMPLES * pixel;
        int left = this.width / 2 + PREVIEW_LEFT_OFFSET;
        int top = this.contentCenterY() - size / 2;
        graphics.drawCenteredString(this.font, Component.translatable("betterworldgen.preview"), left + size / 2, top - 14, 0xFFFFFF);
        graphics.fill(left - 2, top - 2, left + size + 2, top + size + 2, 0xFF606060);
        if (this.previewColors == null) this.buildPreview();
        for (int z = 0; z < PREVIEW_SAMPLES; z++) {
            for (int x = 0; x < PREVIEW_SAMPLES; x++) {
                int color = this.previewColors[z * PREVIEW_SAMPLES + x];
                graphics.fill(left + x * pixel, top + z * pixel, left + (x + 1) * pixel, top + (z + 1) * pixel, color);
            }
        }
        graphics.drawCenteredString(this.font, Component.translatable("betterworldgen.preview_hint"), left + size / 2, top + size + 7, 0x909090);
    }

    private int contentCenterY() {
        return this.height / 2 + CONTENT_CENTER_Y_OFFSET;
    }

    private void buildPreview() {
        this.previewColors = new int[PREVIEW_SAMPLES * PREVIEW_SAMPLES];
        long seed = this.parent.getUiState().getSettings().options().seed();
        for (int z = 0; z < PREVIEW_SAMPLES; z++) {
            for (int x = 0; x < PREVIEW_SAMPLES; x++) {
                GenerationSampler.PreviewPoint point = GenerationSampler.preview(seed, x - PREVIEW_SAMPLES / 2.0, z - PREVIEW_SAMPLES / 2.0, this.config);
                this.previewColors[z * PREVIEW_SAMPLES + x] = previewColor(point);
            }
        }
    }

    private static int previewColor(GenerationSampler.PreviewPoint point) {
        if (point.height() < 63.0) {
            int blue = (int)Math.max(85, Math.min(185, 165 + (point.height() - 63.0) * 2.0));
            return 0xFF000000 | (25 << 16) | (75 << 8) | blue;
        }
        if (point.height() > 155.0) return 0xFFF2F4F5;
        if (point.height() > 115.0) return 0xFF7F7C77;
        if (point.temperature() > 0.6 && point.humidity() < -0.15) return 0xFFD9C276;
        if (point.temperature() < -0.55) return 0xFFB7D5D7;
        if (point.humidity() > 0.5) return 0xFF2F7F47;
        if (point.humidity() < -0.45) return 0xFF9BA14B;
        return 0xFF5D9B50;
    }
}
