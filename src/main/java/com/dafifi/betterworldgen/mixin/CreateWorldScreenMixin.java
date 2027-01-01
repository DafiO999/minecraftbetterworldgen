package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.WorldgenRuntime;
import com.dafifi.betterworldgen.client.ClientDraftConfigs;
import com.dafifi.betterworldgen.client.WorldGenerationSettingsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows the World Generation screen before the first world is created from a Create World screen, then hands the chosen
 * settings to the world that the Create button is about to create. {@code onCreate()} exists with the
 * same signature in every supported version; the new world's level data is built on this thread right after.
 */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
    @Shadow
    protected abstract void onCreate();

    @Inject(method = "onCreate", at = @At("HEAD"), cancellable = true)
    private void betterworldgen$prepareConfig(CallbackInfo ci) {
        CreateWorldScreen screen = (CreateWorldScreen) (Object) this;
        if (WorldGenerationSettingsScreen.askFirst(screen, this::onCreate)) {
            ci.cancel();
            return;
        }
        WorldgenRuntime.prepareNewWorld(ClientDraftConfigs.get(screen));
    }
}
