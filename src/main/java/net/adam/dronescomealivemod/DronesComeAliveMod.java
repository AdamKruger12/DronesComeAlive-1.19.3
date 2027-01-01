package net.adam.dronescomealivemod;

import com.mojang.logging.LogUtils;
import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.entity.ModBlockEntities;
import net.adam.dronescomealivemod.menu.ModMenuTypes;
import net.adam.dronescomealivemod.sound.ModSounds;
import net.adam.dronescomealivemod.item.ModCreativeModeTabs;
import net.adam.dronescomealivemod.item.ModItems;
import net.adam.dronescomealivemod.item.ModRecipes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(DronesComeAliveMod.MOD_ID)
public class DronesComeAliveMod {
    public static final String MOD_ID = "dronescomealivemod";//very important and should not change!
    private static final Logger LOGGER = LogUtils.getLogger();

    public DronesComeAliveMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModCreativeModeTabs.register(modEventBus);
        ModItems.register(modEventBus);
        ModRecipes.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModSounds.register(modEventBus);
        EntityInit.EntityTypes.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreative);

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SEARCH) {
            event.accept(ModItems.TITANIUM_ORE);
            event.accept(ModItems.TITANIUM_INGOT);
            event.accept(ModBlocks.TITANIUM_ORE_BLOCK);
            event.accept(ModBlocks.TITANIUM_BLOCK);
            event.accept(ModItems.CREATIVE_DRONE_ITEM);
            event.accept(ModBlocks.DRONE_WORKBENCH);
            event.accept(ModBlocks.DRONE_PROGRAMMING_BENCH);
            event.accept(ModBlocks.LANDMARK);
            event.accept(ModBlocks.DRONE_HUB);
            event.accept(ModBlocks.HUB_DOCK_MODULE);
            event.accept(ModBlocks.HUB_EXPORT_MODULE);
            event.accept(ModBlocks.HUB_IMPORT_MODULE);
            event.accept(ModBlocks.HUB_OVERRIDE_MODULE);
            event.accept(ModBlocks.TRANSPORT_PIPE);
            event.accept(ModItems.SURVEY_TABLET);
            event.accept(ModItems.ENGINEERING_HAMMER);
            event.accept(ModItems.ENGINEERING_SCISSORS);
            event.accept(ModItems.COPPER_SHEET);
            event.accept(ModItems.COPPER_WIRE);
            event.accept(ModItems.COPPER_COIL);
            event.accept(ModBlocks.REDSTONE_GENERATOR);
            event.accept(ModBlocks.REDSTONE_BATTERY);
            event.accept(ModBlocks.REDSTONE_CRUSHER);
            event.accept(ModBlocks.REDSTONE_FURNACE);
            event.accept(ModItems.CRUSHER_CORE);
            event.accept(ModItems.COPPER_DUST);
            event.accept(ModItems.IRON_DUST);
            event.accept(ModItems.GOLD_DUST);
            event.accept(ModItems.TITANIUM_DUST);
        }

        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ModBlocks.TITANIUM_ORE_BLOCK);
            event.accept(ModBlocks.TITANIUM_BLOCK);
        }

        if (event.getTab() == ModCreativeModeTabs.DRONE_COMES_ALIVE_TAB.get()) {
            event.accept(ModItems.TITANIUM_ORE);
            event.accept(ModItems.TITANIUM_INGOT);
            event.accept(ModBlocks.TITANIUM_ORE_BLOCK);
            event.accept(ModBlocks.TITANIUM_BLOCK);
            event.accept(ModItems.CREATIVE_DRONE_ITEM);
            event.accept(ModBlocks.DRONE_WORKBENCH);
            event.accept(ModBlocks.DRONE_PROGRAMMING_BENCH);
            event.accept(ModBlocks.LANDMARK);
            event.accept(ModBlocks.DRONE_HUB);
            event.accept(ModBlocks.HUB_DOCK_MODULE);
            event.accept(ModBlocks.HUB_EXPORT_MODULE);
            event.accept(ModBlocks.HUB_IMPORT_MODULE);
            event.accept(ModBlocks.HUB_OVERRIDE_MODULE);
            event.accept(ModBlocks.TRANSPORT_PIPE);
            event.accept(ModItems.ENGINEERING_HAMMER);
            event.accept(ModItems.ENGINEERING_SCISSORS);
            event.accept(ModItems.COPPER_SHEET);
            event.accept(ModItems.COPPER_WIRE);
            event.accept(ModItems.COPPER_COIL);
            event.accept(ModBlocks.REDSTONE_GENERATOR);
            event.accept(ModBlocks.REDSTONE_BATTERY);
            event.accept(ModBlocks.REDSTONE_CRUSHER);
            event.accept(ModBlocks.REDSTONE_FURNACE);
            event.accept(ModItems.CRUSHER_CORE);
            event.accept(ModItems.COPPER_DUST);
            event.accept(ModItems.IRON_DUST);
            event.accept(ModItems.GOLD_DUST);
            event.accept(ModItems.TITANIUM_DUST);
            event.accept(ModItems.SURVEY_TABLET);
        }
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
        }
    }
}
