package com.dafifi.betterworldgen;

public enum BuiltInPreset {
    VANILLA("vanilla", GenerationConfig.VANILLA),
    SUPERCONTINENT("supercontinent", GenerationConfig.VANILLA
        .with(WorldgenSetting.OCEAN_AMOUNT, 0.35).with(WorldgenSetting.CONTINENT_SIZE, 2.5)),
    ARCHIPELAGO("archipelago", GenerationConfig.VANILLA
        .with(WorldgenSetting.OCEAN_AMOUNT, 1.65).with(WorldgenSetting.CONTINENT_SIZE, 0.45).with(WorldgenSetting.OCEAN_DEPTH, 1.2)),
    ALPINE("alpine", GenerationConfig.VANILLA
        .with(WorldgenSetting.MOUNTAIN_AMOUNT, 1.65).with(WorldgenSetting.MOUNTAIN_HEIGHT, 1.7).with(WorldgenSetting.MOUNTAIN_SIZE, 1.5).with(WorldgenSetting.TERRAIN_ROUGHNESS, 1.35)),
    GREAT_RANGES("great_ranges", GenerationConfig.VANILLA
        .with(WorldgenSetting.MOUNTAIN_AMOUNT, 0.55).with(WorldgenSetting.MOUNTAIN_HEIGHT, 1.9).with(WorldgenSetting.MOUNTAIN_SIZE, 2.6)),
    FLATLANDS("flatlands", GenerationConfig.VANILLA
        .with(WorldgenSetting.MOUNTAIN_AMOUNT, 0.0).with(WorldgenSetting.MOUNTAIN_HEIGHT, 0.4).with(WorldgenSetting.TERRAIN_ROUGHNESS, 0.15)),
    DESERT_WORLD("desert_world", GenerationConfig.VANILLA
        .with(WorldgenSetting.TEMPERATURE, 0.8).with(WorldgenSetting.HUMIDITY, -0.85).with(WorldgenSetting.CLIMATE_REGION_SIZE, 1.5)),
    FROZEN_WORLD("frozen_world", GenerationConfig.VANILLA
        .with(WorldgenSetting.TEMPERATURE, -0.9).with(WorldgenSetting.CLIMATE_REGION_SIZE, 1.6)),
    LUSH_WORLD("lush_world", GenerationConfig.VANILLA
        .with(WorldgenSetting.HUMIDITY, 0.85).with(WorldgenSetting.TEMPERATURE, 0.15).with(WorldgenSetting.CLIMATE_REGION_SIZE, 1.4)),
    RIVERLANDS("riverlands", GenerationConfig.VANILLA
        .with(WorldgenSetting.RIVER_FREQUENCY, 1.8).with(WorldgenSetting.RIVER_WIDTH, 2.2).with(WorldgenSetting.BEACH_WIDTH, 1.5)
        .with(WorldgenSetting.EROSION, 0.25)),
    HIGHLANDS("highlands", GenerationConfig.VANILLA
        .with(WorldgenSetting.EROSION, -0.6).with(WorldgenSetting.PEAKS, 1.6).with(WorldgenSetting.OCEAN_AMOUNT, 0.7)
        .with(WorldgenSetting.TERRAIN_ROUGHNESS, 1.2));

    private final String id;
    private final GenerationConfig config;

    BuiltInPreset(String id, GenerationConfig config) {
        this.id = id;
        this.config = config;
    }

    public String id() { return this.id; }
    public String translationKey() { return "betterworldgen.preset." + this.id; }
    public GenerationConfig config() { return this.config; }
}
