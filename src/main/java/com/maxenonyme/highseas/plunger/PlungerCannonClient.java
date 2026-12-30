package com.maxenonyme.highseas.plunger;

import com.maxenonyme.highseas.CreateHighSeas;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class PlungerCannonClient {

    public static final PartialModel GEAR = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "block/plunger_cannon/gear"));
    public static final PartialModel ROPE_COIL = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "block/plunger_cannon/rope_coil"));

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(PlungerCannonClient::onClientSetup);
        modEventBus.addListener(PlungerCannonClient::onRegisterRenderers);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(CreateHighSeas.PLUNGER_CANNON.get(), RenderType.cutout());
            SimpleBlockEntityVisualizer
                    .builder(CreateHighSeas.PLUNGER_CANNON_BE.get())
                    .factory(PlungerCannonVisual::new)
                    .skipVanillaRender(be -> true)
                    .apply();
        });
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateHighSeas.PLUNGER_CANNON_BE.get(), PlungerCannonRenderer::new);
        event.registerEntityRenderer(CreateHighSeas.CANNON_PLUNGER.get(), CannonPlungerRenderer::new);
    }
}
