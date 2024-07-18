package net.adam.dronescomealivemod.entity;

import net.adam.dronescomealivemod.entity.ai.AttackHostileMobsGoal;
import net.adam.dronescomealivemod.entity.ai.FollowPlayerGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class CreateDroneEntity extends PathfinderMob {
    private Level level;

    public CreateDroneEntity(EntityType<CreateDroneEntity> type, Level level) {
        super(type, level);
        this.level = level;
        this.setNoGravity(true); // Ensure the drone is not affected by gravity
    }

    public static boolean canSpawn(EntityType<CreateDroneEntity> entityType, LevelAccessor level, MobSpawnType spawnType, BlockPos position, RandomSource random) {
        return true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AttributeSupplier.builder()
                .add(Attributes.MAX_HEALTH, 9999)//I want this drone to be indestructible
                .add(Attributes.MOVEMENT_SPEED, 0.6)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 5); // Add flying speed attribute
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FollowPlayerGoal(this, 1.0D, 10.0F, 2.0F));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        //this.goalSelector.addGoal(3, new AttackHostileMobsGoal(this, 50d, 1.0D));
        this.goalSelector.addGoal(4, new AttackHostileMobsGoal(this, 50d, 10d));
        //this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        // this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    }

    @Override
    public void travel(@NotNull Vec3 travelVector) {
        if (this.isInWater()) {
            this.moveRelative(0.02F, travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
        } else if (this.isInLava()) {
            this.moveRelative(0.02F, travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.5D));
        } else {
            double gravity = 0;  // Slightly reduce the gravity for smoother flying
            Vec3 deltaMovement = this.getDeltaMovement();
            if (!this.onGround()) {
                deltaMovement = deltaMovement.add(0.0D, gravity, 0.0D);
            }
            this.move(MoverType.SELF, deltaMovement);
            this.setDeltaMovement(deltaMovement.scale(0));  // Reduce the scaling factor for smoother movement
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Adjust the vertical movement to control flying behavior
        this.setNoGravity(true);
        Vec3 vec3 = this.getDeltaMovement();
        if (!this.isInWater() && !this.isInLava()) {
            this.setDeltaMovement(vec3.x, 0.005D, vec3.z);  // Adjust the vertical movement to control flying behavior
        }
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
