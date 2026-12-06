package dev.sixik.sdmal.api.event;

import dev.sixik.sdmal.SDMAdvancedLibrary;
import net.minecraft.server.MinecraftServer;

/**
 * Events published on {@link SDMAdvancedLibrary#BUS} for dedicated and integrated servers.
 */
public final class ServerEvents {
    /**
     * Prevents instantiation of this holder.
     */
    private ServerEvents() {
    }

    /**
     * Fired on the server thread after successful initialization, before the first server tick.
     *
     * @param server initialized server with loaded worlds
     */
    public record Started(MinecraftServer server) {
    }

    /**
     * Fired when server shutdown enters Minecraft's common save and cleanup path.
     * This path can also run during cleanup after a failed startup.
     *
     * @param server server being shut down
     */
    public record Stopping(MinecraftServer server) {
    }

    /**
     * Fired on the server thread after a successful server datapack reload and recipe snapshot refresh.
     * Initial world loading is reported by {@link Started}.
     *
     * @param server server that applied the new datapack data
     */
    public record DatapacksReloaded(MinecraftServer server) {
    }
}
