package net.adam.dronescomealivemod.item;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DronesComeAliveMod.MOD_ID);
    public static RegistryObject<CreativeModeTab> DRONE_COMES_ALIVE_TAB = CREATIVE_MODE_TABS.register("drone_comes_alive_tab" , () ->
            CreativeModeTab.builder().icon(()-> new ItemStack(ModItems.TITANIUM_INGOT.get()))
                    .title(Component.translatable("creativemodetab.dronescomealive_tab")).build());

    public static void register(IEventBus eventBus){
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
