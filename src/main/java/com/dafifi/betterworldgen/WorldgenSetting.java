package com.dafifi.betterworldgen;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Every user-facing generation control. Adding a setting only needs a new constant here, its translation keys and the
 * generation logic that reads it: saving, loading, presets, share codes, sliders and randomization all iterate this enum.
 *
 * <p>{@code code} is a permanent identifier used by share codes. Never reuse or renumber one.
 */
public enum WorldgenSetting {
    // World designer: the layout plan (see worldgen.WorldPlan). Only used when WORLD_SHAPE is not Classic.
    WORLD_SHAPE("world_shape", 15, Category.LAYOUT, 0, 3, 0, Format.CHOICE, 1),
    WORLD_SIZE("world_size", 16, Category.LAYOUT, 1024, 65536, 8192, Format.BLOCKS, 512),
    CONTINENT_COUNT("continent_count", 17, Category.LAYOUT, 0, 32, 3, Format.COUNT, 1),
    CONTINENT_RADIUS("continent_radius", 18, Category.LAYOUT, 100, 16000, 1500, Format.BLOCKS, 50),
    OCEAN_GAP("ocean_gap", 19, Category.LAYOUT, 50, 16000, 1500, Format.BLOCKS, 50),
    COASTLINE("coastline", 20, Category.LAYOUT, 0.0, 2.0, 0.5, Format.PERCENT, 0.01),
    ISLANDS("islands", 21, Category.LAYOUT, 0.0, 3.0, 0.3, Format.PERCENT, 0.01),
    LAKES("lakes", 22, Category.LAYOUT, 0.0, 3.0, 0.3, Format.PERCENT, 0.01),
    LAYOUT_SEED("layout_seed", 23, Category.LAYOUT, 0, 99999, 0, Format.COUNT, 1),
    /** Natural layout only: Minecraft's own mountains, or planned ranges added on Minecraft's land. */
    PLANNED_MOUNTAINS("planned_mountains", 30, Category.MOUNTAINS, 0, 1, 0, Format.CHOICE, 1),
    MOUNTAIN_RANGES("mountain_ranges", 24, Category.MOUNTAINS, 0, 20, 2, Format.COUNT, 1),
    RANGE_LENGTH("range_length", 25, Category.MOUNTAINS, 100, 16000, 1500, Format.BLOCKS, 50),
    RANGE_WIDTH("range_width", 26, Category.MOUNTAINS, 50, 3000, 350, Format.BLOCKS, 25),
    HIGHLANDS("highlands", 27, Category.MOUNTAINS, 0.0, 3.0, 0.3, Format.PERCENT, 0.01),
    FOOTHILLS("foothills", 28, Category.MOUNTAINS, 0.0, 2.0, 0.4, Format.PERCENT, 0.01),

    // Advanced: direct adjustments of vanilla's noise (the original 1.0 controls and their 1.1 additions).
    OCEAN_AMOUNT("ocean_amount", 0, Category.LAND_WATER, 0.0, 3.0, 1.0, Format.PERCENT),
    CONTINENT_SIZE("continent_size", 1, Category.LAND_WATER, 0.1, 6.0, 1.0, Format.PERCENT),
    OCEAN_DEPTH("ocean_depth", 2, Category.LAND_WATER, 0.1, 3.0, 1.0, Format.PERCENT),
    BEACH_WIDTH("beach_width", 10, Category.LAND_WATER, 0.1, 5.0, 1.0, Format.PERCENT),
    RIVER_FREQUENCY("river_frequency", 11, Category.LAND_WATER, 0.1, 5.0, 1.0, Format.PERCENT),
    RIVER_WIDTH("river_width", 12, Category.LAND_WATER, 0.25, 6.0, 1.0, Format.PERCENT),
    MOUNTAIN_AMOUNT("mountain_amount", 3, Category.TERRAIN, 0.0, 3.0, 1.0, Format.PERCENT),
    MOUNTAIN_HEIGHT("mountain_height", 4, Category.TERRAIN, 0.1, 3.0, 1.0, Format.PERCENT),
    MOUNTAIN_SIZE("mountain_size", 5, Category.TERRAIN, 0.1, 6.0, 1.0, Format.PERCENT),
    TERRAIN_ROUGHNESS("terrain_roughness", 6, Category.TERRAIN, 0.0, 4.0, 1.0, Format.PERCENT),
    EROSION("erosion", 13, Category.TERRAIN, -2.0, 2.0, 0.0, Format.BIAS),
    PEAKS("peaks", 14, Category.TERRAIN, 0.2, 4.0, 1.0, Format.PERCENT),
    TEMPERATURE("temperature", 7, Category.CLIMATE, -2.0, 2.0, 0.0, Format.BIAS),
    HUMIDITY("humidity", 8, Category.CLIMATE, -2.0, 2.0, 0.0, Format.BIAS),
    CLIMATE_REGION_SIZE("climate_region_size", 9, Category.CLIMATE, 0.1, 6.0, 1.0, Format.PERCENT),

