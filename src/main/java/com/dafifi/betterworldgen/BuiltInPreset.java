package com.dafifi.betterworldgen;

/** The ready-made worlds, in the order they are shown. Ids are used by {@code server.json} and must keep their meaning. */
public enum BuiltInPreset {
    VANILLA("vanilla", Group.BASIC, GenerationConfig.VANILLA),

    // Planned arrangements of land and mountain ranges, and adjustments of how vanilla places land.
    CONTINENTS("continents", Group.LAND, design(WorldgenSetting.SHAPE_AREA)
        .with(WorldgenSetting.WORLD_SIZE, 16384).with(WorldgenSetting.CONTINENT_COUNT, 5).with(WorldgenSetting.CONTINENT_RADIUS, 2200)
        .with(WorldgenSetting.MOUNTAIN_RANGES, 2).with(WorldgenSetting.RANGE_LENGTH, 2200)),
    PANGAEA("pangaea", Group.LAND, design(WorldgenSetting.SHAPE_AREA)
        .with(WorldgenSetting.WORLD_SIZE, 12288).with(WorldgenSetting.CONTINENT_COUNT, 1).with(WorldgenSetting.CONTINENT_RADIUS, 4500)
        .with(WorldgenSetting.MOUNTAIN_RANGES, 4).with(WorldgenSetting.RANGE_LENGTH, 3500).with(WorldgenSetting.LAKES, 0.5)
        .with(WorldgenSetting.ISLANDS, 0.15)),
    TWIN_CONTINENTS("twin_continents", Group.LAND, design(WorldgenSetting.SHAPE_AREA)
        .with(WorldgenSetting.WORLD_SIZE, 12288).with(WorldgenSetting.CONTINENT_COUNT, 2).with(WorldgenSetting.CONTINENT_RADIUS, 2400)
        .with(WorldgenSetting.MOUNTAIN_RANGES, 2).with(WorldgenSetting.RANGE_LENGTH, 2500).with(WorldgenSetting.ISLANDS, 0.2)),
    ENDLESS_CONTINENTS("endless_continents", Group.LAND, design(WorldgenSetting.SHAPE_ENDLESS)
        .with(WorldgenSetting.CONTINENT_RADIUS, 2500).with(WorldgenSetting.OCEAN_GAP, 2000).with(WorldgenSetting.MOUNTAIN_RANGES, 3)
        .with(WorldgenSetting.RANGE_LENGTH, 2200)),
    ISLAND_MAP("island_map", Group.LAND, design(WorldgenSetting.SHAPE_ISLAND_MAP)
        .with(WorldgenSetting.WORLD_SIZE, 6144).with(WorldgenSetting.CONTINENT_COUNT, 1).with(WorldgenSetting.CONTINENT_RADIUS, 2000)
        .with(WorldgenSetting.MOUNTAIN_RANGES, 1).with(WorldgenSetting.ISLANDS, 0.6).with(WorldgenSetting.COASTLINE, 0.7)),
    SURVIVAL_ISLAND("survival_island", Group.LAND, design(WorldgenSetting.SHAPE_ISLAND_MAP)
        .with(WorldgenSetting.WORLD_SIZE, 3072).with(WorldgenSetting.CONTINENT_COUNT, 1).with(WorldgenSetting.CONTINENT_RADIUS, 250)
        .with(WorldgenSetting.MOUNTAIN_RANGES, 0).with(WorldgenSetting.HIGHLANDS, 0.0).with(WorldgenSetting.LAKES, 0.0)
        .with(WorldgenSetting.ISLANDS, 0.0)),
    ISLAND_CHAINS("island_chains", Group.LAND, design(WorldgenSetting.SHAPE_ENDLESS)
        .with(WorldgenSetting.CONTINENT_RADIUS, 450).with(WorldgenSetting.OCEAN_GAP, 700).with(WorldgenSetting.ISLANDS, 0.8)
        .with(WorldgenSetting.MOUNTAIN_RANGES, 1).with(WorldgenSetting.RANGE_LENGTH, 500).with(WorldgenSetting.RANGE_WIDTH, 200)
        .with(WorldgenSetting.LAKES, 0.0).with(WorldgenSetting.COASTLINE, 0.8)),
    FJORDLANDS("fjordlands", Group.LAND, design(WorldgenSetting.SHAPE_AREA)
        .with(WorldgenSetting.WORLD_SIZE, 12288).with(WorldgenSetting.CONTINENT_COUNT, 3).with(WorldgenSetting.CONTINENT_RADIUS, 2400)
        .with(WorldgenSetting.COASTLINE, 1.8).with(WorldgenSetting.MOUNTAIN_RANGES, 4).with(WorldgenSetting.RANGE_LENGTH, 2000)
        .with(WorldgenSetting.FOOTHILLS, 0.9).with(WorldgenSetting.TEMPERATURE, -0.25)),
    LAKE_COUNTRY("lake_country", Group.LAND, design(WorldgenSetting.SHAPE_AREA)
        .with(WorldgenSetting.WORLD_SIZE, 10240).with(WorldgenSetting.CONTINENT_COUNT, 1).with(WorldgenSetting.CONTINENT_RADIUS, 3800)
        .with(WorldgenSetting.LAKES, 2.5).with(WorldgenSetting.MOUNTAIN_RANGES, 1).with(WorldgenSetting.FOOTHILLS, 0.6)
        .with(WorldgenSetting.HUMIDITY, 0.3)),
    SUPERCONTINENT("supercontinent", Group.LAND, GenerationConfig.VANILLA
        .with(WorldgenSetting.OCEAN_AMOUNT, 0.35).with(WorldgenSetting.CONTINENT_SIZE, 2.5)),
    ARCHIPELAGO("archipelago", Group.LAND, GenerationConfig.VANILLA
        .with(WorldgenSetting.OCEAN_AMOUNT, 1.65).with(WorldgenSetting.CONTINENT_SIZE, 0.45).with(WorldgenSetting.OCEAN_DEPTH, 1.2)),

