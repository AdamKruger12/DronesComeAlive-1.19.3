package net.adam.dronescomealivemod.entity.ai;

import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.adam.dronescomealivemod.sound.ModSounds;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;

public class AttackHostileMobsGoal extends Goal {
    private static final int TARGET_SEARCH_INTERVAL = 5;
    private static final float AIM_TOLERANCE_DEGREES = 10.0F;

    // Where the drone likes to fight from: this far from the mob, a little above its eyes, slowly circling it.
    private static final double PREFERRED_DISTANCE = 9.0D;
    private static final double HOVER_ABOVE_TARGET_EYES = 1.5D;
    private static final double ORBIT_SPEED_RADIANS_PER_TICK = 0.02D;
    private static final int ORBIT_DIRECTION_CHANGE_CHANCE = 120;
    private static final double BOB_HEIGHT = 0.25D;
    private static final double MAX_COMBAT_SPEED = 0.9D;
    private static final double BACK_OFF_SPEED = 0.25D;

    // When the drone can't see its target it climbs, up to this many extra blocks, to get a clear shot.
    private static final double MAX_CLIMB = 8.0D;
    private static final double CLIMB_PER_TICK = 0.15D;
    private static final double DESCEND_PER_TICK = 0.05D;
    private static final int MAX_TICKS_WITHOUT_SIGHT = 100;

    private final CreateDroneEntity drone;
    private final double attackRange;
    private final double minDistance;
    private final int attackIntervalTicks;
    private LivingEntity target;
    private int attackCooldown;
    private int searchCooldown;
    private int ticksWithoutSight;
    private double orbitAngle;
    private int orbitDirection = 1;
    private double climb;

    public AttackHostileMobsGoal(CreateDroneEntity drone, double attackRange, double minDistance, int attackIntervalTicks) {
        this.drone = drone;
        this.attackRange = attackRange;
        this.minDistance = minDistance;
        this.attackIntervalTicks = attackIntervalTicks;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.drone.isCombatActive() || --this.searchCooldown > 0) {
            return false;
        }
        this.searchCooldown = TARGET_SEARCH_INTERVAL;
        Player player = this.nearestPlayer();
        this.target = this.drone.level()
                .getEntitiesOfClass(LivingEntity.class, this.drone.getBoundingBox().inflate(this.attackRange),
                        candidate -> this.isInRange(candidate, player) && this.drone.getSensing().hasLineOfSight(candidate))
                .stream()
                .min(Comparator.comparingDouble(this.drone::distanceToSqr))
                .orElse(null);
        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.drone.isCombatActive()
                && this.isInRange(this.target, this.nearestPlayer()) && this.ticksWithoutSight < MAX_TICKS_WITHOUT_SIGHT;
    }

    @Override
    public void start() {
        Vec3 awayFromTarget = this.drone.position().subtract(this.target.position());
        this.orbitAngle = Math.atan2(awayFromTarget.z, awayFromTarget.x);
        this.orbitDirection = this.drone.getRandom().nextBoolean() ? 1 : -1;
        this.climb = 0.0D;
        this.ticksWithoutSight = 0;
        this.attackCooldown = 0;
        this.drone.noPhysics = false;
    }

    @Override
    public void stop() {
        this.target = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        boolean canSee = this.drone.getSensing().hasLineOfSight(this.target);
        this.ticksWithoutSight = canSee ? 0 : this.ticksWithoutSight + 1;
        this.climb = canSee
                ? Math.max(0.0D, this.climb - DESCEND_PER_TICK)
                : Math.min(MAX_CLIMB, this.climb + CLIMB_PER_TICK);

        this.moveToFiringPosition();
        this.drone.getLookControl().setLookAt(this.target, CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK, CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK);

        if (--this.attackCooldown <= 0 && canSee && this.isFacingTarget()) {
            this.fireLaser();
            this.attackCooldown = this.attackIntervalTicks;
        }
    }

    private void moveToFiringPosition() {
        if (this.drone.getRandom().nextInt(ORBIT_DIRECTION_CHANGE_CHANCE) == 0) {
            this.orbitDirection = -this.orbitDirection;
        }
        this.orbitAngle += this.orbitDirection * ORBIT_SPEED_RADIANS_PER_TICK;

        double bob = BOB_HEIGHT * Math.sin(this.drone.tickCount * 0.08D);
        Vec3 firingPosition = new Vec3(
                this.target.getX() + Math.cos(this.orbitAngle) * PREFERRED_DISTANCE,
                this.target.getEyeY() + HOVER_ABOVE_TARGET_EYES + this.climb + bob,
                this.target.getZ() + Math.sin(this.orbitAngle) * PREFERRED_DISTANCE);
        this.drone.flyTowards(firingPosition, MAX_COMBAT_SPEED);

        Vec3 fromTarget = this.drone.getEyePosition().subtract(this.target.getEyePosition());
        double distance = fromTarget.length();
        if (distance < this.minDistance && distance > 1.0E-3D) {
            this.drone.setDeltaMovement(this.drone.getDeltaMovement().add(fromTarget.scale(BACK_OFF_SPEED / distance)));
        }
    }

    private boolean isFacingTarget() {
        double dx = this.target.getX() - this.drone.getX();
        double dz = this.target.getZ() - this.drone.getZ();
        float yawToTarget = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        return Mth.degreesDifferenceAbs(this.drone.getYHeadRot(), yawToTarget) <= AIM_TOLERANCE_DEGREES;
    }

    private void fireLaser() {
        Vec3 start = this.drone.getEyePosition();
        Vec3 aimPoint = this.target.getBoundingBox().getCenter();
        this.drone.playSound(ModSounds.LASER_FIRE.get(), 0.8F, 0.9F + this.drone.getRandom().nextFloat() * 0.2F);
        BlockHitResult blockHit = this.drone.level().clip(new ClipContext(start, aimPoint, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.drone));
        if (blockHit.getType() == HitResult.Type.MISS) {
            this.target.hurt(this.drone.damageSources().mobAttack(this.drone), CreateDroneEntity.LASER_DAMAGE);
            this.drone.showBeam(aimPoint);
        } else {
            // A block is in the way: the beam scorches the block instead.
            this.drone.showBeam(blockHit.getLocation());
        }
    }

    private Player nearestPlayer() {
        return this.drone.findLeader(CreateDroneEntity.FOLLOW_RANGE_BLOCKS);
    }

    // Targets must be hostile and within attack range of the drone and of the player, so the drone doesn't wander off chasing mobs.
    private boolean isInRange(LivingEntity candidate, Player player) {
        double maxDistanceSqr = this.attackRange * this.attackRange;
        return candidate instanceof Enemy
                && candidate.isAlive()
                && this.drone.distanceToSqr(candidate) <= maxDistanceSqr
                && (player == null || player.distanceToSqr(candidate) <= maxDistanceSqr);
    }
}
