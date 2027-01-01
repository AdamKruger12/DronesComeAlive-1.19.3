package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.block.custom.DroneHubBlock;
import net.adam.dronescomealivemod.block.custom.HubModuleBlock;
import net.adam.dronescomealivemod.block.custom.OverrideModuleBlock;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.adam.dronescomealivemod.farm.FarmField;
import net.adam.dronescomealivemod.mine.MineField;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.adam.dronescomealivemod.item.SurveyTabletItem.SurveyArea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Powers a linked landmark area it touches and manages the docking pad on top. Only one drone may hold the dock at a
 * time; other drones for the same area wait until it is released.
 */
public class DroneHubBlockEntity extends BlockEntity {
    private static final int SEARCH_CHUNKS = 4;
    public static final int STORAGE_SIZE = 27;
    /** How many modules can be chained off each side of the hub. */
    public static final int MAX_MODULES_PER_SIDE = 8;
    /** Loaded server-side hubs per level, so drones can find the hub for their work area. */
    private static final Map<Level, Set<DroneHubBlockEntity>> LOADED = new WeakHashMap<>();

    @Nullable
    private BlockPos areaMin;
    @Nullable
    private BlockPos areaMax;
    private List<BlockPos> landmarks = List.of();
    /** Dock block (the hub itself or a dock module) to the drone holding it. */
    private final Map<BlockPos, UUID> dockClaims = new HashMap<>();
    /** Modules plugged into the hub's side connectors, directly or through other modules. */
    private List<BlockPos> modules = List.of();
    /** The "grid inventory": items gathered by the area's drones, moved in and out by export/import modules. */
    private final SimpleContainer storage = new SimpleContainer(STORAGE_SIZE);
    // Farm jobs in the area, rescanned at most once a second and shared by every drone working it.
    private FarmField.Plan farmPlan = FarmField.Plan.EMPTY;
    private boolean farmPlanStale = true;
    private long farmPlanTime;
    // Mining: the layer the area's miners are digging, working from the top down to bedrock. Not saved, so
    // after a reload the miners start from the top again and also pick up anything placed in the pit since.
    private int mineLayer = Integer.MAX_VALUE;
    private List<BlockPos> mineTargets = List.of();
    private boolean minePlanStale = true;
    private long minePlanTime;
    private double mineSafeHeight;
    /** Field block a drone is working on, so two drones never take the same job. Not saved: drones re-claim on load. */
    private final Map<BlockPos, TaskClaim> taskClaims = new HashMap<>();

    private record TaskClaim(UUID drone, long expires) {
    }

