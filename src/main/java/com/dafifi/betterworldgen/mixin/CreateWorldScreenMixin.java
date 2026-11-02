package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.client.ClientDraftConfigs;
import com.mojang.serialization.Lifecycle;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
    @Inject(method = "createNewWorld", at = @At("HEAD"))
    private void betterworldgen$prepareConfig(PrimaryLevelData.SpecialWorldProperty property,
        LayeredRegistryAccess<RegistryLayer> registries, Lifecycle lifecycle, CallbackInfo ci) {
        CreateWorldScreen self = (CreateWorldScreen)(Object)this;
        WorldgenRuntime.prepareNewWorld(ClientDraftConfigs.get(self));
    }
}
