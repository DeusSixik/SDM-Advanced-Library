package dev.sixik.sdmal.api.event.client;

import dev.sixik.sdmal.SDMAdvancedLibrary;
import net.minecraft.client.Minecraft;

/**
 * Client resource events published on {@link SDMAdvancedLibrary#BUS}.
 */
public final class ClientEvents {
    /**
     * Prevents instantiation of this holder.
     */
    private ClientEvents() {
    }

    /**
     * Fired on the client thread after successfully applying resource packs, including the initial
     * load. A successful recovery load also fires this event with the resources that were applied.
     *
     * @param client client that applied the resources
     */
    public record ResourcesReloaded(Minecraft client) {
    }
}
