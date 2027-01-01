package com.dafifi.betterworldgen;

import com.mojang.serialization.OptionalDynamic;
import java.util.Arrays;
import java.util.Locale;
import java.util.StringJoiner;
import net.minecraft.nbt.CompoundTag;

/**
 * An immutable set of values for every {@link WorldgenSetting}, plus the generation algorithm the world was created with.
 *
 * <p>The algorithm version keeps old worlds stable: worlds saved with version 1 keep generating new chunks exactly like
 * they did when they were created, so no seams appear at the border of already generated terrain.
 */
public final class GenerationConfig {
    /** Algorithm used by mod versions 1.0.x. */
    public static final int ALGORITHM_LEGACY = 1;
    /** Mod versions 1.1.0 to 1.5.2: wired continentalness sampling, cheap roughness, terrain-consistent biome sampling. */
    public static final int ALGORITHM_WIRED = 2;
    /** Planned layouts without straight seams, and with land at the world origin. */
    public static final int ALGORITHM_SEAMLESS = 3;
    /**
     * Generated chunks get the biomes the settings ask for. Before Minecraft 26.3, chunks of older worlds have the biomes
     * the seed would have without the mod, and keep them; from 26.3 on this version is the same as the previous one.
     */
    public static final int ALGORITHM_CHUNK_BIOMES = 4;
    /** The algorithm new worlds are created with. */
    public static final int ALGORITHM_CURRENT = ALGORITHM_CHUNK_BIOMES;

    public static final GenerationConfig VANILLA = new GenerationConfig(vanillaValues(), ALGORITHM_CURRENT);

    private final double[] values;
    private final int algorithm;
    private final boolean vanilla;
    private final boolean designed;
    private final boolean plannedMountains;
    private final boolean landShapeVanilla;
    private final boolean mountainsVanilla;
    private final boolean weirdnessVanilla;
    private final int hash;

    private GenerationConfig(double[] values, int algorithm) {
        this.designed = Math.round(values[WorldgenSetting.WORLD_SHAPE.ordinal()]) != WorldgenSetting.SHAPE_CLASSIC;
        if (this.designed) {
            // The designer decides where land and mountains go, so the noise sliders it replaces stay at Vanilla.
            for (WorldgenSetting setting : WorldgenSetting.all()) {
                if (setting.isReplacedByDesigner()) values[setting.ordinal()] = setting.vanilla();
            }
        }
        this.values = values;
        this.algorithm = algorithm;
        this.plannedMountains = !this.designed
            && Math.round(values[WorldgenSetting.PLANNED_MOUNTAINS.ordinal()]) == WorldgenSetting.MOUNTAINS_PLANNED;
        // The other-mod options only say how to combine with another mod, so on their own they change nothing.
        this.vanilla = !this.designed && !this.plannedMountains && allVanilla(values, WorldgenSetting.all().stream()
            .filter(setting -> !setting.isDesigner() && !setting.isModOption()).toArray(WorldgenSetting[]::new));
        this.landShapeVanilla = allVanilla(values, WorldgenSetting.OCEAN_AMOUNT, WorldgenSetting.CONTINENT_SIZE);
        this.mountainsVanilla = allVanilla(values, WorldgenSetting.MOUNTAIN_AMOUNT, WorldgenSetting.MOUNTAIN_HEIGHT,
            WorldgenSetting.MOUNTAIN_SIZE);
        this.weirdnessVanilla = allVanilla(values, WorldgenSetting.RIVER_FREQUENCY, WorldgenSetting.RIVER_WIDTH,
            WorldgenSetting.PEAKS);
        this.hash = 31 * Arrays.hashCode(values) + algorithm;
    }

    private static double[] vanillaValues() {
        double[] values = new double[WorldgenSetting.all().size()];
        for (WorldgenSetting setting : WorldgenSetting.all()) values[setting.ordinal()] = setting.vanilla();
        return values;
    }

