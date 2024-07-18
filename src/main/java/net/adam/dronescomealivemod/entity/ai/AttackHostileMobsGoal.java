package net.adam.dronescomealivemod.entity.ai;

import net.adam.dronescomealivemod.entity.projectile.LaserProjectile;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.EnumSet;
import java.util.List;

public class AttackHostileMobsGoal extends Goal {
    private static final Logger LOGGER = LogManager.getLogger();
    private final PathfinderMob entity;
    private final double attackRange;
    private final double followSpeed;
    private LivingEntity target;

    public AttackHostileMobsGoal(PathfinderMob entity, double attackRange, double followSpeed) {
        this.entity = entity;
        this.attackRange = attackRange;
        this.followSpeed = followSpeed;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        List<Monster> nearbyHostileMobs = this.entity.level().getEntitiesOfClass(Monster.class, this.entity.getBoundingBox().inflate(attackRange));
        if (!nearbyHostileMobs.isEmpty()) {
            this.target = nearbyHostileMobs.get(0);
            return true;
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return this.target != null && this.target.isAlive() && this.entity.distanceToSqr(this.target) <= attackRange * attackRange;
    }

    @Override
    public void start() {
        this.entity.getNavigation().moveTo(this.target, this.followSpeed);
    }

    @Override
    public void stop() {
        this.target = null;
        this.entity.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.target != null && this.entity.distanceToSqr(this.target) <= attackRange * attackRange) {
            //LOGGER.debug("Hostile mob found!");
            this.entity.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            // Implement the logic to attack with the laser weapon
            attackWithLaser(this.target);
        } else {
            // LOGGER.debug("No hostile mobs in area");
            this.entity.getNavigation().moveTo(this.target, this.followSpeed);
        }
    }

    private void attackWithLaser(LivingEntity target) {
        Vec3 direction = new Vec3(target.getX() - this.entity.getX(), target.getEyeY() - this.entity.getEyeY(), target.getZ() - this.entity.getZ());
        double distance = Math.sqrt(direction.x * direction.x + direction.y * direction.y + direction.z * direction.z);
        LaserProjectile laser = new LaserProjectile(this.entity.level(), this.entity);

        // Normalize the direction vector
        direction = direction.normalize();

        // Adjust the starting position of the laser projectile
        double startX = this.entity.getX() + direction.x * 1.0D;
        double startY = this.entity.getEyeY() + direction.y * 1.0D;
        double startZ = this.entity.getZ() + direction.z * 1.0D;

        // Shoot the projectile towards the target
        laser.shoot(direction.x, direction.y, direction.z, 1.5F, 0.0F); // Adjust parameters as needed

        // Set the starting position of the projectile
        laser.setPos(startX, startY, startZ);

        // Spawn the projectile in the world
        this.entity.level().addFreshEntity(laser);
    }

}
