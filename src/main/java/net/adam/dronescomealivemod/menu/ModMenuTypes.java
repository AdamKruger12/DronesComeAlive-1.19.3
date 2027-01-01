package net.adam.dronescomealivemod.menu;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, DronesComeAliveMod.MOD_ID);

    public static final RegistryObject<MenuType<DroneProgrammingMenu>> DRONE_PROGRAMMING =
            MENUS.register("drone_programming", () -> IForgeMenuType.create(DroneProgrammingMenu::new));

    public static final RegistryObject<MenuType<ModuleFilterMenu>> MODULE_FILTER =
            MENUS.register("module_filter", () -> IForgeMenuType.create(ModuleFilterMenu::new));

    public static final RegistryObject<MenuType<RedstoneGeneratorMenu>> REDSTONE_GENERATOR =
            MENUS.register("redstone_generator", () -> IForgeMenuType.create(RedstoneGeneratorMenu::new));

    public static final RegistryObject<MenuType<RedstoneCrusherMenu>> REDSTONE_CRUSHER =
            MENUS.register("redstone_crusher", () -> IForgeMenuType.create(RedstoneCrusherMenu::new));

    public static final RegistryObject<MenuType<RedstoneFurnaceMenu>> REDSTONE_FURNACE =
            MENUS.register("redstone_furnace", () -> IForgeMenuType.create(RedstoneFurnaceMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
