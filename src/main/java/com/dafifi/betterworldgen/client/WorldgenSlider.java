package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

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
        this.setTooltip(Tooltip.create(Component.translatable(setting.translationKey() + ".tooltip")));
        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        if (this.setting == null) return;
        double current = this.setting.denormalize(this.value);
        String displayed;
        if (this.setting.format() == WorldgenSetting.Format.PERCENT) {
            displayed = Math.round(current * 100.0) + "%";
        } else {
            displayed = String.format(Locale.ROOT, "%+.2f", current);
        }
        Component value = Math.abs(current - this.setting.vanilla()) < 0.001
            ? Component.translatable("betterworldgen.value.vanilla")
            : Component.literal(displayed);
        this.setMessage(Component.translatable(this.setting.translationKey()).append(": ").append(value));
    }

    @Override
    protected void applyValue() {
        double denormalized = this.setting.denormalize(this.value);
        this.configConsumer.accept(this.configSupplier.get().with(this.setting, denormalized));
    }
}
