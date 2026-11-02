package com.dafifi.betterworldgen;

import java.util.List;

public enum WorldgenSetting {
    OCEAN_AMOUNT("ocean_amount", Category.LAND_WATER, 0.0, 2.0, 1.0, Format.PERCENT),
    CONTINENT_SIZE("continent_size", Category.LAND_WATER, 0.25, 3.0, 1.0, Format.PERCENT),
    OCEAN_DEPTH("ocean_depth", Category.LAND_WATER, 0.25, 2.0, 1.0, Format.PERCENT),
    MOUNTAIN_AMOUNT("mountain_amount", Category.TERRAIN, 0.0, 2.0, 1.0, Format.PERCENT),
    MOUNTAIN_HEIGHT("mountain_height", Category.TERRAIN, 0.25, 2.0, 1.0, Format.PERCENT),
    MOUNTAIN_SIZE("mountain_size", Category.TERRAIN, 0.25, 3.0, 1.0, Format.PERCENT),
    TERRAIN_ROUGHNESS("terrain_roughness", Category.TERRAIN, 0.0, 2.0, 1.0, Format.PERCENT),
    TEMPERATURE("temperature", Category.CLIMATE, -1.0, 1.0, 0.0, Format.BIAS),
    HUMIDITY("humidity", Category.CLIMATE, -1.0, 1.0, 0.0, Format.BIAS),
    CLIMATE_REGION_SIZE("climate_region_size", Category.CLIMATE, 0.25, 3.0, 1.0, Format.PERCENT);

    public enum Category {
        LAND_WATER("land_water"), TERRAIN("terrain"), CLIMATE("climate");

        private final String id;

        Category(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "betterworldgen.category." + this.id;
        }

        public List<WorldgenSetting> settings() {
            return List.of(WorldgenSetting.values()).stream().filter(setting -> setting.category == this).toList();
        }
    }

    public enum Format { PERCENT, BIAS }

    private final String id;
    private final Category category;
    private final double min;
    private final double max;
    private final double vanilla;
    private final Format format;

    WorldgenSetting(String id, Category category, double min, double max, double vanilla, Format format) {
        this.id = id;
        this.category = category;
        this.min = min;
        this.max = max;
        this.vanilla = vanilla;
        this.format = format;
    }

    public String id() { return this.id; }
    public Category category() { return this.category; }
    public double min() { return this.min; }
    public double max() { return this.max; }
    public double vanilla() { return this.vanilla; }
    public Format format() { return this.format; }

    public String translationKey() {
        return "betterworldgen.setting." + this.id;
    }

    public double normalize(double value) {
        return (value - this.min) / (this.max - this.min);
    }

    public double denormalize(double normalized) {
        double raw = this.min + Math.max(0.0, Math.min(1.0, normalized)) * (this.max - this.min);
        return Math.round(raw * 100.0) / 100.0;
    }

    public double clamp(double value) {
        return Math.max(this.min, Math.min(this.max, value));
    }
}
