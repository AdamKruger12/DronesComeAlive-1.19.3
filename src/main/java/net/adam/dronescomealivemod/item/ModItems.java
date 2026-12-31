package net.adam.dronescomealivemod.item;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.item.drones.CreativeDroneItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DronesComeAliveMod.MOD_ID);

    public static final RegistryObject<Item> TITANIUM_ORE = ITEMS.register("titanium_ore",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> TITANIUM_INGOT = ITEMS.register("titanium_ingot",
            () -> new Item(new Item.Properties()));

    // Register your CreativeDroneItem
    public static final RegistryObject<Item> CREATIVE_DRONE_ITEM = ITEMS.register("creative_drone_item",
            () -> new CreativeDroneItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SURVEY_TABLET = ITEMS.register("survey_tablet",
            () -> new SurveyTabletItem(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
