package com.dafifi.betterworldgen.worldgen;

import com.dafifi.betterworldgen.WorldgenRuntime;

/** Added to {@code RandomState} by a mixin. */
public interface RandomStateExtension {
    WorldgenRuntime.State betterworldgen$state();

    boolean betterworldgen$isOverworld();
}