    // Other world generation mods: how Better World Generation combines with them. Only shown when the mod is installed.
    TECTONIC_TERRAIN("tectonic_terrain", 29, Category.OTHER_MODS, 0, 1, 0, Format.CHOICE, 1, "tectonic", 1);

    /** World shapes, the values of {@link #WORLD_SHAPE}. */
    public static final int SHAPE_CLASSIC = 0;
    public static final int SHAPE_ENDLESS = 1;
    public static final int SHAPE_AREA = 2;
    public static final int SHAPE_ISLAND_MAP = 3;

    /** Values of {@link #PLANNED_MOUNTAINS}. */
    public static final int MOUNTAINS_NATURAL = 0;
    public static final int MOUNTAINS_PLANNED = 1;

    /** Values of the other-mod settings: Better World Generation's layout drives the mod, or the mod keeps its own. */
    public static final int MOD_FOLLOWS_LAYOUT = 0;
    public static final int MOD_KEEPS_OWN = 1;

    private static Predicate<String> loadedMods = mod -> false;

    private static final List<WorldgenSetting> ALL = List.of(values());
    private static final WorldgenSetting[] BY_CODE = new WorldgenSetting[64];

    static {
        for (WorldgenSetting setting : ALL) {
            if (BY_CODE[setting.code] != null) throw new IllegalStateException("Duplicate share code " + setting.code);
            BY_CODE[setting.code] = setting;
        }
    }

    public enum Category {
        LAYOUT("layout", true), MOUNTAINS("mountains", true),
        LAND_WATER("land_water", false), TERRAIN("terrain", false), CLIMATE("climate", false),
        OTHER_MODS("other_mods", false);

        private final String id;
        private final boolean designer;
        private List<WorldgenSetting> settings;

        Category(String id, boolean designer) {
            this.id = id;
            this.designer = designer;
        }

        public String translationKey() {
            return "betterworldgen.category." + this.id;
        }

        /** Designer categories shape the layout plan; the others are the Advanced noise adjustments. */
        public boolean isDesigner() {
            return this.designer;
        }

        public List<WorldgenSetting> settings() {
            if (this.settings == null) this.settings = ALL.stream().filter(setting -> setting.category == this).toList();
            return this.settings;
        }

        /** Whether the screen shows this category: the other-mods page only when one of its mods is installed. */
        public boolean isAvailable() {
            return this != OTHER_MODS || this.settings().stream().anyMatch(WorldgenSetting::isAvailable);
        }
    }

    public enum Format { PERCENT, BIAS, COUNT, BLOCKS, CHOICE }

    private final String id;
    private final int code;
    private final Category category;
    private final double min;
    private final double max;
    private final double vanilla;
    private final Format format;
    private final double step;
    /** The mod this setting is about, or {@code null} for settings that always apply. */
    private final String requiredMod;
    /** The value for worlds saved before this setting existed, so they keep generating the way they did. */
    private final double previousBehaviour;

    WorldgenSetting(String id, int code, Category category, double min, double max, double vanilla, Format format) {
        this(id, code, category, min, max, vanilla, format, 0.01);
    }

    WorldgenSetting(String id, int code, Category category, double min, double max, double vanilla, Format format, double step) {
        this(id, code, category, min, max, vanilla, format, step, null, vanilla);
    }

