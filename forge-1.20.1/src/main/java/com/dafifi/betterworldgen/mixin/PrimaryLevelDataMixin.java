package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.GenerationConfig;
import com.dafifi.betterworldgen.WorldgenConfigHolder;
import com.dafifi.betterworldgen.WorldgenRuntime;
import com.mojang.datafixers.DataFixer;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Lifecycle;
import javax.annotation.Nullable;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.LevelVersion;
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

    @Inject(method = "<init>(Lnet/minecraft/world/level/LevelSettings;Lnet/minecraft/world/level/levelgen/WorldOptions;Lnet/minecraft/world/level/storage/PrimaryLevelData$SpecialWorldProperty;Lcom/mojang/serialization/Lifecycle;)V", at = @At("TAIL"))
    private void betterworldgen$captureNewWorldConfig(LevelSettings settings, WorldOptions options,
        PrimaryLevelData.SpecialWorldProperty property, Lifecycle lifecycle, CallbackInfo ci) {
        this.betterworldgen$config = WorldgenRuntime.consumePendingNewWorld();
    }

    @Inject(method = "parse", at = @At("RETURN"))
    private static <T> void betterworldgen$readConfig(Dynamic<T> root, DataFixer fixerUpper,
        int playerDataVersion, @Nullable CompoundTag loadedPlayerTag, LevelSettings settings,
        LevelVersion levelVersion,
        PrimaryLevelData.SpecialWorldProperty property, WorldOptions options, Lifecycle lifecycle,
        CallbackInfoReturnable<PrimaryLevelData> cir) {
        GenerationConfig config = GenerationConfig.fromDynamic(root.get("BetterWorldGeneration"));
        ((WorldgenConfigHolder)cir.getReturnValue()).betterworldgen$setConfig(config);
    }

    @Inject(method = "createTag", at = @At("RETURN"))
    private void betterworldgen$writeConfig(RegistryAccess registries, @Nullable CompoundTag player,
        CallbackInfoReturnable<CompoundTag> cir) {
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