    ALPINE("alpine", Group.MOUNTAINS, GenerationConfig.VANILLA
        .with(WorldgenSetting.MOUNTAIN_AMOUNT, 1.65).with(WorldgenSetting.MOUNTAIN_HEIGHT, 1.7).with(WorldgenSetting.MOUNTAIN_SIZE, 1.5)
        .with(WorldgenSetting.TERRAIN_ROUGHNESS, 1.35)),
    GREAT_RANGES("great_ranges", Group.MOUNTAINS, GenerationConfig.VANILLA
        .with(WorldgenSetting.MOUNTAIN_AMOUNT, 0.55).with(WorldgenSetting.MOUNTAIN_HEIGHT, 1.9).with(WorldgenSetting.MOUNTAIN_SIZE, 2.6)),
    GREAT_DIVIDE("great_divide", Group.MOUNTAINS, design(WorldgenSetting.SHAPE_AREA)
        .with(WorldgenSetting.WORLD_SIZE, 12288).with(WorldgenSetting.CONTINENT_COUNT, 1).with(WorldgenSetting.CONTINENT_RADIUS, 4200)
        .with(WorldgenSetting.MOUNTAIN_RANGES, 1).with(WorldgenSetting.RANGE_LENGTH, 8000).with(WorldgenSetting.RANGE_WIDTH, 600)
        .with(WorldgenSetting.HIGHLANDS, 0.0)),
    HIGHLANDS("highlands", Group.MOUNTAINS, GenerationConfig.VANILLA
        .with(WorldgenSetting.EROSION, -0.6).with(WorldgenSetting.PEAKS, 1.6).with(WorldgenSetting.OCEAN_AMOUNT, 0.7)
        .with(WorldgenSetting.TERRAIN_ROUGHNESS, 1.2)),
    TABLELANDS("tablelands", Group.MOUNTAINS, design(WorldgenSetting.SHAPE_ENDLESS)
        .with(WorldgenSetting.CONTINENT_RADIUS, 3000).with(WorldgenSetting.OCEAN_GAP, 1500).with(WorldgenSetting.MOUNTAIN_RANGES, 0)
        .with(WorldgenSetting.HIGHLANDS, 2.5).with(WorldgenSetting.FOOTHILLS, 0.2).with(WorldgenSetting.LAKES, 0.2)),
    ROLLING_HILLS("rolling_hills", Group.MOUNTAINS, GenerationConfig.VANILLA
        .with(WorldgenSetting.MOUNTAIN_AMOUNT, 0.4).with(WorldgenSetting.MOUNTAIN_HEIGHT, 0.6).with(WorldgenSetting.MOUNTAIN_SIZE, 0.6)
        .with(WorldgenSetting.TERRAIN_ROUGHNESS, 1.2)),

