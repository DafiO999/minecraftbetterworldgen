package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

final class WorldgenSlider extends AbstractSliderButton {
    private final WorldgenSetting setting;
    private final Supplier<GenerationConfig> configSupplier;
    private final Consumer<GenerationConfig> configConsumer;

    WorldgenSlider(int x, int y, int width, WorldgenSetting setting, Supplier<GenerationConfig> configSupplier,
        Consumer<GenerationConfig> configConsumer) {
        super(x, y, width, 20, Component.empty(), setting.normalize(configSupplier.get().get(setting)));
        this.setting = setting;
        this.configSupplier = configSupplier;
        this.configConsumer = configConsumer;
        this.updateMessage();
    }

    /** Moves the slider to the value currently in the config, e.g. after the value was typed in. */
    void syncFromConfig() {
        this.value = this.setting.normalize(this.configSupplier.get().get(this.setting));
        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        if (this.setting == null) return;
        double current = this.setting.denormalize(this.value);
        this.setMessage(this.setting.isVanilla(current) && !this.setting.isDesigner()
            ? Component.translatable("betterworldgen.value.vanilla")
            : this.setting.format() == WorldgenSetting.Format.BLOCKS
                ? Component.translatable("betterworldgen.value.blocks", Math.round(current))
                : Component.literal(this.setting.formatDisplay(current)));
    }

    /** The card around the slider names the setting; the narrator needs to hear it here. */
    @Override
    protected MutableComponent createNarrationMessage() {
        return Component.translatable("gui.narrate.slider",
            Component.translatable(this.setting.translationKey()).append(": ").append(this.getMessage()));
    }

    @Override
    protected void applyValue() {
        this.configConsumer.accept(this.configSupplier.get().with(this.setting, this.setting.denormalize(this.value)));
    }
}
