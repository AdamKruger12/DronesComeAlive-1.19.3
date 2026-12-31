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

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY_TYPES.register(eventBus);
    }
}