    private static boolean allVanilla(double[] values, WorldgenSetting... settings) {
        for (WorldgenSetting setting : settings) {
            if (!setting.isVanilla(values[setting.ordinal()])) return false;
        }
        return true;
    }

    public double get(WorldgenSetting setting) {
        return this.values[setting.ordinal()];
    }

    public GenerationConfig with(WorldgenSetting setting, double value) {
        double clamped = setting.clamp(value);
        if (clamped == this.values[setting.ordinal()]) return this;
        double[] copy = this.values.clone();
        copy[setting.ordinal()] = clamped;
        return new GenerationConfig(copy, this.algorithm);
    }

    public GenerationConfig withAlgorithm(int algorithm) {
        return algorithm == this.algorithm ? this : new GenerationConfig(this.values, algorithm);
    }

    public int algorithm() { return this.algorithm; }
    public boolean isLegacy() { return this.algorithm <= ALGORITHM_LEGACY; }

    public double oceanAmount() { return this.get(WorldgenSetting.OCEAN_AMOUNT); }
    public double continentSize() { return this.get(WorldgenSetting.CONTINENT_SIZE); }
    public double oceanDepth() { return this.get(WorldgenSetting.OCEAN_DEPTH); }
    public double beachWidth() { return this.get(WorldgenSetting.BEACH_WIDTH); }
    public double riverFrequency() { return this.get(WorldgenSetting.RIVER_FREQUENCY); }
    public double riverWidth() { return this.get(WorldgenSetting.RIVER_WIDTH); }
    public double mountainAmount() { return this.get(WorldgenSetting.MOUNTAIN_AMOUNT); }
    public double mountainHeight() { return this.get(WorldgenSetting.MOUNTAIN_HEIGHT); }
    public double mountainSize() { return this.get(WorldgenSetting.MOUNTAIN_SIZE); }
    public double terrainRoughness() { return this.get(WorldgenSetting.TERRAIN_ROUGHNESS); }
    public double erosion() { return this.get(WorldgenSetting.EROSION); }
    public double peaks() { return this.get(WorldgenSetting.PEAKS); }
    public double temperature() { return this.get(WorldgenSetting.TEMPERATURE); }
    public double humidity() { return this.get(WorldgenSetting.HUMIDITY); }
    public double climateRegionSize() { return this.get(WorldgenSetting.CLIMATE_REGION_SIZE); }

    /** True when every value is Vanilla, in which case every hook returns vanilla's own result. */
    public boolean isVanilla() { return this.vanilla; }
    /** Whether the world designer is used (a world shape other than Classic is chosen). */
    public boolean isDesigned() { return this.designed; }
    public int worldShape() { return (int) Math.round(this.get(WorldgenSetting.WORLD_SHAPE)); }
    /** Whether a Natural (Classic) world adds planned mountain ranges on Minecraft's own land. */
    public boolean hasPlannedMountains() { return this.plannedMountains; }
    /** Whether a plan is used at all: a designed layout, or planned mountains on a Natural world. */
    public boolean hasPlan() { return this.designed || this.plannedMountains; }

    /**
     * Whether a designer setting is used by this config: every one in a designed layout; in a Natural world only the
     * shape, the planned-mountains choice and, when that is on, the Mountains page. Advanced settings are always used.
     */
    public boolean uses(WorldgenSetting setting) {
        if (!setting.isDesigner()) return true;
        if (setting == WorldgenSetting.PLANNED_MOUNTAINS) return !this.designed;
        if (this.designed || setting == WorldgenSetting.WORLD_SHAPE) return true;
        return this.plannedMountains
            && (setting.category() == WorldgenSetting.Category.MOUNTAINS || setting == WorldgenSetting.LAYOUT_SEED);
    }
    public boolean isLandShapeVanilla() { return this.landShapeVanilla; }
    public boolean areMountainsVanilla() { return this.mountainsVanilla; }
    public boolean isWeirdnessVanilla() { return this.weirdnessVanilla; }

