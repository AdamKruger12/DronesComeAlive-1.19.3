package net.adam.dronescomealivemod.block;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.block.custom.DroneHubBlock;
import net.adam.dronescomealivemod.block.custom.HubModuleBlock;
import net.adam.dronescomealivemod.block.custom.OverrideModuleBlock;
import net.adam.dronescomealivemod.block.custom.TransportPipeBlock;
import net.adam.dronescomealivemod.block.custom.DroneProgrammingBenchBlock;
import net.adam.dronescomealivemod.block.custom.DroneWorkbenchBlock;
import net.adam.dronescomealivemod.block.custom.LandmarkBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneGeneratorBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneBatteryBlock;
import net.adam.dronescomealivemod.block.custom.CopperWireBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneCrusherBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneFurnaceBlock;
import net.adam.dronescomealivemod.item.ModItems;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, DronesComeAliveMod.MOD_ID);

    public static final RegistryObject<Block> TITANIUM_ORE_BLOCK = registerBlock("titanium_ore_block",
            ()-> new DropExperienceBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(5f).requiresCorrectToolForDrops(),UniformInt.of(3,6)));

    public static final RegistryObject<Block> TITANIUM_BLOCK = registerBlock("titanium_block",
            ()-> new Block(BlockBehaviour.Properties.copy(Blocks.STONE).strength(6f).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> DRONE_WORKBENCH = registerBlock("drone_workbench",
            () -> new DroneWorkbenchBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(3f)
                    .noOcclusion().lightLevel(state -> 7)));

    public static final RegistryObject<Block> DRONE_PROGRAMMING_BENCH = registerBlock("drone_programming_bench",
            () -> new DroneProgrammingBenchBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(3f)
                    .noOcclusion().lightLevel(state -> 6)));

    public static final RegistryObject<Block> LANDMARK = registerBlock("landmark",
            () -> new LandmarkBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).instabreak().noCollission()
                    .noOcclusion().lightLevel(state -> 10)));

    public static final RegistryObject<Block> DRONE_HUB = registerBlock("drone_hub",
            () -> new DroneHubBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(3f)
                    .noOcclusion().lightLevel(state -> state.getValue(DroneHubBlock.ACTIVE) ? 7 : 2)));

    public static final RegistryObject<Block> REDSTONE_GENERATOR = registerBlock("redstone_generator",
            () -> new RedstoneGeneratorBlock(BlockBehaviour.Properties.copy(Blocks.FURNACE).strength(3f)
                    .noOcclusion().lightLevel(state -> state.getValue(RedstoneGeneratorBlock.ACTIVE) ? 8 : 0)));
    public static final RegistryObject<Block> REDSTONE_BATTERY = registerBlock("redstone_battery",
            () -> new RedstoneBatteryBlock(BlockBehaviour.Properties.copy(Blocks.STONE).strength(3f).noOcclusion()));
    public static final RegistryObject<Block> REDSTONE_CRUSHER = registerBlock("redstone_crusher",
            () -> new RedstoneCrusherBlock(BlockBehaviour.Properties.copy(Blocks.FURNACE).strength(3f).noOcclusion()
                    .lightLevel(state -> state.getValue(RedstoneCrusherBlock.ACTIVE) ? 5 : 0)));
    public static final RegistryObject<Block> REDSTONE_FURNACE = registerBlock("redstone_furnace",
            () -> new RedstoneFurnaceBlock(BlockBehaviour.Properties.copy(Blocks.FURNACE).strength(3f).noOcclusion()
                    .lightLevel(state -> state.getValue(RedstoneFurnaceBlock.ACTIVE) ? 8 : 0)));
    public static final RegistryObject<Block> COPPER_WIRE = BLOCKS.register("copper_wire",
            () -> new CopperWireBlock(BlockBehaviour.Properties.of().strength(0.3f).sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final RegistryObject<Block> HUB_EXPORT_MODULE = registerBlock("hub_export_module",
            () -> new HubModuleBlock(HubModuleBlock.ModuleType.EXPORT, moduleProperties()));
    public static final RegistryObject<Block> HUB_IMPORT_MODULE = registerBlock("hub_import_module",
            () -> new HubModuleBlock(HubModuleBlock.ModuleType.IMPORT, moduleProperties()));
    public static final RegistryObject<Block> HUB_DOCK_MODULE = registerBlock("hub_dock_module",
            () -> new HubModuleBlock(HubModuleBlock.ModuleType.DOCK, moduleProperties()));
    public static final RegistryObject<Block> HUB_OVERRIDE_MODULE = registerBlock("hub_override_module",
            () -> new OverrideModuleBlock(moduleProperties()));

    public static final RegistryObject<Block> TRANSPORT_PIPE = registerBlock("transport_pipe",
            () -> new TransportPipeBlock(BlockBehaviour.Properties.copy(Blocks.GLASS).strength(0.3f).noOcclusion()
                    .lightLevel(state -> 4)));

    private static BlockBehaviour.Properties moduleProperties() {
        return BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(3f).noOcclusion()
                .lightLevel(state -> state.getValue(HubModuleBlock.CONNECTED) ? 6 : 1);
    }

    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block){
        RegistryObject<T> toReturn =  BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return  toReturn;
    }
    private static <T extends Block> void registerBlockItem(String name, RegistryObject<T> block){
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(),
                new Item.Properties()));
    }

    public static void register(IEventBus eventBus){
        BLOCKS.register(eventBus);
    }
}
