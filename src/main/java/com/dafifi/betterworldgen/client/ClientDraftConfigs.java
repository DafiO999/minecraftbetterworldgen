package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.GenerationConfig;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

public final class ClientDraftConfigs {
    private static final Map<CreateWorldScreen, GenerationConfig> DRAFTS = new WeakHashMap<>();

    private static final Set<CreateWorldScreen> SEEN = Collections.newSetFromMap(new WeakHashMap<>());

    private ClientDraftConfigs() {}

    public static GenerationConfig get(CreateWorldScreen screen) {
        synchronized (DRAFTS) {
            return DRAFTS.computeIfAbsent(screen, ignored -> PresetRepository.loadDefault()
                .map(PresetRepository.NamedPreset::config)
                .orElse(GenerationConfig.VANILLA));
        }
    }

    /** Whether the player has already chosen settings for this world, or looked at them. */
    static boolean isSeen(CreateWorldScreen screen) {
        synchronized (DRAFTS) {
            return SEEN.contains(screen);
        }
    }

    static void markSeen(CreateWorldScreen screen) {
        synchronized (DRAFTS) {
            SEEN.add(screen);
        }
    }

    public static void set(CreateWorldScreen screen, GenerationConfig config) {
        synchronized (DRAFTS) {
            DRAFTS.put(screen, config);
            SEEN.add(screen);
        }
    }
}
