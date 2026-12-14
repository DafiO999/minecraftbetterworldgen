package com.dafifi.betterworldgen.mixin;

import com.dafifi.betterworldgen.client.ClientDraftConfigs;
import com.dafifi.betterworldgen.client.WorldGenerationSettingsScreen;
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
    //#if MC >= 26.4
    //$$ // Minecraft 26.4 moved the tab title out of GridLayoutTab.
    //$$ protected WorldTabMixin() {
    //$$     super();
    //$$ }
    //#else
    protected WorldTabMixin(Component title) {
        super(title);
    }
    //#endif

    @Inject(
        method = "<init>(Lnet/minecraft/client/gui/screens/worldselection/CreateWorldScreen;)V",
        at = @At("RETURN")
    )
    private void betterworldgen$addSettingsButton(CreateWorldScreen createWorldScreen, CallbackInfo ci) {
        ClientDraftConfigs.get(createWorldScreen);
        this.layout.addChild(
            Button.builder(Component.translatable("betterworldgen.open_settings"), button ->
                WorldGenerationSettingsScreen.open(createWorldScreen))
                .width(310)
                .build(),
            3,
            0,
            1,
            2
        );
    }
}
