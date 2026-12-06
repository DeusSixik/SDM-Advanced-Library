package dev.sixik.sdmal.impl.mixin.client.lifecycle;

import dev.sixik.sdmal.api.event.client.ClientEvents;
import dev.sixik.sdmal.impl.event.MinecraftEventHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ResourceLoadStateTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bridges successful client resource loads to the SDMAL event bus. */
@Mixin(ResourceLoadStateTracker.class)
public abstract class Mixin$Events$ResourceLoadStateTracker {
    /**
     * Publishes after Minecraft marks the load complete on the client thread.
     *
     * @param callback native reload completion callback
     */
    @Inject(method = "finishReload", at = @At("TAIL"))
    private void sdmal$resourcesReloaded(CallbackInfo callback) {
        MinecraftEventHooks.post(new ClientEvents.ResourcesReloaded(Minecraft.getInstance()));
    }
}
