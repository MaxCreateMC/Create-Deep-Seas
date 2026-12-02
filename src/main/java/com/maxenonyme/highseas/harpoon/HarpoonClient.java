package com.maxenonyme.highseas.harpoon;

import com.maxenonyme.highseas.CreateHighSeas;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class HarpoonClient {

    public static final PartialModel GEAR = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "block/harpoon_launcher/gear"));
    public static final PartialModel ROPE_COIL = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "block/harpoon_launcher/rope_coil"));

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(HarpoonClient::onClientSetup);
        modEventBus.addListener(HarpoonClient::onRegisterRenderers);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(CreateHighSeas.HARPOON_LAUNCHER.get(), RenderType.cutout());
            SimpleBlockEntityVisualizer
                    .builder(CreateHighSeas.HARPOON_LAUNCHER_BE.get())
                    .factory(HarpoonLauncherVisual::new)
                    .skipVanillaRender(be -> true)
                    .apply();
        });
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateHighSeas.HARPOON_LAUNCHER_BE.get(), HarpoonLauncherRenderer::new);
        event.registerEntityRenderer(CreateHighSeas.HARPOON_PLUNGER.get(), HarpoonPlungerRenderer::new);
    }
}
