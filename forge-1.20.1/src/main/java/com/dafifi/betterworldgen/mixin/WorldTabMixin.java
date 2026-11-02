package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.client.ClientDraftConfigs;
import com.dafifi.betterworldgen.client.WorldGenerationSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$WorldTab")
public abstract class WorldTabMixin extends GridLayoutTab {
    protected WorldTabMixin() {
        super(Component.empty());
    }

    @Inject(
        method = "<init>()V",
        at = @At("RETURN")
    )
    private void betterworldgen$addSettingsButton(CallbackInfo ci) {
        if (!(Minecraft.getInstance().screen instanceof CreateWorldScreen createWorldScreen)) return;
        ClientDraftConfigs.get(createWorldScreen);
        this.layout.addChild(
            Button.builder(Component.translatable("betterworldgen.open_settings"), button ->
                Minecraft.getInstance().setScreen(new WorldGenerationSettingsScreen(createWorldScreen)))
                .width(310)
                .build(),
            3,
            0,
            1,
            2
        );
    }
}
