package net.adam.dronescomealivemod.events;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.EntityInit;
import net.adam.dronescomealivemod.client.model.CreateDroneEntityModel;
import net.adam.dronescomealivemod.client.renderer.CreateDroneEntityRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DronesComeAliveMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityInit.CREATE_DRONE_ENTITY.get(), CreateDroneEntityRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CreateDroneEntityModel.LAYER_LOCATION, CreateDroneEntityModel::createBodyLayer);
    }

}
