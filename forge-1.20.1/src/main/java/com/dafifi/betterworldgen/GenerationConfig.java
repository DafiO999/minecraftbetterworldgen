package com.dafifi.betterworldgen;

import com.mojang.serialization.OptionalDynamic;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

public record GenerationConfig(
    double oceanAmount,
    double continentSize,
    double oceanDepth,
    double mountainAmount,
    double mountainHeight,
    double mountainSize,
    double terrainRoughness,
    double temperature,
    double humidity,
    double climateRegionSize
) {
    public static final int DATA_VERSION = 1;
    public static final GenerationConfig VANILLA = new GenerationConfig(1, 1, 1, 1, 1, 1, 1, 0, 0, 1);

    public GenerationConfig {
        oceanAmount = WorldgenSetting.OCEAN_AMOUNT.clamp(oceanAmount);
        continentSize = WorldgenSetting.CONTINENT_SIZE.clamp(continentSize);
        oceanDepth = WorldgenSetting.OCEAN_DEPTH.clamp(oceanDepth);
        mountainAmount = WorldgenSetting.MOUNTAIN_AMOUNT.clamp(mountainAmount);
        mountainHeight = WorldgenSetting.MOUNTAIN_HEIGHT.clamp(mountainHeight);
        mountainSize = WorldgenSetting.MOUNTAIN_SIZE.clamp(mountainSize);
        terrainRoughness = WorldgenSetting.TERRAIN_ROUGHNESS.clamp(terrainRoughness);
        temperature = WorldgenSetting.TEMPERATURE.clamp(temperature);
        humidity = WorldgenSetting.HUMIDITY.clamp(humidity);
        climateRegionSize = WorldgenSetting.CLIMATE_REGION_SIZE.clamp(climateRegionSize);
    }

    public double get(WorldgenSetting setting) {
        return switch (setting) {
            case OCEAN_AMOUNT -> this.oceanAmount;
            case CONTINENT_SIZE -> this.continentSize;
            case OCEAN_DEPTH -> this.oceanDepth;
            case MOUNTAIN_AMOUNT -> this.mountainAmount;
            case MOUNTAIN_HEIGHT -> this.mountainHeight;
            case MOUNTAIN_SIZE -> this.mountainSize;
            case TERRAIN_ROUGHNESS -> this.terrainRoughness;
            case TEMPERATURE -> this.temperature;
            case HUMIDITY -> this.humidity;
            case CLIMATE_REGION_SIZE -> this.climateRegionSize;
        };
    }

    public GenerationConfig with(WorldgenSetting setting, double value) {
        double v = setting.clamp(value);
        return switch (setting) {
            case OCEAN_AMOUNT -> new GenerationConfig(v, continentSize, oceanDepth, mountainAmount, mountainHeight, mountainSize, terrainRoughness, temperature, humidity, climateRegionSize);
            case CONTINENT_SIZE -> new GenerationConfig(oceanAmount, v, oceanDepth, mountainAmount, mountainHeight, mountainSize, terrainRoughness, temperature, humidity, climateRegionSize);
            case OCEAN_DEPTH -> new GenerationConfig(oceanAmount, continentSize, v, mountainAmount, mountainHeight, mountainSize, terrainRoughness, temperature, humidity, climateRegionSize);
            case MOUNTAIN_AMOUNT -> new GenerationConfig(oceanAmount, continentSize, oceanDepth, v, mountainHeight, mountainSize, terrainRoughness, temperature, humidity, climateRegionSize);
            case MOUNTAIN_HEIGHT -> new GenerationConfig(oceanAmount, continentSize, oceanDepth, mountainAmount, v, mountainSize, terrainRoughness, temperature, humidity, climateRegionSize);
            case MOUNTAIN_SIZE -> new GenerationConfig(oceanAmount, continentSize, oceanDepth, mountainAmount, mountainHeight, v, terrainRoughness, temperature, humidity, climateRegionSize);
            case TERRAIN_ROUGHNESS -> new GenerationConfig(oceanAmount, continentSize, oceanDepth, mountainAmount, mountainHeight, mountainSize, v, temperature, humidity, climateRegionSize);
            case TEMPERATURE -> new GenerationConfig(oceanAmount, continentSize, oceanDepth, mountainAmount, mountainHeight, mountainSize, terrainRoughness, v, humidity, climateRegionSize);
            case HUMIDITY -> new GenerationConfig(oceanAmount, continentSize, oceanDepth, mountainAmount, mountainHeight, mountainSize, terrainRoughness, temperature, v, climateRegionSize);
            case CLIMATE_REGION_SIZE -> new GenerationConfig(oceanAmount, continentSize, oceanDepth, mountainAmount, mountainHeight, mountainSize, terrainRoughness, temperature, humidity, v);
        };
    }

    public boolean isVanilla() {
        for (WorldgenSetting setting : WorldgenSetting.values()) {
            if (Math.abs(this.get(setting) - setting.vanilla()) > 0.0001) return false;
        }
        return true;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Version", DATA_VERSION);
        for (WorldgenSetting setting : WorldgenSetting.values()) {
            tag.putDouble(setting.id(), this.get(setting));
        }
        return tag;
    }

    public static GenerationConfig fromTag(CompoundTag tag) {
        GenerationConfig config = VANILLA;
        for (WorldgenSetting setting : WorldgenSetting.values()) {
            if (tag.contains(setting.id())) config = config.with(setting, tag.getDouble(setting.id()));
        }
        return config;
    }

    public static <T> GenerationConfig fromDynamic(OptionalDynamic<T> dynamic) {
        GenerationConfig config = VANILLA;
        for (WorldgenSetting setting : WorldgenSetting.values()) {
            config = config.with(setting, dynamic.get(setting.id()).asDouble(setting.vanilla()));
        }
        return config;
    }

    public String summary() {
        return String.format(Locale.ROOT, "ocean %.0f%%, continents %.0f%%, mountains %.0f%%, temp %+.2f, humidity %+.2f",
            this.oceanAmount * 100, this.continentSize * 100, this.mountainAmount * 100, this.temperature, this.humidity);
    }
}
