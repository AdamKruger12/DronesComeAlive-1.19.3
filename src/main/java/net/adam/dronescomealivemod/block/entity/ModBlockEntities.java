package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.block.ModBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, DronesComeAliveMod.MOD_ID);

    @SuppressWarnings("DataFlowIssue") // The data fixer type may be null for mod block entities.
    public static final RegistryObject<BlockEntityType<DroneProgrammingBenchBlockEntity>> DRONE_PROGRAMMING_BENCH =
            BLOCK_ENTITY_TYPES.register("drone_programming_bench", () -> BlockEntityType.Builder
                    .of(DroneProgrammingBenchBlockEntity::new, ModBlocks.DRONE_PROGRAMMING_BENCH.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<LandmarkBlockEntity>> LANDMARK =
            BLOCK_ENTITY_TYPES.register("landmark", () -> BlockEntityType.Builder
                    .of(LandmarkBlockEntity::new, ModBlocks.LANDMARK.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<DroneHubBlockEntity>> DRONE_HUB =
            BLOCK_ENTITY_TYPES.register("drone_hub", () -> BlockEntityType.Builder
                    .of(DroneHubBlockEntity::new, ModBlocks.DRONE_HUB.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<RedstoneGeneratorBlockEntity>> REDSTONE_GENERATOR =
            BLOCK_ENTITY_TYPES.register("redstone_generator", () -> BlockEntityType.Builder
                    .of(RedstoneGeneratorBlockEntity::new, ModBlocks.REDSTONE_GENERATOR.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<RedstoneBatteryBlockEntity>> REDSTONE_BATTERY =
            BLOCK_ENTITY_TYPES.register("redstone_battery", () -> BlockEntityType.Builder
                    .of(RedstoneBatteryBlockEntity::new, ModBlocks.REDSTONE_BATTERY.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<RedstoneCrusherBlockEntity>> REDSTONE_CRUSHER =
            BLOCK_ENTITY_TYPES.register("redstone_crusher", () -> BlockEntityType.Builder
                    .of(RedstoneCrusherBlockEntity::new, ModBlocks.REDSTONE_CRUSHER.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<RedstoneFurnaceBlockEntity>> REDSTONE_FURNACE =
            BLOCK_ENTITY_TYPES.register("redstone_furnace", () -> BlockEntityType.Builder
                    .of(RedstoneFurnaceBlockEntity::new, ModBlocks.REDSTONE_FURNACE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<CopperWireBlockEntity>> COPPER_WIRE =
            BLOCK_ENTITY_TYPES.register("copper_wire", () -> BlockEntityType.Builder
                    .of(CopperWireBlockEntity::new, ModBlocks.COPPER_WIRE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<HubModuleBlockEntity>> HUB_MODULE =
            BLOCK_ENTITY_TYPES.register("hub_module", () -> BlockEntityType.Builder
                    .of(HubModuleBlockEntity::new, ModBlocks.HUB_EXPORT_MODULE.get(), ModBlocks.HUB_IMPORT_MODULE.get(),
                            ModBlocks.HUB_DOCK_MODULE.get(), ModBlocks.HUB_OVERRIDE_MODULE.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY_TYPES.register(eventBus);
    }
}
