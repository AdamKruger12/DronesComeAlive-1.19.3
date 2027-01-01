package net.adam.dronescomealivemod.events;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.EntityInit;
import net.adam.dronescomealivemod.block.entity.ModBlockEntities;
import net.adam.dronescomealivemod.client.renderer.DroneProgrammingBenchRenderer;
import net.adam.dronescomealivemod.client.renderer.LandmarkRenderer;
import net.adam.dronescomealivemod.client.renderer.RedstoneGeneratorRenderer;
import net.adam.dronescomealivemod.client.renderer.RedstoneCrusherRenderer;
import net.adam.dronescomealivemod.client.screen.DroneProgrammingScreen;
import net.adam.dronescomealivemod.client.screen.RedstoneGeneratorScreen;
import net.adam.dronescomealivemod.client.screen.RedstoneCrusherScreen;
import net.adam.dronescomealivemod.client.screen.RedstoneFurnaceScreen;
import net.adam.dronescomealivemod.menu.ModMenuTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.adam.dronescomealivemod.client.screen.ModuleFilterScreen;
import net.adam.dronescomealivemod.client.model.CreateDroneEntityModel;
import net.adam.dronescomealivemod.client.renderer.CreateDroneEntityRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = DronesComeAliveMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityInit.CREATE_DRONE_ENTITY.get(), CreateDroneEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DRONE_PROGRAMMING_BENCH.get(), DroneProgrammingBenchRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LANDMARK.get(), LandmarkRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.REDSTONE_GENERATOR.get(), RedstoneGeneratorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.REDSTONE_CRUSHER.get(), RedstoneCrusherRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenuTypes.DRONE_PROGRAMMING.get(), DroneProgrammingScreen::new);
            MenuScreens.register(ModMenuTypes.MODULE_FILTER.get(), ModuleFilterScreen::new);
            MenuScreens.register(ModMenuTypes.REDSTONE_GENERATOR.get(), RedstoneGeneratorScreen::new);
            MenuScreens.register(ModMenuTypes.REDSTONE_CRUSHER.get(), RedstoneCrusherScreen::new);
            MenuScreens.register(ModMenuTypes.REDSTONE_FURNACE.get(), RedstoneFurnaceScreen::new);
        });
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CreateDroneEntityModel.LAYER_LOCATION, CreateDroneEntityModel::createBodyLayer);
    }

}
