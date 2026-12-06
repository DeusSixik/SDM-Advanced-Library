package dev.sixik.sdmal.content;

import dev.sixik.sdmal.core.content.client.ClientContentRuntime;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
*///?} else {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
//?}

/**
 * Physical-client automatic screen and renderer bindings for Fabric.
 */
public final class FabricClientContent {
    /**
     * Prevents construction.
     */
    private FabricClientContent() {}

    /**
     * Registers client factories after Fabric's common content initialization has completed.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void initialize() {
        var registration = ClientContentRuntime.registration();
        //? if >=26.1 {
        /*registration.enlistKeyMappings(KeyMappingHelper::registerKeyMapping);
        registration.enlistParticleProviders((type, factory) -> ParticleProviderRegistry.getInstance().register(
                type, (ParticleProviderRegistry.PendingParticleProvider<net.minecraft.core.particles.SimpleParticleType>) factory::apply));
        *///?} else {
        registration.enlistKeyMappings(KeyBindingHelper::registerKeyBinding);
        registration.enlistParticleProviders((type, factory) -> ParticleFactoryRegistry.getInstance().register(
                type, (ParticleFactoryRegistry.PendingParticleFactory<net.minecraft.core.particles.SimpleParticleType>) factory::apply));
        //?}
        registration.enlistScreens((type, factory) -> MenuScreens.<AbstractContainerMenu, AbstractContainerScreen<AbstractContainerMenu>>register((MenuType<AbstractContainerMenu>) type,
                factory::create));
        registration.enlistRenderers((type, factory) -> EntityRendererRegistry.register((net.minecraft.world.entity.EntityType) type,
                (net.minecraft.client.renderer.entity.EntityRendererProvider) factory));
    }
}
