package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.GenerationConfig;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

public final class ClientDraftConfigs {
    private static final Map<CreateWorldScreen, GenerationConfig> DRAFTS = new WeakHashMap<>();

    private ClientDraftConfigs() {}

    public static GenerationConfig get(CreateWorldScreen screen) {
        synchronized (DRAFTS) {
            return DRAFTS.computeIfAbsent(screen, ignored -> PresetRepository.loadDefault()
                .map(PresetRepository.NamedPreset::config)
                .orElse(GenerationConfig.VANILLA));
        }
    }

    public static void set(CreateWorldScreen screen, GenerationConfig config) {
        synchronized (DRAFTS) {
            DRAFTS.put(screen, config);
        }
    }
}
