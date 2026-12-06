package dev.sixik.sdmal.impl.event;

import dev.sixik.sdmal.SDMAdvancedLibrary;
import dev.sixik.sdmal.api.event.ServerEvents;
import dev.sixik.sdmal.api.recipes.minecraft.ServerRecipes;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Tests lifecycle publication and its ordering relative to the native reload. */
class MinecraftEventHooksTest {
    /**
     * The reload event sees the refreshed recipe snapshot and runs before the returned future finishes.
     */
    @Test
    void reload_success_refreshesBeforePublishing() {
        var server = mock(MinecraftServer.class);
        var recipes = mock(ServerRecipes.class);
        var nativeReload = new CompletableFuture<Void>();
        var calls = new AtomicInteger();
        doAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return null;
        }).when(server).execute(any(Runnable.class));

        try (var subscription = SDMAdvancedLibrary.BUS.subscribe(ServerEvents.DatapacksReloaded.class, event -> {
            assertSame(server, event.server());
            verify(recipes).refresh();
            calls.incrementAndGet();
        })) {
            var reload = MinecraftEventHooks.afterDatapackReload(nativeReload, server, recipes);
            assertFalse(reload.isDone());
            verifyNoInteractions(recipes);
            nativeReload.complete(null);
            reload.join();
            assertEquals(1, calls.get());
        }
    }

    /** A failed native reload leaves the recipe service alone and emits no success event. */
    @Test
    void reload_failure_skipsRecipeRefreshAndNotification() {
        var server = mock(MinecraftServer.class);
        var recipes = mock(ServerRecipes.class);
        var failure = new IllegalStateException("invalid pack");

        try (var subscription = SDMAdvancedLibrary.BUS.subscribe(ServerEvents.DatapacksReloaded.class,
                event -> fail("Failed reload emitted a success event"))) {
            var reload = MinecraftEventHooks.afterDatapackReload(CompletableFuture.failedFuture(failure), server, recipes);
            assertSame(failure, assertThrows(CompletionException.class, reload::join).getCause());
            verifyNoInteractions(server, recipes);
        }
    }

    /** A listener runtime exception cannot prevent Minecraft from continuing shutdown. */
    @Test
    void post_listenerThrows_returnsToMinecraft() {
        var server = mock(MinecraftServer.class);
        var calls = new AtomicInteger();
        try (var subscription = SDMAdvancedLibrary.BUS.subscribe(ServerEvents.Stopping.class, event -> {
            assertSame(server, event.server());
            calls.incrementAndGet();
            throw new IllegalStateException("listener failure");
        })) {
            assertDoesNotThrow(() -> MinecraftEventHooks.post(new ServerEvents.Stopping(server)));
            assertEquals(1, calls.get());
        }
    }
}
