package dev.sixik.sdmal.api.content;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/**
 * Declares server commands through {@code @RegisterContent}. An implementation needs a public
 * zero-argument constructor and can contribute multiple command literals.
 */
@FunctionalInterface
public interface CommandContent {
    /**
     * Contributes command trees whenever the server rebuilds its dispatcher.
     * @param dispatcher current server dispatcher
     * @param registries registry lookup for command arguments
     * @param environment server command selection
     */
    void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registries,
                  Commands.CommandSelection environment);
}
