package net.adam.dronescomealivemod.entity.ai;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.EnumSet;

public class FollowPlayerGoal extends Goal {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final int IDLE_THRESHOLD = 100; // Ticks before the drone starts flying around
    private final PathfinderMob entity;
    private final Level level;
    private final double followSpeed;
    private final float maxDistance;
    private final float minDistance;
    private Player player;
    private int idleTime;

    public FollowPlayerGoal(PathfinderMob entity, double speed, float maxDist, float minDist) {
        this.entity = entity;
        this.level = entity.level();
        this.followSpeed = speed;
        this.maxDistance = maxDist;
        this.minDistance = minDist;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        this.player = this.level.getNearestPlayer(this.entity, (double) this.maxDistance);
        boolean canUse = this.player != null && this.entity.distanceToSqr(this.player) > (double) (this.minDistance * this.minDistance);
        LOGGER.debug("CanUse: {}", canUse);
        return canUse;
    }

    @Override
    public boolean canContinueToUse() {
        boolean canContinue = this.player != null && this.entity.distanceToSqr(this.player) > (double) (this.minDistance * this.minDistance);
        LOGGER.debug("CanContinueToUse: {}", canContinue);
        return canContinue;
    }

    @Override
    public void start() {
        LOGGER.debug("Start");
        this.entity.getNavigation().moveTo(this.player, this.followSpeed);
    }

    @Override
    public void stop() {
        LOGGER.debug("Stop");
        this.player = null;
        this.entity.getNavigation().stop();
        this.idleTime = 0;
    }

    @Override
    public void tick() {
        if (this.player != null) {
            double distance = this.entity.distanceToSqr(this.player);
            if (distance > (double) (this.maxDistance * this.maxDistance)) {
                // Move towards the player
                this.entity.getLookControl().setLookAt(this.player, 30.0F, 30.0F);
                this.entity.getNavigation().moveTo(this.player, this.followSpeed);
                // Look at the player
                this.entity.getLookControl().setLookAt(this.player, 30.0F, 30.0F);
                this.idleTime = 0;
            } else if (distance < (double) (this.minDistance * this.minDistance)) {
                // Stop navigation
                this.entity.getNavigation().stop();
                this.idleTime++;
                if (this.idleTime > IDLE_THRESHOLD) {
                    // Implement flying around the player when idle
                    flyAroundPlayer();
                }
            } else {
                // Adjust vertical movement to stay at player's head height
                double dx = this.player.getX() - this.entity.getX();
                double dy = (this.player.getEyeY() - 1.0) - this.entity.getY(); // Hover around head height
                double dz = this.player.getZ() - this.entity.getZ();

                double distanceOffset = 2.0;
                double direction = Math.atan2(dz, dx);
                dx -= distanceOffset * Math.cos(direction);
                dz -= distanceOffset * Math.sin(direction);
                this.entity.setDeltaMovement(dx * 0.1, dy * 0.1, dz * 0.1);

                // Look at the player
                this.entity.getLookControl().setLookAt(this.player, 30.0F, 30.0F);
                this.idleTime = 0;
            }
        }
    }


    private void flyAroundPlayer() {
        // Implement logic to make the drone fly around the player
        // For simplicity, we'll make it move in a circular pattern around the player
        LOGGER.debug("Flying around player");
        double radius = 9.0;
        double angle = (this.level.getGameTime() % 360) * Math.PI / 180;
        double offsetX = radius * Math.cos(angle);
        double offsetZ = radius * Math.sin(angle);
        double targetX = this.player.getX() + offsetX;
        double targetZ = this.player.getZ() + offsetZ;
        double targetY = this.player.getEyeY();
        this.entity.setDeltaMovement(targetX - this.entity.getX(), targetY - this.entity.getY(), targetZ - this.entity.getZ());
    }
}
