package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.ServerSettings;
import com.dafifi.betterworldgen.WorldgenConfigHolder;
import com.dafifi.betterworldgen.WorldgenRuntime;
//#if MC < 1.20.5
//$$ import com.mojang.datafixers.DataFixer;
//#endif
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Lifecycle;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelSettings;
//#if MC < 26.1
import net.minecraft.world.level.levelgen.WorldOptions;
//#endif
//#if MC < 1.20.5
//$$ import net.minecraft.world.level.storage.LevelVersion;
//#endif
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PrimaryLevelData.class)
public abstract class PrimaryLevelDataMixin implements WorldgenConfigHolder {
    @Unique
    private GenerationConfig betterworldgen$config = GenerationConfig.VANILLA;

    //#if MC >= 26.1
    //$$ @Inject(method = "<init>(Lnet/minecraft/world/level/LevelSettings;Lnet/minecraft/world/level/storage/PrimaryLevelData$SpecialWorldProperty;Lcom/mojang/serialization/Lifecycle;)V", at = @At("TAIL"))
    //#else
    @Inject(method = "<init>(Lnet/minecraft/world/level/LevelSettings;Lnet/minecraft/world/level/levelgen/WorldOptions;Lnet/minecraft/world/level/storage/PrimaryLevelData$SpecialWorldProperty;Lcom/mojang/serialization/Lifecycle;)V", at = @At("TAIL"))
    //#endif
    private void betterworldgen$captureNewWorldConfig(CallbackInfo ci) {
        // This constructor is only used for brand-new worlds; loaded worlds go through parse().
        GenerationConfig pending = WorldgenRuntime.consumePendingNewWorld();
        this.betterworldgen$config = pending != null
            ? pending.withAlgorithm(GenerationConfig.ALGORITHM_CURRENT)
            : ServerSettings.newWorldConfig();
    }

    @Inject(method = "parse", at = @At("RETURN"))
    //#if MC >= 26.1
    //$$ private static <T> void betterworldgen$readConfig(Dynamic<T> root, LevelSettings settings,
        //$$ PrimaryLevelData.SpecialWorldProperty property, Lifecycle lifecycle, CallbackInfoReturnable<PrimaryLevelData> cir) {
    //#elif MC >= 1.20.5
    private static <T> void betterworldgen$readConfig(Dynamic<T> root, LevelSettings settings,
        PrimaryLevelData.SpecialWorldProperty property, WorldOptions options, Lifecycle lifecycle,
        CallbackInfoReturnable<PrimaryLevelData> cir) {
    //#else
    //$$ private static <T> void betterworldgen$readConfig(Dynamic<T> root, DataFixer fixer, int dataVersion, CompoundTag player,
        //$$ LevelSettings settings, LevelVersion version, PrimaryLevelData.SpecialWorldProperty property, WorldOptions options,
        //$$ Lifecycle lifecycle, CallbackInfoReturnable<PrimaryLevelData> cir) {
    //#endif
        GenerationConfig config = GenerationConfig.fromDynamic(root.get("BetterWorldGeneration"));
        ((WorldgenConfigHolder) cir.getReturnValue()).betterworldgen$setConfig(config);
    }

    @Inject(method = "createTag", at = @At("RETURN"))
    private void betterworldgen$writeConfig(CallbackInfoReturnable<CompoundTag> cir) {
        cir.getReturnValue().put("BetterWorldGeneration", this.betterworldgen$config.toTag());
    }

    @Override
    public GenerationConfig betterworldgen$getConfig() {
        return this.betterworldgen$config;
    }

    @Override
    public void betterworldgen$setConfig(GenerationConfig config) {
        this.betterworldgen$config = config;
    }
}