    public boolean isVanilla(WorldgenSetting setting) {
        return setting.isVanilla(this.get(setting));
    }

    /** Whether the layout and terrain settings drive Tectonic's land (otherwise Tectonic keeps its own terrain). */
    public boolean tectonicFollowsLayout() {
        return Math.round(this.get(WorldgenSetting.TECTONIC_TERRAIN)) == WorldgenSetting.MOD_FOLLOWS_LAYOUT;
    }

    /** This config with the other-mod options of {@code other}, e.g. to keep them when a preset is applied. */
    public GenerationConfig withModOptionsOf(GenerationConfig other) {
        GenerationConfig config = this;
        for (WorldgenSetting setting : WorldgenSetting.Category.OTHER_MODS.settings()) config = config.with(setting, other.get(setting));
        return config;
    }

    /**
     * Whether a setting changes anything with the installed world generation mods. Tectonic shapes the land itself: when
     * it keeps its own terrain only roughness, beaches and climate apply, and even when it follows the layout it has its
     * own ocean depth, mountain height and peaks.
     */
    public boolean hasEffect(WorldgenSetting setting) {
        if (!WorldgenSetting.TECTONIC_TERRAIN.isAvailable() || setting.isModOption()) return true;
        if (setting == WorldgenSetting.OCEAN_DEPTH || setting == WorldgenSetting.MOUNTAIN_HEIGHT || setting == WorldgenSetting.PEAKS) {
            return false;
        }
        if (this.tectonicFollowsLayout()) return true;
        return setting == WorldgenSetting.TERRAIN_ROUGHNESS || setting == WorldgenSetting.BEACH_WIDTH
            || setting.category() == WorldgenSetting.Category.CLIMATE;
    }

    /** Whether the final terrain density needs the per-block wrapper at all. */
    public boolean needsTerrainWrapper() {
        // Algorithm 1 shaped the seabed, mountains and roughness here; newer worlds do all of it through vanilla's own
        // noise functions (see NoiseAxisFunction), so they never need this per-block wrapper.
        return this.isLegacy() && !this.vanilla && (!this.isVanilla(WorldgenSetting.OCEAN_DEPTH) || !this.mountainsVanilla
            || !this.isVanilla(WorldgenSetting.TERRAIN_ROUGHNESS));
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Version", this.algorithm);
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            tag.putDouble(setting.id(), this.get(setting));
        }
        return tag;
    }

    /** Reads the compound saved in {@code level.dat}. Worlds without one generate exactly like vanilla. */
    public static <T> GenerationConfig fromDynamic(OptionalDynamic<T> dynamic) {
        if (dynamic.result().isEmpty()) return VANILLA;
        GenerationConfig config = VANILLA.withAlgorithm(dynamic.get("Version").asInt(ALGORITHM_LEGACY));
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            config = config.with(setting, dynamic.get(setting.id()).asDouble(setting.previousBehaviour()));
        }
        return config;
    }

    /** A short human readable list of the non-vanilla values, e.g. for logs and the info command. */
    public String summary() {
        if (this.vanilla) return "Vanilla";
        StringJoiner joiner = new StringJoiner(", ");
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            if (!this.uses(setting) || !setting.isAvailable()) continue;
            if (!this.isVanilla(setting)) joiner.add(setting.id() + "=" + setting.formatDisplay(this.get(setting)));
        }
        return joiner + String.format(Locale.ROOT, " (algorithm %d)", this.algorithm);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GenerationConfig config && config.algorithm == this.algorithm
            && Arrays.equals(config.values, this.values);
    }

    /** Equality of the setting values only, ignoring the algorithm version. */
    public boolean sameValues(GenerationConfig other) {
        return Arrays.equals(other.values, this.values);
    }

    @Override
    public int hashCode() {
        return this.hash;
    }

    @Override
    public String toString() {
        return "GenerationConfig[" + this.summary() + "]";
    }
}
