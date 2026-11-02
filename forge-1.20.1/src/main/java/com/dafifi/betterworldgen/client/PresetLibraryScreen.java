package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.GenerationConfig;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class PresetLibraryScreen extends Screen {
    private static final int PAGE_SIZE = 5;
    private final WorldGenerationSettingsScreen parent;
    private EditBox nameBox;
    private List<Map.Entry<String, GenerationConfig>> presets = List.of();
    private Optional<String> defaultPresetName = Optional.empty();
    private int page;
    private Component status = Component.empty();

    PresetLibraryScreen(WorldGenerationSettingsScreen parent) {
        super(Component.translatable("betterworldgen.saved_presets"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.presets = new ArrayList<>(PresetRepository.load().entrySet());
        this.defaultPresetName = PresetRepository.loadDefaultName();
        int center = this.width / 2;
        int contentWidth = Math.min(430, this.width - 30);
        int contentStart = center - contentWidth / 2;
        int saveWidth = 75;
        int gap = 5;
        this.nameBox = new EditBox(this.font, contentStart, 42, contentWidth - saveWidth - gap, 20,
            Component.translatable("betterworldgen.preset_name"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setHint(Component.translatable("betterworldgen.preset_name"));
        this.addRenderableWidget(this.nameBox);
        this.addRenderableWidget(Button.builder(Component.translatable("betterworldgen.save"), ignored -> this.save())
            .bounds(contentStart + contentWidth - saveWidth, 42, saveWidth, 20).build());

        int first = this.page * PAGE_SIZE;
        int defaultWidth = 100;
        int deleteWidth = 70;
        int presetWidth = contentWidth - defaultWidth - deleteWidth - gap * 2;
        for (int row = 0; row < PAGE_SIZE && first + row < this.presets.size(); row++) {
            Map.Entry<String, GenerationConfig> entry = this.presets.get(first + row);
            int y = 80 + row * 25;
            this.addRenderableWidget(Button.builder(Component.literal(entry.getKey()), ignored -> {
                this.parent.setConfig(entry.getValue());
                this.minecraft.setScreen(this.parent);
            }).bounds(contentStart, y, presetWidth, 20).build());
            boolean isDefault = this.defaultPresetName.filter(entry.getKey()::equals).isPresent();
            this.addRenderableWidget(Button.builder(Component.translatable(
                isDefault ? "betterworldgen.clear_default" : "betterworldgen.set_default"),
                ignored -> this.toggleDefault(entry.getKey(), isDefault))
                .bounds(contentStart + presetWidth + gap, y, defaultWidth, 20).build());
            this.addRenderableWidget(Button.builder(Component.translatable("betterworldgen.delete"), ignored -> this.delete(entry.getKey()))
                .bounds(contentStart + presetWidth + defaultWidth + gap * 2, y, deleteWidth, 20).build());
        }

        int maxPage = Math.max(0, (this.presets.size() - 1) / PAGE_SIZE);
        Button previous = Button.builder(Component.literal("<"), ignored -> { this.page--; this.rebuildWidgets(); })
            .bounds(contentStart, this.height - 50, 30, 20).build();
        previous.active = this.page > 0;
        this.addRenderableWidget(previous);
        Button next = Button.builder(Component.literal(">"), ignored -> { this.page++; this.rebuildWidgets(); })
            .bounds(contentStart + 35, this.height - 50, 30, 20).build();
        next.active = this.page < maxPage;
        this.addRenderableWidget(next);
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, ignored -> this.onClose())
            .bounds(center - 75, this.height - 27, 150, 20).build());
    }

    private void save() {
        try {
            PresetRepository.save(this.nameBox.getValue(), this.parent.getConfig());
            this.status = Component.translatable("betterworldgen.saved");
            this.rebuildWidgets();
        } catch (IOException exception) {
            this.status = Component.literal(exception.getMessage()).withStyle(ChatFormatting.RED);
        }
    }

    private void delete(String name) {
        try {
            boolean wasDefault = this.defaultPresetName.filter(name::equals).isPresent();
            PresetRepository.delete(name);
            this.status = Component.translatable(wasDefault ? "betterworldgen.deleted_default" : "betterworldgen.deleted");
            this.page = 0;
            this.rebuildWidgets();
        } catch (IOException exception) {
            this.status = Component.literal(exception.getMessage()).withStyle(ChatFormatting.RED);
        }
    }

    private void toggleDefault(String name, boolean isDefault) {
        try {
            if (isDefault) {
                PresetRepository.clearDefault();
                this.status = Component.translatable("betterworldgen.default_cleared");
            } else {
                PresetRepository.setDefault(name);
                this.status = Component.translatable("betterworldgen.default_set", name);
            }
            this.rebuildWidgets();
        } catch (IOException exception) {
            this.status = Component.literal(exception.getMessage()).withStyle(ChatFormatting.RED);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFF);
        Component defaultValue = this.defaultPresetName
            .<Component>map(Component::literal)
            .orElseGet(() -> Component.translatable("betterworldgen.value.vanilla"));
        graphics.drawCenteredString(this.font, Component.translatable("betterworldgen.default_for_new_worlds", defaultValue),
            this.width / 2, 66, 0xA0A0A0);
        graphics.drawCenteredString(this.font, this.status, this.width / 2, this.height - 62, 0xA0A0A0);
    }
}
