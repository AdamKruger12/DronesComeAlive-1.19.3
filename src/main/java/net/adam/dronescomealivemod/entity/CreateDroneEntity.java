package net.adam.dronescomealivemod.entity;

import net.adam.dronescomealivemod.entity.ai.AttackHostileMobsGoal;
import net.adam.dronescomealivemod.entity.ai.FollowPlayerGoal;
import net.adam.dronescomealivemod.entity.ai.LookAtNearestPlayerGoal;
import net.adam.dronescomealivemod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public class CreateDroneEntity extends PathfinderMob {
    public static final double FOLLOW_RANGE_BLOCKS = 10_000.0D;
    public static final double ATTACK_RANGE_BLOCKS = 30.0D;
    public static final double MIN_ATTACK_DISTANCE_BLOCKS = 5.0D;
    public static final double MIN_FOLLOW_DISTANCE_BLOCKS = 5.0D;
    // The drone is happy anywhere between MIN_FOLLOW_DISTANCE_BLOCKS and this; it only moves to catch up beyond it.
    public static final double COMFORT_DISTANCE_BLOCKS = 7.0D;
    // Roughly the player's walking speed in blocks/tick; the drone cruises at this pace while keeping up.
    public static final double FOLLOW_WALK_SPEED = 0.22D;
    // Extra speed (blocks/tick) for every block the drone falls behind its comfort zone.
    public static final double CATCH_UP_SPEED_PER_BLOCK = 0.1D;
    public static final int ATTACK_INTERVAL_TICKS = 20;
    public static final float TURN_SPEED_DEGREES_PER_TICK = 15.0F;

    // Flight speed in blocks/tick grows with the distance to the destination, up to MAX_FLY_SPEED.
    private static final double BASE_FLY_SPEED = 0.15D;
    private static final double FLY_SPEED_PER_BLOCK = 0.06D;
    public static final double MAX_FLY_SPEED = 4.0D;
    private static final double ACCELERATION = 0.3D;
    private static final double IDLE_DRAG = 0.8D;
    private static final double CLIMB_SPEED = 0.3D;

    public static final float LASER_DAMAGE = 6.0F;
    // How long (ticks) a fired beam stays visible while it fades out.
    public static final int BEAM_VISIBLE_TICKS = 6;
    private static final DustParticleOptions BEAM_IMPACT_PARTICLE = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.1F), 1.0F);

    // Where the last beam ended, plus a counter bumped on every shot so clients know a new beam was fired.
    private static final EntityDataAccessor<Vector3f> DATA_BEAM_END = SynchedEntityData.defineId(CreateDroneEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_BEAM_SHOT = SynchedEntityData.defineId(CreateDroneEntity.class, EntityDataSerializers.INT);

    // Synced so clients can stop the rotors of a deactivated drone.
    private static final EntityDataAccessor<Boolean> DATA_ACTIVE = SynchedEntityData.defineId(CreateDroneEntity.class, EntityDataSerializers.BOOLEAN);

    // Two right-clicks on an active drone within this many ticks deactivate it.
    private static final int DOUBLE_CLICK_TICKS = 20;

    private boolean steeredThisTick;
    private boolean idling;
    private int beamTicksLeft;
    private DroneProgram program = DroneProgram.NONE;
    @Nullable
    private UUID ownerId;
    private long lastClickTime = Long.MIN_VALUE;

    public CreateDroneEntity(EntityType<CreateDroneEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(false);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_BEAM_END, new Vector3f());
        this.entityData.define(DATA_BEAM_SHOT, 0);
        this.entityData.define(DATA_ACTIVE, false);
    }

    /** True while the drone is switched on and flying; deactivated drones drop to the ground and can be picked up. */
    public boolean isActive() {
        return this.entityData.get(DATA_ACTIVE);
    }

    public void setActive(boolean active) {
        this.entityData.set(DATA_ACTIVE, active);
        this.setNoGravity(active);
        if (!active) {
            this.goalSelector.getRunningGoals().forEach(WrappedGoal::stop);
            this.idling = false;
            this.noPhysics = false;
        }
    }

    public DroneProgram getProgram() {
        return this.program;
    }

    public void setProgram(DroneProgram program) {
        this.program = program;
    }

    /** Active and running the combat program: follows its owner and shoots hostile mobs. */
    public boolean isCombatActive() {
        return this.isActive() && this.program == DroneProgram.COMBAT;
    }

    public void setOwner(@Nullable UUID ownerId) {
        this.ownerId = ownerId;
    }

    /** Unowned drones (e.g. summoned with a command) can be handled by anyone. */
    public boolean canBeHandledBy(Player player) {
        return this.ownerId == null || this.ownerId.equals(player.getUUID());
    }

    /** The player this drone follows and protects: its owner, or the nearest player if it has no owner. */
    @Nullable
    public Player findLeader(double range) {
        if (this.ownerId == null) {
            return this.level().getNearestPlayer(this, range);
        }
        Player owner = this.level().getPlayerByUUID(this.ownerId);
        return owner != null && owner.distanceToSqr(this) <= range * range ? owner : null;
    }

    @Override
    protected @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!this.canBeHandledBy(player)) {
            player.displayClientMessage(Component.translatable("message.dronescomealivemod.drone_not_yours"), true);
            return InteractionResult.CONSUME;
        }
        if (this.isActive()) {
            long now = this.level().getGameTime();
            if (now - this.lastClickTime <= DOUBLE_CLICK_TICKS) {
                this.setActive(false);
                this.lastClickTime = Long.MIN_VALUE;
                this.playSound(SoundEvents.BEACON_DEACTIVATE, 0.6F, 1.6F);
            } else {
                this.lastClickTime = now;
            }
        } else {
            this.pickUp(player);
        }
        return InteractionResult.CONSUME;
    }

    private void pickUp(Player player) {
        ItemStack stack = new ItemStack(ModItems.CREATIVE_DRONE_ITEM.get());
        this.program.writeTo(stack);
        if (this.hasCustomName()) {
            stack.setHoverName(this.getCustomName());
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        this.playSound(SoundEvents.ITEM_PICKUP, 0.5F, 1.0F);
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Active", this.isActive());
        tag.putString("Program", this.program.serializedName());
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.program = DroneProgram.byName(tag.getString("Program"));
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.setActive(tag.getBoolean("Active"));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        // Drones carry their owner's programming, so never despawn them.
        return false;
    }

    /** Server side: shows a laser beam from the drone's eye to {@code end} on every client. */
    public void showBeam(Vec3 end) {
        this.entityData.set(DATA_BEAM_END, new Vector3f((float) end.x, (float) end.y, (float) end.z));
        this.entityData.set(DATA_BEAM_SHOT, this.entityData.get(DATA_BEAM_SHOT) + 1);
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_BEAM_SHOT.equals(key) && this.level().isClientSide && this.tickCount > 0) {
            this.beamTicksLeft = BEAM_VISIBLE_TICKS;
            Vec3 end = this.getBeamEnd();
            for (int i = 0; i < 8; i++) {
                this.level().addParticle(BEAM_IMPACT_PARTICLE,
                        end.x + (this.random.nextDouble() - 0.5D) * 0.4D,
                        end.y + (this.random.nextDouble() - 0.5D) * 0.4D,
                        end.z + (this.random.nextDouble() - 0.5D) * 0.4D,
                        0.0D, 0.0D, 0.0D);
            }
        }
    }

    public Vec3 getBeamEnd() {
        Vector3f end = this.entityData.get(DATA_BEAM_END);
        return new Vec3(end.x(), end.y(), end.z());
    }

    /** Client side: 1 right after a shot, fading to 0 as the beam disappears. */
    public float getBeamStrength(float partialTick) {
        return this.beamTicksLeft <= 0 ? 0.0F : Math.max(0.0F, (this.beamTicksLeft - partialTick) / BEAM_VISIBLE_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.beamTicksLeft > 0) {
            this.beamTicksLeft--;
        }
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        // Keep rendering while the beam is visible, even if the drone itself is off screen.
        AABB box = super.getBoundingBoxForCulling();
        return this.beamTicksLeft > 0 ? box.minmax(new AABB(this.getBeamEnd(), this.getBeamEnd())) : box;
    }

    @Override
    protected float getStandingEyeHeight(@NotNull Pose pose, @NotNull EntityDimensions dimensions) {
        // Centre of the drone model, so aiming and the laser beam originate from the drone itself.
        return 0.45F;
    }

    public static boolean canSpawn(EntityType<CreateDroneEntity> entityType, LevelAccessor level, MobSpawnType spawnType, BlockPos position, RandomSource random) {
        return true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        // Start from the standard mob attributes: they include Forge's gravity attribute, needed when a deactivated drone falls.
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 9999)//I want this drone to be indestructible
                .add(Attributes.MOVEMENT_SPEED, 0.6)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 5);
    }

    @Override
    protected void registerGoals() {
        // Lower number = higher priority. Attacking (MOVE + LOOK) interrupts following (MOVE) and looking at the player (LOOK).
        this.goalSelector.addGoal(1, new AttackHostileMobsGoal(this, ATTACK_RANGE_BLOCKS, MIN_ATTACK_DISTANCE_BLOCKS, ATTACK_INTERVAL_TICKS));
        this.goalSelector.addGoal(2, new FollowPlayerGoal(this, FOLLOW_RANGE_BLOCKS));
        this.goalSelector.addGoal(3, new LookAtNearestPlayerGoal(this, FOLLOW_RANGE_BLOCKS));
    }

    /**
     * Steers the drone towards {@code destination}. The further away it is, the faster it flies (capped at {@code maxSpeed}),
     * and it eases in as it arrives so it doesn't overshoot.
     */
    public void flyTowards(Vec3 destination, double maxSpeed) {
        double distance = destination.distanceTo(this.position());
        this.steerTowards(destination, Math.min(maxSpeed, BASE_FLY_SPEED + FLY_SPEED_PER_BLOCK * distance), ACCELERATION, 0.5D);
    }

    /**
     * Steers the drone towards {@code destination} at up to {@code speed} blocks/tick.
     *
     * @param acceleration how quickly (0-1) the current velocity blends into the desired one; low values feel calm and floaty
     * @param arrivalSlowdown speed limit per block of remaining distance, so the drone glides in instead of overshooting
     */
    public void steerTowards(Vec3 destination, double speed, double acceleration, double arrivalSlowdown) {
        Vec3 offset = destination.subtract(this.position());
        double distance = offset.length();
        Vec3 desiredVelocity = Vec3.ZERO;
        if (distance > 0.02D) {
            desiredVelocity = offset.scale(Math.min(speed, distance * arrivalSlowdown) / distance);
        }
        if (this.horizontalCollision && !this.noPhysics) {
            // Something is in the way: fly up and over it.
            desiredVelocity = new Vec3(desiredVelocity.x, Math.max(desiredVelocity.y, CLIMB_SPEED), desiredVelocity.z);
        }
        this.setDeltaMovement(this.getDeltaMovement().lerp(desiredVelocity, acceleration));
        this.steeredThisTick = true;
    }

    /** True while the player is standing still and the drone is lazily patrolling around them. */
    public boolean isIdling() {
        return this.idling;
    }

    public void setIdling(boolean idling) {
        this.idling = idling;
    }

    @Override
    public void travel(@NotNull Vec3 travelVector) {
        if (!this.isActive()) {
            // Switched off: fall and slide like any other mob.
            super.travel(travelVector);
            return;
        }
        this.move(MoverType.SELF, this.getDeltaMovement());
        if (!this.steeredThisTick) {
            this.setDeltaMovement(this.getDeltaMovement().scale(IDLE_DRAG));
        }
        this.steeredThisTick = false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // The whole drone turns with its head so it visibly faces whatever it's looking at.
        this.yBodyRot = this.yHeadRot;
        this.setYRot(this.yHeadRot);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Override hurt method to prevent taking damage
        return false;
    }

    @Override
    public void die(DamageSource source) {
        // Override die method to prevent dying
    }
}
