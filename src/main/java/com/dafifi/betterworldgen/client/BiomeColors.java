package com.dafifi.betterworldgen.client;

/** Map colours for biomes, chosen by name so modded biomes with familiar names still get a sensible colour, else by temperature. */
final class BiomeColors {
    /** Colours by biome name and whether the column is under water; the name matching below runs once per biome. */
    private static final java.util.concurrent.ConcurrentHashMap<String, Integer> DRY = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ConcurrentHashMap<String, Integer> UNDERWATER = new java.util.concurrent.ConcurrentHashMap<>();

    private BiomeColors() {}

    static int of(String name, float temperature, boolean underwater) {
        return (underwater ? UNDERWATER : DRY).computeIfAbsent(name, key -> match(key, temperature, underwater));
    }

    private static int match(String name, float temperature, boolean underwater) {
        String n = name.substring(name.indexOf(':') + 1);
        if (n.contains("ocean")) {
            if (n.contains("frozen")) return 0x6F8FCF;
            if (n.contains("warm")) return 0x2E86C1;
            return n.contains("deep") ? 0x1F3F8F : 0x2C5BB8;
        }
        if (n.contains("river")) return n.contains("frozen") ? 0x9FB8E0 : 0x3C7FD9;
        if (underwater) return 0x2C5BB8;
        if (n.contains("snowy_beach")) return 0xE8E4D0;
        if (n.contains("beach")) return 0xE3D59A;
        if (n.contains("stony_shore")) return 0x8A8A86;
        if (n.contains("mushroom")) return 0x9A6FA8;
        if (n.contains("badlands")) return 0xC4683A;
        if (n.contains("desert")) return 0xDCCB7E;
        if (n.contains("savanna")) return 0xA9A456;
        if (n.contains("jungle")) return 0x2E8B2E;
        if (n.contains("mangrove")) return 0x4E6B32;
        if (n.contains("swamp")) return 0x4F6A43;
        if (n.contains("cherry")) return 0xE7A9C4;
        if (n.contains("peaks") || n.contains("ice") || n.contains("frozen")) return 0xEDF2F5;
        if (n.contains("snowy") || n.contains("grove")) return 0xD7E3E3;
        if (n.contains("slopes")) return 0xC9D4D6;
        if (n.contains("stony") || n.contains("gravelly")) return 0x8C8C88;
        if (n.contains("windswept")) return 0x6D8A64;
        if (n.contains("dark_forest") || n.contains("pale")) return 0x2F5A28;
        if (n.contains("taiga")) return 0x3F6E58;
        if (n.contains("birch")) return 0x6AA35C;
        if (n.contains("forest")) return 0x3F8A3A;
        if (n.contains("meadow")) return 0x86B85C;
        if (n.contains("plains")) return 0x7DB356;
        // An unfamiliar name: snowy, dry or green by the temperatures Minecraft uses for its own biomes.
        if (temperature < 0.15F) return 0xD7E3E3;
        if (temperature >= 1.5F) return 0xBFAF62;
        return 0x6E9E52;
    }
}
