package net.adam.dronescomealivemod.item;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, DronesComeAliveMod.MOD_ID);

    public static final RegistryObject<RecipeSerializer<ShapedRecipe>> CRUSHER_CRAFTING =
            SERIALIZERS.register("crusher_crafting", CrusherCraftingRecipe.Serializer::new);

    public static void register(IEventBus eventBus) {
        SERIALIZERS.register(eventBus);
    }
}
