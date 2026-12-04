//#if MC >= 26.3
//$$ package com.dafifi.betterworldgen.worldgen;

//$$ import static org.junit.jupiter.api.Assertions.assertFalse;
//$$ import static org.junit.jupiter.api.Assertions.assertTrue;

//$$ import java.util.List;
//$$ import net.minecraft.core.registries.Registries;
//$$ import net.minecraft.resources.Identifier;
//$$ import net.minecraft.resources.ResourceKey;
//$$ import org.junit.jupiter.api.Test;

//$$ /**
 //$$ * Minecraft 26.3+: NoiseRouterMixin sees the climate sampler of every dimension's router, so the climate controls must
 //$$ * recognise the Overworld's, including when a world generation mod puts its own files in between, and leave the rest
 //$$ * alone. Density functions are modelled as small trees shaped like the mods' and vanilla's data: a named reference to
 //$$ * one function, or an inline function with inputs.
 //$$ */
//$$ class OverworldClimateTest {
    //$$ /** A density function: {@code key} is set for a named reference, whose only input is the function it names. */
    //$$ private record Fn(ResourceKey<?> key, List<Fn> inputs) {}

    //$$ private static Fn ref(String id, Fn target) {
        //$$ return new Fn(ResourceKey.create(Registries.DENSITY_FUNCTION, Identifier.parse(id)), List.of(target));
    //$$ }

    //$$ private static Fn inline(Fn... inputs) {
        //$$ return new Fn(null, List.of(inputs));
    //$$ }

    //$$ private static final Fn CONSTANT = inline();
    //$$ private static final Fn SHIFT = ref("minecraft:shift_x", inline());

    //$$ /** Vanilla's {@code noise} function with its shift inputs, as in overworld/temperature.json. */
    //$$ private static Fn noise() {
        //$$ return inline(SHIFT, SHIFT, CONSTANT);
    //$$ }

    //$$ private static Fn add(Fn a, Fn b) {
        //$$ return inline(a, b);
    //$$ }

    //$$ private static boolean climate(Fn... routerInputs) {
        //$$ for (Fn input : routerInputs) {
            //$$ if (OverworldHooks.reachesOverworldClimate(input, Fn::key, (fn, visit) -> fn.inputs().forEach(visit),
                //$$ OverworldHooks.CLIMATE_SEARCH_DEPTH)) return true;
        //$$ }
        //$$ return false;
    //$$ }

    //$$ @Test
    //$$ void vanillaOverworldPresets() {
        //$$ // overworld and amplified read overworld/*, large_biomes reads overworld_large_biomes/*.
        //$$ for (String set : new String[] {"overworld", "overworld_large_biomes"}) {
            //$$ assertTrue(climate(ref("minecraft:" + set + "/temperature", noise()), ref("minecraft:" + set + "/vegetation", noise()),
                //$$ ref("minecraft:" + set + "/continents", inline(noise()))), set);
        //$$ }
    //$$ }

    //$$ @Test
    //$$ void terralithShapedRouter() {
        //$$ // Terralith 2.6.2: every router input is overworld/noise_router/<input> = add(0, <vanilla function>); continents
        //$$ // leads to its own effective_continentalness spline over overworld/continents.
        //$$ Fn temperature = ref("minecraft:overworld/noise_router/temperature", add(CONSTANT, ref("minecraft:overworld/temperature", noise())));
        //$$ Fn vegetation = ref("minecraft:overworld/noise_router/vegetation", add(CONSTANT, ref("minecraft:overworld/vegetation", noise())));
        //$$ Fn continents = ref("minecraft:overworld/noise_router/continents", add(CONSTANT,
            //$$ ref("minecraft:overworld/effective_continentalness", inline(ref("minecraft:overworld/continents", inline(noise()))))));
        //$$ assertTrue(climate(temperature, vegetation, continents));
        //$$ // Each input on its own is enough, as is the layer below the router files.
        //$$ assertTrue(climate(temperature));
        //$$ assertTrue(climate(continents));
        //$$ assertTrue(climate(add(CONSTANT, ref("minecraft:overworld/vegetation", noise()))));
    //$$ }

    //$$ @Test
    //$$ void tectonicShapedRouter() {
        //$$ // Tectonic 3.0.28: continents is add(tectonic:noise/full_continents, 0), which never reaches vanilla's
        //$$ // continentalness. Temperature and vegetation go through the router files to vanilla's keys, which Tectonic
        //$$ // overrides with add(0, tectonic:__constants/noise/...).
        //$$ Fn continents = ref("minecraft:overworld/noise_router/continents", add(ref("tectonic:noise/full_continents", inline(noise())), CONSTANT));
        //$$ Fn temperature = ref("minecraft:overworld/noise_router/temperature", add(CONSTANT,
            //$$ ref("minecraft:overworld/temperature", add(CONSTANT, ref("tectonic:__constants/noise/temperature", noise())))));
        //$$ Fn vegetation = ref("minecraft:overworld/noise_router/vegetation", add(CONSTANT,
            //$$ ref("minecraft:overworld/vegetation", add(CONSTANT, ref("tectonic:__constants/noise/vegetation", noise())))));
        //$$ assertTrue(climate(continents, temperature, vegetation));
        //$$ // Without the router files: router -> add -> overworld/temperature.
        //$$ assertTrue(climate(add(ref("tectonic:noise/full_continents", noise()), CONSTANT), add(CONSTANT,
            //$$ ref("minecraft:overworld/temperature", noise()))));
    //$$ }

    //$$ @Test
    //$$ void netherAndEndAreLeftAlone() {
        //$$ // Vanilla's Nether: inline nether/temperature and nether/vegetation noises with zero shifts, zero continents.
        //$$ assertFalse(climate(inline(CONSTANT, CONSTANT, CONSTANT), inline(CONSTANT, CONSTANT, CONSTANT), CONSTANT));
        //$$ // Vanilla's End: zero climate.
        //$$ assertFalse(climate(CONSTANT, CONSTANT, CONSTANT));
    //$$ }

    //$$ @Test
    //$$ void moddedNetherIsLeftAlone() {
        //$$ Fn netherNoise = ref("incendium:nether/temperature", add(CONSTANT, ref("incendium:noise/heat", noise())));
        //$$ assertFalse(climate(netherNoise, ref("incendium:nether/vegetation", noise()), ref("minecraft:zero", CONSTANT)));
        //$$ // Other Overworld functions and look-alike keys from other namespaces do not count.
        //$$ assertFalse(climate(ref("minecraft:overworld/erosion", noise()), ref("minecraft:overworld/ridges", noise())));
        //$$ assertFalse(climate(ref("example:overworld/temperature", noise()), ref("example:overworld/noise_router/temperature", noise())));
    //$$ }

    //$$ @Test
    //$$ void searchIsBounded() {
        //$$ Fn deep = ref("minecraft:overworld/temperature", noise());
        //$$ for (int i = 0; i < OverworldHooks.CLIMATE_SEARCH_DEPTH; i++) deep = add(CONSTANT, deep);
        //$$ assertTrue(climate(deep));
        //$$ assertFalse(climate(add(CONSTANT, deep)));
    //$$ }
//$$ }
//#endif
