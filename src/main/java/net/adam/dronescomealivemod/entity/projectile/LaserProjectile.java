package net.adam.dronescomealivemod.entity.projectile;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LaserProjectile extends Projectile {
    private static final Logger LOGGER = LogManager.getLogger();

    public LaserProjectile(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    public LaserProjectile(Level level, LivingEntity shooter) {
        super(EntityType.ARROW, level); // Use EntityType.ARROW as a placeholder, create a custom entity type for the laser
        this.setOwner(shooter);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        LOGGER.debug("Entity took damage!");
        super.onHitEntity(result);
        if (!this.level().isClientSide) {
            Entity target = result.getEntity();
            if (target instanceof LivingEntity) {
                // target.hurt(DamageSources.MAGIC, 6.0F); // Example damage
                ((LivingEntity) target).indicateDamage(5, 5);
                DamageSources damage = new DamageSources((RegistryAccess) DamageTypes.ARROW);
                //this.remove(); // Remove the projectile after hitting the entity
            }
        }
    }


    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.getOwner() != null) {
            // Update the position of the projectile to follow the shooter
            this.setPos(this.getOwner().getX(), this.getOwner().getEyeY(), this.getOwner().getZ());
        }
    }

    @Override
    protected void defineSynchedData() {
        // Implement any necessary data synchronization here
    }
}