    // Climates that only some biomes fit have small climate regions, so that those biomes are near every spawn.
    FLATLANDS("flatlands", Group.GENTLE, GenerationConfig.VANILLA
        .with(WorldgenSetting.MOUNTAIN_AMOUNT, 0.0).with(WorldgenSetting.MOUNTAIN_HEIGHT, 0.4).with(WorldgenSetting.TERRAIN_ROUGHNESS, 0.15)),
    RIVERLANDS("riverlands", Group.GENTLE, GenerationConfig.VANILLA
        .with(WorldgenSetting.RIVER_FREQUENCY, 1.8).with(WorldgenSetting.RIVER_WIDTH, 2.2).with(WorldgenSetting.BEACH_WIDTH, 1.5)
        .with(WorldgenSetting.EROSION, 0.25)),
    WETLANDS("wetlands", Group.GENTLE, GenerationConfig.VANILLA
        .with(WorldgenSetting.EROSION, 0.8).with(WorldgenSetting.HUMIDITY, 0.6).with(WorldgenSetting.TEMPERATURE, 0.05)
        .with(WorldgenSetting.CLIMATE_REGION_SIZE, 0.5)
        .with(WorldgenSetting.RIVER_FREQUENCY, 1.5).with(WorldgenSetting.RIVER_WIDTH, 2.0).with(WorldgenSetting.MOUNTAIN_AMOUNT, 0.2)),
    TROPICAL_COAST("tropical_coast", Group.GENTLE, GenerationConfig.VANILLA
        .with(WorldgenSetting.OCEAN_AMOUNT, 1.25).with(WorldgenSetting.CONTINENT_SIZE, 0.6).with(WorldgenSetting.BEACH_WIDTH, 3.5)
        .with(WorldgenSetting.TEMPERATURE, 0.4).with(WorldgenSetting.HUMIDITY, 0.7).with(WorldgenSetting.CLIMATE_REGION_SIZE, 0.4)),

    LUSH_WORLD("lush_world", Group.CLIMATE, GenerationConfig.VANILLA
        .with(WorldgenSetting.HUMIDITY, 0.85).with(WorldgenSetting.TEMPERATURE, 0.15).with(WorldgenSetting.CLIMATE_REGION_SIZE, 1.4)),
    DESERT_WORLD("desert_world", Group.CLIMATE, GenerationConfig.VANILLA
        .with(WorldgenSetting.TEMPERATURE, 0.8).with(WorldgenSetting.HUMIDITY, -0.85).with(WorldgenSetting.CLIMATE_REGION_SIZE, 1.5)),
    SAVANNA_WORLD("savanna_world", Group.CLIMATE, GenerationConfig.VANILLA
        .with(WorldgenSetting.TEMPERATURE, 0.3).with(WorldgenSetting.HUMIDITY, -0.6).with(WorldgenSetting.CLIMATE_REGION_SIZE, 0.5)),
    FROZEN_WORLD("frozen_world", Group.CLIMATE, GenerationConfig.VANILLA
        .with(WorldgenSetting.TEMPERATURE, -0.9).with(WorldgenSetting.CLIMATE_REGION_SIZE, 1.6)),
    GRAND_BIOMES("grand_biomes", Group.CLIMATE, GenerationConfig.VANILLA
        .with(WorldgenSetting.CLIMATE_REGION_SIZE, 3.5)),
    BIOME_PATCHWORK("biome_patchwork", Group.CLIMATE, GenerationConfig.VANILLA
        .with(WorldgenSetting.CLIMATE_REGION_SIZE, 0.35));

    /** The headings presets are shown under. */
    public enum Group {
        BASIC("basic"), LAND("land"), MOUNTAINS("mountains"), GENTLE("gentle"), CLIMATE("climate");

        private final String id;

        Group(String id) {
            this.id = id;
        }

        /** {@link #BASIC} has no heading. */
        public String translationKey() { return "betterworldgen.preset_group." + this.id; }
    }

    private static GenerationConfig design(int shape) {
        return GenerationConfig.VANILLA.with(WorldgenSetting.WORLD_SHAPE, shape);
    }

    private final String id;
    private final Group group;
    private final GenerationConfig config;

    BuiltInPreset(String id, Group group, GenerationConfig config) {
        this.id = id;
        this.group = group;
        this.config = config;
    }

    public String id() { return this.id; }
    public Group group() { return this.group; }
    public String translationKey() { return "betterworldgen.preset." + this.id; }
    public GenerationConfig config() { return this.config; }
}
