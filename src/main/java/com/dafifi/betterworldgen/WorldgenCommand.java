package com.dafifi.betterworldgen;

import com.dafifi.betterworldgen.compat.Compat;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** {@code /betterworldgen info}: shows the running world's settings and a share code. */
final class WorldgenCommand {
    private WorldgenCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("betterworldgen")
            .executes(WorldgenCommand::info)
            .then(Commands.literal("info").executes(WorldgenCommand::info)));
    }

    private static int info(CommandContext<CommandSourceStack> context) {
        GenerationConfig config = BetterWorldGeneration.configOf(context.getSource().getServer());
        if (config.isVanilla()) {
            context.getSource().sendSuccess(() -> Component.translatable("betterworldgen.command.vanilla"), false);
            return 1;
        }
        context.getSource().sendSuccess(() -> Component.translatable("betterworldgen.command.header"), false);
        for (WorldgenSetting setting : WorldgenSetting.all()) {
            // Leftover designer values that a Natural world ignores would only confuse here; summary() skips them too.
            if (config.isVanilla(setting) || !config.uses(setting) || !setting.isAvailable()) continue;
            context.getSource().sendSuccess(() -> Component.literal("  ")
                .append(Component.translatable(setting.translationKey()))
                .append(": " + setting.formatDisplay(config.get(setting))), false);
        }
        String code = ShareCode.encode(config);
        context.getSource().sendSuccess(() -> Component.translatable("betterworldgen.command.code", Compat.copyableText(code)), false);
        return 1;
    }
}
