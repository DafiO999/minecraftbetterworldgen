package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.client.ClientDraftConfigs;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hands the chosen settings to the world that the Create button is about to create. {@code onCreate()} exists with the
 * same signature in every supported version; the new world's level data is built on this thread right after.
 */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
    @Inject(method = "onCreate", at = @At("HEAD"))
    private void betterworldgen$prepareConfig(CallbackInfo ci) {
        WorldgenRuntime.prepareNewWorld(ClientDraftConfigs.get((CreateWorldScreen) (Object) this));
    }
}
