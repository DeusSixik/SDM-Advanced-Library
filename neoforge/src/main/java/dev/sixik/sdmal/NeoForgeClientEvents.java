package dev.sixik.sdmal;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import dev.sixik.sdmal.core.content.client.ClientContentRuntime;
//? if >=1.21 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?} else {
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
//?}
//? if >=26.1
//import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
//? if >=1.21 {
/*import net.minecraftforge.fml.common.EventBusSubscriber;
 *///?} else {
import net.minecraftforge.fml.common.Mod;
//?}

/**
 * Receives client setup events without loading client classes on a dedicated server.
 */
//? if >=1.21 {
/*@EventBusSubscriber(modid = SDMAdvancedLibrary.MODID, value = Dist.CLIENT
    //? if <1.21.9
    , bus = EventBusSubscriber.Bus.MOD
)
*///?} else {
@Mod.EventBusSubscriber(modid = SDMAdvancedLibrary.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
//?}
public final class NeoForgeClientEvents {
    /**
     * Prevents instantiation of the static subscriber.
     */
    private NeoForgeClientEvents() {
    }

    /**
     * Runs shared client initialization.
     *
     * @param event client setup lifecycle event
     */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        //? if <1.21
        event.enqueueWork(dev.sixik.sdmal.content.FmlClientContent::screens);
        ClientSetup.initialize();
    }

    /**
     * Registers the receiving handler for SDMAL's clientbound play payloads.
     *
     * @param event client payload-handler registration event
     */
    //? if >=26.1 {
    /*@SubscribeEvent
    public static void onClientPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(dev.sixik.sdmal.core.network.NetworkPayload.TYPE,
                dev.sixik.sdmal.network.NeoForgeNetwork::receive);
    }
    *///?}

    /**
     * Installs indexed entity renderers during the native client event.
     *
     * @param event renderer registration lifecycle
     */
    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        dev.sixik.sdmal.content.FmlClientContent.renderers(event);
    }

    /**
     * Installs indexed screens through NeoForge's dedicated screen-registration phase.
     *
     * @param event menu-screen registration lifecycle
     */
    //? if >=1.21 {
    /*@SubscribeEvent
    public static void onScreens(RegisterMenuScreensEvent event) {
        dev.sixik.sdmal.content.FmlClientContent.screens(event);
    }
    *///?}

    /**
     * @param event client control setup event
     */
    @SubscribeEvent
    public static void onKeyMappings(RegisterKeyMappingsEvent event) {
        ClientContentRuntime.registration().enlistKeyMappings(event::register);
    }

    /**
     * @param event client particle provider registration event
     */
    @SubscribeEvent
    public static void onParticleProviders(RegisterParticleProvidersEvent event) {
        ClientContentRuntime.registration().enlistParticleProviders((type, factory) ->
                event.registerSpriteSet(type, factory::apply));
    }
}
