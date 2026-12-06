package dev.sixik.sdmal.impl.event;

import dev.sixik.sdmal.SDMAdvancedLibrary;
import dev.sixik.sdmal.api.event.ServerEvents;
import dev.sixik.sdmal.api.recipes.minecraft.ServerRecipes;
import net.minecraft.server.MinecraftServer;

import java.util.concurrent.CompletableFuture;

/** Publishes Minecraft notifications inside lifecycle callbacks. */
public final class MinecraftEventHooks {
    /** Prevents instantiation of this utility class. */
    private MinecraftEventHooks() {
    }

    /**
     * Refreshes SDMAL recipes and delivers the event once the native reload succeeds.
     * Both actions run on the server thread and finish before the returned future completes.
     *
     * @param reload native datapack reload future
     * @param server server that applied the reload and owns the recipe snapshot
     * @param recipes per-server recipe service
     * @return future covering the reload, recipe refresh and notification
     */
    public static CompletableFuture<Void> afterDatapackReload(CompletableFuture<Void> reload, MinecraftServer server,
                                                              ServerRecipes recipes) {
        return reload.thenRunAsync(() -> {
            recipes.refresh();
            post(new ServerEvents.DatapacksReloaded(server));
        }, server);
    }

    /**
     * Delivers a notification synchronously and logs listener runtime exceptions so Minecraft can
     * continue the lifecycle operation.
     *
     * @param event lifecycle notification to publish
     */
    public static void post(Object event) {
        try {
            SDMAdvancedLibrary.BUS.post(event);
        } catch (RuntimeException exception) {
            SDMAdvancedLibrary.LOGGER.error("Listener failed for {}", event.getClass().getName(), exception);
        }
    }
}
