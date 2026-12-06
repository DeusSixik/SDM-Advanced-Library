package dev.sixik.sdmal.impl.mixin.lifecycle;

import dev.sixik.sdmal.api.event.ServerEvents;
import dev.sixik.sdmal.api.recipes.minecraft.ServerRecipes;
import dev.sixik.sdmal.core.recipes.ServerRecipeAccess;
import dev.sixik.sdmal.impl.event.MinecraftEventHooks;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

/**
 * Bridges server lifecycle events and keeps the per-server recipe service in sync.
 */
@Mixin(MinecraftServer.class)
public abstract class Mixin$Lifecycle$MinecraftServer implements ServerRecipeAccess {
    /**
     * Exact-server service; no global server reference or cross-world static cache is used.
     */
    @Unique
    private final ServerRecipes sdmal$recipeManager = new ServerRecipes((MinecraftServer) (Object) this);

    /**
     * @return prepared recipe service for this server instance
     */
    @Override
    public ServerRecipes sdmal$recipes() {
        return sdmal$recipeManager;
    }

    /**
     * Publishes after successful server initialization and status setup, before ticking starts.
     *
     * @param callback native server loop callback
     */
    //? if >=1.19.3 {
    @Inject(method = "runServer", at = @At(value = "FIELD", ordinal = 0,
            target = "Lnet/minecraft/server/MinecraftServer;status:Lnet/minecraft/network/protocol/status/ServerStatus;",
            shift = At.Shift.AFTER))
    //?} else {
    /*@Inject(method = "runServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;updateStatusIcon(Lnet/minecraft/network/protocol/status/ServerStatus;)V",
            shift = At.Shift.AFTER))
    *///?}
    private void sdmal$serverStarted(CallbackInfo callback) {
        MinecraftEventHooks.post(new ServerEvents.Started((MinecraftServer) (Object) this));
    }

    /**
     * Initializes/refreshes a changed native manager before any world ECS jobs begin.
     *
     * @param callback native tick callback
     */
    @Inject(method = "tickServer", at = @At("HEAD"))
    private void sdmal$prepareRecipes(CallbackInfo callback) {
        sdmal$recipeManager.refreshIfChanged();
    }

    /**
     * Makes the reload future include owner-thread snapshot publication and the reload event. Failed
     * native reloads skip this step, while adapter failures propagate through the returned future.
     *
     * @param callback native reload future
     */
    @Inject(method = "reloadResources", at = @At("RETURN"), cancellable = true)
    private void sdmal$reloadRecipes(CallbackInfoReturnable<CompletableFuture<Void>> callback) {
        var server = (MinecraftServer) (Object) this;
        callback.setReturnValue(MinecraftEventHooks.afterDatapackReload(callback.getReturnValue(), server, sdmal$recipeManager));
    }

    /**
     * Publishes before shutdown cleanup and then invalidates recipe generation checks.
     *
     * @param callback server shutdown callback
     */
    @Inject(method = "stopServer", at = @At("HEAD"))
    private void sdmal$serverStopping(CallbackInfo callback) {
        MinecraftEventHooks.post(new ServerEvents.Stopping((MinecraftServer) (Object) this));
        sdmal$recipeManager.close();
    }
}
