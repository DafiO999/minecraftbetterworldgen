package com.dafifi.betterworldgen;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Every user-facing generation control. Adding a setting only needs a new constant here, its translation keys and the
 * generation logic that reads it: saving, loading, presets, share codes, sliders and randomization all iterate this enum.
 *
 * <p>{@code code} is a permanent identifier used by share codes. Never reuse or renumber one.
 */
public enum WorldgenSetting {
    OCEAN_AMOUNT("ocean_amount", 0, Category.LAND_WATER, 0.0, 2.0, 1.0, Format.PERCENT),
    CONTINENT_SIZE("continent_size", 1, Category.LAND_WATER, 0.25, 3.0, 1.0, Format.PERCENT),
    OCEAN_DEPTH("ocean_depth", 2, Category.LAND_WATER, 0.25, 2.0, 1.0, Format.PERCENT),
    BEACH_WIDTH("beach_width", 10, Category.LAND_WATER, 0.25, 3.0, 1.0, Format.PERCENT),
    RIVER_FREQUENCY("river_frequency", 11, Category.LAND_WATER, 0.25, 2.5, 1.0, Format.PERCENT),
    RIVER_WIDTH("river_width", 12, Category.LAND_WATER, 0.5, 3.0, 1.0, Format.PERCENT),
    MOUNTAIN_AMOUNT("mountain_amount", 3, Category.TERRAIN, 0.0, 2.0, 1.0, Format.PERCENT),
    MOUNTAIN_HEIGHT("mountain_height", 4, Category.TERRAIN, 0.25, 2.0, 1.0, Format.PERCENT),
    MOUNTAIN_SIZE("mountain_size", 5, Category.TERRAIN, 0.25, 3.0, 1.0, Format.PERCENT),
    TERRAIN_ROUGHNESS("terrain_roughness", 6, Category.TERRAIN, 0.0, 2.0, 1.0, Format.PERCENT),
    EROSION("erosion", 13, Category.TERRAIN, -1.0, 1.0, 0.0, Format.BIAS),
    PEAKS("peaks", 14, Category.TERRAIN, 0.4, 2.0, 1.0, Format.PERCENT),
    TEMPERATURE("temperature", 7, Category.CLIMATE, -1.0, 1.0, 0.0, Format.BIAS),
    HUMIDITY("humidity", 8, Category.CLIMATE, -1.0, 1.0, 0.0, Format.BIAS),
    CLIMATE_REGION_SIZE("climate_region_size", 9, Category.CLIMATE, 0.25, 3.0, 1.0, Format.PERCENT);

    private static final List<WorldgenSetting> ALL = List.of(values());
    private static final WorldgenSetting[] BY_CODE = new WorldgenSetting[64];

    static {
        for (WorldgenSetting setting : ALL) {
            if (BY_CODE[setting.code] != null) throw new IllegalStateException("Duplicate share code " + setting.code);
            BY_CODE[setting.code] = setting;
        }
    }

    public enum Category {
        LAND_WATER("land_water"), TERRAIN("terrain"), CLIMATE("climate");

        private final String id;
        private List<WorldgenSetting> settings;

        Category(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "betterworldgen.category." + this.id;
        }

        public List<WorldgenSetting> settings() {
            if (this.settings == null) this.settings = ALL.stream().filter(setting -> setting.category == this).toList();
            return this.settings;
        }
    }

    public enum Format { PERCENT, BIAS }

    private final String id;
    private final int code;
    private final Category category;
    private final double min;
    private final double max;
    private final double vanilla;
    private final Format format;

    WorldgenSetting(String id, int code, Category category, double min, double max, double vanilla, Format format) {
        this.id = id;
        this.code = code;
        this.category = category;
        this.min = min;
        this.max = max;
        this.vanilla = vanilla;
        this.format = format;
    }

    /** All settings without the defensive copy that {@link #values()} makes on every call. */
    public static List<WorldgenSetting> all() {
        return ALL;
    }

    public static WorldgenSetting byCode(int code) {
        return code >= 0 && code < BY_CODE.length ? BY_CODE[code] : null;
    }

    public static WorldgenSetting byId(String id) {
        for (WorldgenSetting setting : ALL) {
            if (setting.id.equals(id)) return setting;
        }
        return null;
    }

    public String id() { return this.id; }
    public int code() { return this.code; }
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
        return round(raw);
    }

    public double clamp(double value) {
        if (Double.isNaN(value)) return this.vanilla;
        return Math.max(this.min, Math.min(this.max, value));
    }

    public boolean isVanilla(double value) {
        return Math.abs(value - this.vanilla) < 0.0001;
    }

    /** Formats a value the way a player types it: {@code 150} for 150 %, {@code +0.25} for a bias. */
    public String formatEditable(double value) {
        return this.format == Format.PERCENT
            ? Long.toString(Math.round(value * 100.0))
            : String.format(Locale.ROOT, "%+.2f", value);
    }

    public String formatDisplay(double value) {
        return this.format == Format.PERCENT ? Math.round(value * 100.0) + "%" : String.format(Locale.ROOT, "%+.2f", value);
    }

    /** Parses typed text; returns NaN when it is not a number or is out of range. */
    public double parseEditable(String text) {
        String clean = text.strip().replace("%", "").replace(',', '.');
        if (clean.isEmpty()) return Double.NaN;
        try {
            double parsed = Double.parseDouble(clean);
            double value = this.format == Format.PERCENT ? parsed / 100.0 : parsed;
            return value < this.min - 1e-9 || value > this.max + 1e-9 ? Double.NaN : round(value);
        } catch (NumberFormatException exception) {
            return Double.NaN;
        }
    }

    static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    @Override
    public String toString() {
        return this.id + Arrays.toString(new double[] {this.min, this.max});
    }
}