    public DroneHubBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRONE_HUB.get(), pos, state);
        this.storage.addListener(container -> this.setChanged());
    }

    public SimpleContainer getStorage() {
        return this.storage;
    }

    public List<BlockPos> getModules() {
        return this.modules;
    }

    // ---- Lookup -------------------------------------------------------------------------------------------------

    /** Finds a loaded hub powering the given work area, preferring the one closest to {@code near}. */
    @Nullable
    public static DroneHubBlockEntity findFor(Level level, SurveyArea area, Vec3 near) {
        if (!level.dimension().location().toString().equals(area.dimension())) {
            return null;
        }
        Set<DroneHubBlockEntity> hubs = LOADED.get(level);
        if (hubs == null) {
            return null;
        }
        DroneHubBlockEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (DroneHubBlockEntity hub : hubs) {
            if (!hub.isRemoved() && hub.serves(area)) {
                double distance = hub.dockPosition().distanceToSqr(near);
                if (distance < bestDistance) {
                    best = hub;
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    /** Revisit newly placed blocks above the layer currently being mined. */
    public static void onBlockPlaced(Level level, BlockPos pos) {
        Set<DroneHubBlockEntity> hubs = LOADED.get(level);
        if (hubs == null) {
            return;
        }
        for (DroneHubBlockEntity hub : hubs) {
            if (hub.areaMin != null && hub.areaMax != null && pos.getX() >= hub.areaMin.getX()
                    && pos.getX() <= hub.areaMax.getX() && pos.getZ() >= hub.areaMin.getZ()
                    && pos.getZ() <= hub.areaMax.getZ()) {
                hub.mineLayer = Math.max(hub.mineLayer, pos.getY());
                hub.invalidateMinePlan();
            }
        }
    }

    /** Whether this hub powers the area a drone was programmed with. The drone's area may reach higher. */
    public boolean serves(SurveyArea area) {
        return this.areaMin != null && this.areaMax != null && this.areaMin.equals(area.min())
                && this.areaMax.getX() == area.max().getX() && this.areaMax.getZ() == area.max().getZ();
    }

    public boolean isOnline() {
        return this.areaMin != null;
    }

    /** Where a docked drone's feet rest on the given dock: the centre of its landing pad. */
    public static Vec3 padPosition(BlockPos dock) {
        return new Vec3(dock.getX() + 0.5D, dock.getY() + DroneHubBlock.PAD_HEIGHT, dock.getZ() + 0.5D);
    }

    /** The hub's own landing pad. */
    public Vec3 dockPosition() {
        return padPosition(this.getBlockPos());
    }

    /** The hub's own pad plus the pads of all connected dock modules. */
    public List<BlockPos> getDocks() {
        List<BlockPos> docks = new ArrayList<>();
        docks.add(this.getBlockPos());
        if (this.level != null) {
            for (BlockPos module : this.modules) {
                if (HubModuleBlock.typeAt(this.level, module) == HubModuleBlock.ModuleType.DOCK) {
                    docks.add(module);
                }
            }
        }
        return docks;
    }

    /** True while a connected manual override module is switched on: every drone of the area must dock and unload. */
    public boolean isRecalling() {
        if (this.level == null) {
            return false;
        }
        for (BlockPos module : this.modules) {
            BlockState state = this.level.getBlockState(module);
            if (state.getBlock() instanceof OverrideModuleBlock && state.getValue(OverrideModuleBlock.ENGAGED)) {
                return true;
            }
        }
        return false;
    }

    public boolean isDock(BlockPos dock) {
        return this.getDocks().contains(dock);
    }

    // ---- Farming ------------------------------------------------------------------------------------------------

    @Nullable
    public BlockPos getAreaMin() {
        return this.areaMin;
    }

    @Nullable
    public BlockPos getAreaMax() {
        return this.areaMax;
    }

    public FarmField.Plan getFarmPlan() {
        if (this.level == null || this.areaMin == null || this.areaMax == null) {
            return FarmField.Plan.EMPTY;
        }
        long now = this.level.getGameTime();
        if (this.farmPlanStale || now - this.farmPlanTime >= 20) {
            this.farmPlan = FarmField.scan(this.level, this.areaMin, this.areaMax);
            this.farmPlanTime = now;
            this.farmPlanStale = false;
        }
        return this.farmPlan;
    }

    /** The blocks left to mine in the current layer of the area; empty once it has been dug out down to bedrock. */
    public List<BlockPos> getMineTargets() {
        if (this.level == null || this.areaMin == null || this.areaMax == null || this.landmarks.isEmpty()) {
            return List.of();
        }
        long now = this.level.getGameTime();
        if (this.minePlanStale || now - this.minePlanTime >= 20) {
            this.mineTargets = this.scanMineLayers();
            this.mineSafeHeight = MineField.safeHeight(this.level, this.areaMin, this.areaMax, this.worldPosition);
            this.minePlanTime = now;
            this.minePlanStale = false;
        }
        return this.mineTargets;
    }

    /** A height from which drones can fly over the pit's wall. */
    public double getMineSafeHeight() {
        this.getMineTargets();
        return this.mineSafeHeight;
    }

    public void invalidateMinePlan() {
        this.minePlanStale = true;
    }

    /** The first linked landmark is on the horizontal path, even if a height marker is below it. */
    public int getMineMarkerY() {
        return this.landmarks.get(0).getY();
    }

    // Finds the highest layer (at or below the current one) with something left to mine.
    private List<BlockPos> scanMineLayers() {
        // Miners clear the whole column, so anything sticking up above a height landmark is mined too.
        int top = this.level.getMaxBuildHeight() - 1;
        this.mineLayer = Math.min(this.mineLayer, top);
        int markerY = this.getMineMarkerY();
        for (int layers = 0; layers < 64 && this.mineLayer >= this.level.getMinBuildHeight(); layers++) {
            List<BlockPos> found = MineField.scanLayer(this.level, this.areaMin, this.areaMax, this.mineLayer, markerY);
            if (!found.isEmpty()) {
                return found;
            }
            this.mineLayer--;
        }
        return List.of();
    }

    /** Forces a rescan on the next request, e.g. after a drone changed the field. */
    public void invalidateFarmPlan() {
        this.farmPlanStale = true;
    }

    public boolean isTaskFree(BlockPos pos, Entity drone) {
        TaskClaim claim = this.taskClaims.get(pos);
        return claim == null || claim.drone().equals(drone.getUUID()) || claim.expires() < this.level.getGameTime()
                || !this.isAlive(claim.drone());
    }

    /** Reserves a field block for the drone for a while. Returns false if another drone is already on it. */
    public boolean claimTask(BlockPos pos, Entity drone) {
        if (!this.isTaskFree(pos, drone)) {
            return false;
        }
        this.taskClaims.put(pos, new TaskClaim(drone.getUUID(), this.level.getGameTime() + 600));
        return true;
    }

    /** Whether another drone is working on this block or one right next to it. */
    public boolean isNextToOtherClaim(BlockPos pos, Entity drone) {
        long now = this.level.getGameTime();
        for (Map.Entry<BlockPos, TaskClaim> entry : this.taskClaims.entrySet()) {
            TaskClaim claim = entry.getValue();
            BlockPos claimed = entry.getKey();
            if (!claim.drone().equals(drone.getUUID()) && claim.expires() >= now && this.isAlive(claim.drone())
                    && Math.abs(claimed.getX() - pos.getX()) <= 1 && Math.abs(claimed.getZ() - pos.getZ()) <= 1) {
                return true;
            }
        }
        return false;
    }

    public void releaseTasks(Entity drone) {
        this.taskClaims.values().removeIf(claim -> claim.drone().equals(drone.getUUID()));
    }

    /** Whether the grid holds seeds that can be planted on one of the field's empty farmland blocks. */
    public boolean hasSeeds() {
        return !this.takeFromGrid(this.plantableSeed(), true).isEmpty();
    }

    /**
     * Takes the first stack of seeds that fits the field (first in, first out), or an empty stack if there are none.
     * The hub's own storage comes first; after that, anything piped to its import modules, other hubs included.
     */
    public ItemStack takeSeeds() {
        return this.takeFromGrid(this.plantableSeed(), false);
    }

    private Predicate<ItemStack> plantableSeed() {
        List<FarmField.Task> plant = this.getFarmPlan().plant();
        return stack -> FarmField.isSeed(stack)
                && plant.stream().anyMatch(task -> FarmField.plantFor(this.level, stack, task.pos().above()) != null);
    }

    private ItemStack takeFromGrid(Predicate<ItemStack> wanted, boolean simulate) {
        for (int slot = 0; slot < this.storage.getContainerSize(); slot++) {
            ItemStack stack = this.storage.getItem(slot);
            if (!stack.isEmpty() && wanted.test(stack)) {
                return simulate ? stack.copy() : this.storage.removeItem(slot, stack.getCount());
            }
        }
        if (this.level == null) {
            return ItemStack.EMPTY;
        }
        for (BlockPos modulePos : this.modules) {
            if (!(this.level.getBlockEntity(modulePos) instanceof HubModuleBlockEntity module) || !module.isImport()) {
                continue;
            }
            for (HubModuleBlockEntity.Endpoint source : module.pipeNetwork(this.worldPosition)) {
                if (!source.canExtract()) {
                    continue;
                }
                IItemHandler handler = source.handler();
                for (int slot = 0; slot < handler.getSlots(); slot++) {
                    ItemStack stack = handler.extractItem(slot, 64, true);
                    if (!stack.isEmpty() && wanted.test(stack) && module.passes(stack) && source.filter().test(stack)) {
                        return simulate ? stack : handler.extractItem(slot, stack.getCount(), false);
                    }
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /** Puts as much of the stack as fits into the storage and returns what didn't fit. */
    public ItemStack deposit(ItemStack stack) {
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(new InvWrapper(this.storage), stack, false);
        this.setChanged();
        return remainder;
    }

    // ---- Docking ------------------------------------------------------------------------------------------------

    /**
     * Gives the drone a dock: the one it already holds, or the free dock closest to it. A drone bringing cargo home may
     * also take over a dock from a drone that has already unloaded and is just parked there.
     *
     * @return the dock's block position, or null if every dock is taken
     */
    @Nullable
    public BlockPos claimDock(Entity drone) {
        List<BlockPos> docks = this.getDocks();
        for (Map.Entry<BlockPos, UUID> claim : this.dockClaims.entrySet()) {
            if (claim.getValue().equals(drone.getUUID()) && docks.contains(claim.getKey())) {
                return claim.getKey();
            }
        }
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos dock : docks) {
            UUID holder = this.dockClaims.get(dock);
            if (holder == null || !this.isAlive(holder)) {
                double distance = padPosition(dock).distanceToSqr(drone.position());
                if (distance < bestDistance) {
                    best = dock;
                    bestDistance = distance;
                }
            }
        }
        if (best == null && drone instanceof CreateDroneEntity loaded && loaded.hasCargo(stack -> true)) {
            for (BlockPos dock : docks) {
                if (this.isParkedEmpty(this.dockClaims.get(dock))) {
                    double distance = padPosition(dock).distanceToSqr(drone.position());
                    if (distance < bestDistance) {
                        best = dock;
                        bestDistance = distance;
                    }
                }
            }
        }
        if (best != null) {
            this.dockClaims.values().remove(drone.getUUID());
            this.dockClaims.put(best, drone.getUUID());
            this.setChanged();
        }
        return best;
    }

    /** True if the drone still holds {@code dock}; a parked drone loses it when a loaded drone needs the pad. */
    public boolean holdsDock(Entity drone, BlockPos dock) {
        return drone.getUUID().equals(this.dockClaims.get(dock));
    }

    private boolean isParkedEmpty(@Nullable UUID id) {
        return id != null && this.level instanceof ServerLevel server && server.getEntity(id) instanceof CreateDroneEntity parked
                && parked.isDocked() && !parked.hasCargo(stack -> true);
    }

    public void release(Entity drone) {
        if (this.dockClaims.values().remove(drone.getUUID())) {
            this.setChanged();
        }
    }

    private boolean isAlive(UUID id) {
        if (!(this.level instanceof ServerLevel server)) {
            return false;
        }
        Entity entity = server.getEntity(id);
        return entity != null && entity.isAlive();
    }

    // Drops claims on docks that were removed or held by drones that no longer exist (picked up, unloaded, ...).
    private void cleanClaims() {
        List<BlockPos> docks = this.getDocks();
        if (this.dockClaims.entrySet().removeIf(claim -> !docks.contains(claim.getKey()) || !this.isAlive(claim.getValue()))) {
            this.setChanged();
        }
    }

    // ---- Modules ------------------------------------------------------------------------------------------------

    /** The directions of the hub's two connector sides (left and right of its front). */
    public Direction[] connectorSides() {
        Direction facing = this.getBlockState().getValue(DroneHubBlock.FACING);
        return new Direction[]{facing.getClockWise(), facing.getCounterClockWise()};
    }

    private void scanModules() {
        List<BlockPos> found = new ArrayList<>();
        Direction.Axis axis = this.getBlockState().getValue(DroneHubBlock.FACING).getAxis();
        for (Direction side : this.connectorSides()) {
            BlockPos pos = this.getBlockPos();
            for (int i = 0; i < MAX_MODULES_PER_SIDE; i++) {
                pos = pos.relative(side);
                if (!HubModuleBlock.isModuleOnAxis(this.level, pos, axis)) {
                    break;
                }
                found.add(pos);
            }
        }
        if (!found.equals(this.modules)) {
            this.modules = List.copyOf(found);
            this.setChanged();
        }
    }

    // ---- Area connection ----------------------------------------------------------------------------------------

    /** Called on placement: looks for a linked area this hub touches and reports the result to the placer. */
    public void connectToArea(@Nullable LivingEntity placer) {
        boolean found = this.scanForArea();
        if (placer instanceof Player player) {
            if (found) {
                player.displayClientMessage(Component.translatable("message.dronescomealivemod.hub_online",
                        this.areaMax.getX() - this.areaMin.getX() + 1, this.areaMax.getY() - this.areaMin.getY() + 1,
                        this.areaMax.getZ() - this.areaMin.getZ() + 1), true);
            } else {
                player.displayClientMessage(Component.translatable("message.dronescomealivemod.hub_no_area"), true);
            }
        }
        if (found && this.level != null) {
            this.level.playSound(null, this.getBlockPos(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.4F);
        }
    }

    /** Called when the hub is broken: the area goes back to the plain red outline. */
    public void disconnect() {
        this.setLandmarksHub(null);
        this.clearArea();
    }

    private boolean scanForArea() {
        if (this.level == null) {
            return false;
        }
        BlockPos pos = this.getBlockPos();
        AABB reach = new AABB(pos).inflate(1.0D);
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        for (int x = cx - SEARCH_CHUNKS; x <= cx + SEARCH_CHUNKS; x++) {
            for (int z = cz - SEARCH_CHUNKS; z <= cz + SEARCH_CHUNKS; z++) {
                LevelChunk chunk = this.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (!(blockEntity instanceof LandmarkBlockEntity landmark) || !landmark.isLinked()) {
                        continue;
                    }
                    BlockPos hub = landmark.getHub();
                    if (hub != null && !hub.equals(pos) && this.level.getBlockEntity(hub) instanceof DroneHubBlockEntity) {
                        continue; // Another hub already powers this area.
                    }
                    AABB area = landmark.getAreaBounds();
                    // The hub must touch the area (including diagonally and from above/below) without being inside it.
                    if (area != null && !area.intersects(new AABB(pos)) && area.intersects(reach)) {
                        this.setArea(landmark.getAreaMin(), landmark.getAreaMax(), landmark.getLinked());
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void setArea(BlockPos min, BlockPos max, List<BlockPos> landmarks) {
        if (!min.equals(this.areaMin) || !max.equals(this.areaMax) || !landmarks.equals(this.landmarks)) {
            this.mineLayer = Integer.MAX_VALUE;
            this.minePlanStale = true;
        }
        this.areaMin = min;
        this.areaMax = max;
        this.landmarks = List.copyOf(landmarks);
        this.setLandmarksHub(this.getBlockPos());
        this.changed();
    }

    private void clearArea() {
        this.areaMin = null;
        this.areaMax = null;
        this.landmarks = List.of();
        this.dockClaims.clear();
        this.changed();
    }

    private void setLandmarksHub(@Nullable BlockPos hub) {
        if (this.level == null) {
            return;
        }
        for (BlockPos landmarkPos : this.landmarks) {
            if (this.level.isLoaded(landmarkPos) && this.level.getBlockEntity(landmarkPos) instanceof LandmarkBlockEntity landmark
                    && (hub != null || this.getBlockPos().equals(landmark.getHub()))) {
                landmark.setHub(hub);
            }
        }
    }

    /** Whether the stored area still matches a linked landmark (it may have been unlinked or broken). */
    private boolean areaStillValid() {
        for (BlockPos landmarkPos : this.landmarks) {
            if (!this.level.isLoaded(landmarkPos)) {
                return true; // Can't tell while unloaded; keep the area.
            }
            if (this.level.getBlockEntity(landmarkPos) instanceof LandmarkBlockEntity landmark && landmark.isLinked()
                    && this.areaMin.equals(landmark.getAreaMin()) && this.areaMax.equals(landmark.getAreaMax())) {
                return true;
            }
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DroneHubBlockEntity hub) {
        if ((level.getGameTime() + pos.asLong()) % 20 != 0) {
            return;
        }
        if (hub.isOnline()) {
            if (hub.areaStillValid()) {
                hub.setLandmarksHub(pos); // Re-mark landmarks, e.g. after one of them was re-linked or reloaded.
            } else {
                hub.clearArea();
            }
        }
        if (!hub.isOnline()) {
            hub.scanForArea();
        }
        hub.scanModules();
        hub.cleanClaims();
        if (state.getValue(DroneHubBlock.ACTIVE) != hub.isOnline()) {
            level.setBlock(pos, state.setValue(DroneHubBlock.ACTIVE, hub.isOnline()), Block.UPDATE_ALL);
        }
    }

    // ---- Lifecycle, saving and syncing --------------------------------------------------------------------------

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide) {
            LOADED.computeIfAbsent(this.level, l -> ConcurrentHashMap.newKeySet()).add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        this.unregister();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.unregister();
    }

    private void unregister() {
        Set<DroneHubBlockEntity> hubs = this.level == null ? null : LOADED.get(this.level);
        if (hubs != null) {
            hubs.remove(this);
        }
    }

    private void changed() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.areaMin = tag.contains("AreaMin") ? BlockPos.of(tag.getLong("AreaMin")) : null;
        this.areaMax = tag.contains("AreaMax") ? BlockPos.of(tag.getLong("AreaMax")) : null;
        this.landmarks = new ArrayList<>(Arrays.stream(tag.getLongArray("Landmarks")).mapToObj(BlockPos::of).toList());
        this.dockClaims.clear();
        for (Tag entry : tag.getList("DockClaims", Tag.TAG_COMPOUND)) {
            CompoundTag claim = (CompoundTag) entry;
            this.dockClaims.put(BlockPos.of(claim.getLong("Dock")), claim.getUUID("Drone"));
        }
        this.modules = new ArrayList<>(Arrays.stream(tag.getLongArray("Modules")).mapToObj(BlockPos::of).toList());
        this.storage.clearContent();
        if (tag.contains("Storage")) {
            this.storage.fromTag(tag.getList("Storage", Tag.TAG_COMPOUND));
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        if (this.areaMin != null && this.areaMax != null) {
            tag.putLong("AreaMin", this.areaMin.asLong());
            tag.putLong("AreaMax", this.areaMax.asLong());
        }
        tag.putLongArray("Landmarks", this.landmarks.stream().mapToLong(BlockPos::asLong).toArray());
        ListTag claims = new ListTag();
        this.dockClaims.forEach((dock, drone) -> {
            CompoundTag claim = new CompoundTag();
            claim.putLong("Dock", dock.asLong());
            claim.putUUID("Drone", drone);
            claims.add(claim);
        });
        tag.put("DockClaims", claims);
        tag.putLongArray("Modules", this.modules.stream().mapToLong(BlockPos::asLong).toArray());
        tag.put("Storage", this.storage.createTag());
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        CompoundTag tag = this.saveWithoutMetadata();
        tag.remove("Storage"); // Clients see the storage through its menu.
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
