package net.adam.dronescomealivemod.datagen;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.item.ModItems;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;

import java.util.Set;

public class ModBlockLootTables extends BlockLootSubProvider {
    protected ModBlockLootTables() {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    protected void generate() {
        dropSelf(ModBlocks.TITANIUM_BLOCK.get());
        dropSelf(ModBlocks.DRONE_WORKBENCH.get());
        dropSelf(ModBlocks.DRONE_PROGRAMMING_BENCH.get());
        dropSelf(ModBlocks.LANDMARK.get());
        dropSelf(ModBlocks.DRONE_HUB.get());
        dropSelf(ModBlocks.HUB_EXPORT_MODULE.get());
        dropSelf(ModBlocks.HUB_IMPORT_MODULE.get());
        dropSelf(ModBlocks.HUB_DOCK_MODULE.get());
        dropSelf(ModBlocks.HUB_OVERRIDE_MODULE.get());
        dropSelf(ModBlocks.TRANSPORT_PIPE.get());
        dropSelf(ModBlocks.REDSTONE_GENERATOR.get());
        dropSelf(ModBlocks.REDSTONE_BATTERY.get());
        dropSelf(ModBlocks.REDSTONE_CRUSHER.get());
        dropSelf(ModBlocks.REDSTONE_FURNACE.get());
        dropSelf(ModBlocks.COPPER_WIRE.get());

        add(ModBlocks.TITANIUM_ORE_BLOCK.get(), (block )-> createOreDrop(ModBlocks.TITANIUM_ORE_BLOCK.get(), ModItems.TITANIUM_ORE.get()));
        //TODO:add deeplslate and nether entries here
    }

    @Override
    protected Iterable<Block> getKnownBlocks(){
        return ModBlocks.BLOCKS.getEntries().stream().map(RegistryObject::get)::iterator;
    }
}
