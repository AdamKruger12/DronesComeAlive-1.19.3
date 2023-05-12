package net.adam.dronescomealivemod.worldgen;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public class ModConfiguredFeatures {
    //public static final ResourceKey<ConfiguredFeature<?,?>>

    public static void bootstrap(BootstapContext<ConfiguredFeature<?,?>>context){
        //register generated items here
    }

    public static ResourceKey<ConfiguredFeature<?,?>> registerKey(String name){
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation(DronesComeAliveMod.MOD_ID,name));
    }

    private static <FC extends FeatureConfiguration, F extends Feature<FC>>void register(BootstapContext<ConfiguredFeature<?,?>> context, ResourceKey<ConfiguredFeature<?,?>> key, F feature, FC configuration){
        context.register(key, new ConfiguredFeature<FeatureConfiguration, Feature>(feature, configuration));
    }
}
