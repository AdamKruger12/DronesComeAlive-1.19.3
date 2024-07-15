package net.adam.dronescomealivemod.item;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.EntityInit;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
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

    public static final RegistryObject<ForgeSpawnEggItem> CREATE_DRONE_SPAWN_TEST_EGG = ITEMS.register("create_drone_spawn_egg",
            () -> new ForgeSpawnEggItem(EntityInit.CREATE_DRONE_ENTITY, 0xF0ABD1, 0xAE4C82, new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
