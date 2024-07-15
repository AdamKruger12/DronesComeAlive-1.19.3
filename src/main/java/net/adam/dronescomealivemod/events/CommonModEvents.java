package net.adam.dronescomealivemod.events;

import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.EntityInit;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DronesComeAliveMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CommonModEvents {
    @SubscribeEvent
    public static void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(EntityInit.CREATE_DRONE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.WORLD_SURFACE, CreateDroneEntity::canSpawn, SpawnPlacementRegisterEvent.Operation.AND);
    }
}