    WorldgenSetting(String id, int code, Category category, double min, double max, double vanilla, Format format, double step,
        String requiredMod, double previousBehaviour) {
        this.requiredMod = requiredMod;
        this.previousBehaviour = previousBehaviour;
        this.id = id;
        this.code = code;
        this.category = category;
        this.min = min;
        this.max = max;
        this.vanilla = vanilla;
        this.format = format;
        this.step = step;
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
    /** The default value. For Advanced settings this is the value at which vanilla generation is unchanged. */
    public double vanilla() { return this.vanilla; }
    public Format format() { return this.format; }
    public double step() { return this.step; }

    /** Called once at startup with a check for installed mods, which decides which other-mod settings are shown. */
    public static void setLoadedMods(Predicate<String> isLoaded) {
        loadedMods = isLoaded;
    }

    /** Whether this setting has anything to do in this game: always, except other-mod settings without their mod. */
    public boolean isAvailable() {
        return this.requiredMod == null || loadedMods.test(this.requiredMod);
    }

    /** Settings about another world generation mod, which only say how the two combine. */
    public boolean isModOption() {
        return this.category == Category.OTHER_MODS;
    }

    /** The value for a world saved before this setting existed. */
    public double previousBehaviour() {
        return this.previousBehaviour;
    }

    /** Settings that are part of the world designer rather than the Advanced noise adjustments. */
    public boolean isDesigner() {
        return this.category.isDesigner();
    }

    /** Advanced settings that the designer replaces; they are ignored (kept at Vanilla) while a design is used. */
    public boolean isReplacedByDesigner() {
        return this == OCEAN_AMOUNT || this == CONTINENT_SIZE || this == MOUNTAIN_AMOUNT || this == MOUNTAIN_SIZE;
    }

    public String translationKey() {
        return "betterworldgen.setting." + this.id;
    }

    public double normalize(double value) {
        return (value - this.min) / (this.max - this.min);
    }

    public double denormalize(double normalized) {
        double raw = this.min + Math.max(0.0, Math.min(1.0, normalized)) * (this.max - this.min);
        return this.round(raw);
    }

    public double clamp(double value) {
        if (Double.isNaN(value)) return this.vanilla;
        return this.round(Math.max(this.min, Math.min(this.max, value)));
    }

    public boolean isVanilla(double value) {
        return Math.abs(value - this.vanilla) < 0.0001;
    }

    /** Formats a value the way a player types it: {@code 150} for 150 %, {@code +0.25} for a bias, {@code 4096} for blocks. */
    public String formatEditable(double value) {
        return switch (this.format) {
            case PERCENT -> Long.toString(Math.round(value * 100.0));
            case BIAS -> String.format(Locale.ROOT, "%+.2f", value);
            case COUNT, BLOCKS, CHOICE -> Long.toString(Math.round(value));
        };
    }

    public String formatDisplay(double value) {
        return switch (this.format) {
            case PERCENT -> Math.round(value * 100.0) + "%";
            case BIAS -> String.format(Locale.ROOT, "%+.2f", value);
            case COUNT, CHOICE -> Long.toString(Math.round(value));
            case BLOCKS -> Math.round(value) + " blocks";
        };
    }

    /** Translation key of a {@link Format#CHOICE} value's name. */
    public String choiceKey(double value) {
        return this.translationKey() + "." + Math.round(value);
    }

    /** Parses typed text; returns NaN when it is not a number or is out of range. */
    public double parseEditable(String text) {
        String clean = text.strip().replace("%", "").replace(',', '.');
        if (clean.isEmpty()) return Double.NaN;
        try {
            double parsed = Double.parseDouble(clean);
            double value = this.format == Format.PERCENT ? parsed / 100.0 : parsed;
            return value < this.min - 1e-9 || value > this.max + 1e-9 ? Double.NaN : this.round(value);
        } catch (NumberFormatException exception) {
            return Double.NaN;
        }
    }

    double round(double value) {
        if (this.step >= 1.0) return Math.round(value / this.step) * this.step;
        return Math.round(value * 100.0) / 100.0;
    }

    @Override
    public String toString() {
        return this.id;
    }
}
