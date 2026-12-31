package net.adam.dronescomealivemod.entity.ai;

import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Keeps the drone facing the nearest player whenever it isn't busy attacking. While idling it scans the surroundings,
 * glancing at random spots and occasionally back at the player.
 */
public class LookAtNearestPlayerGoal extends Goal {
    private static final float SCAN_TURN_SPEED_DEGREES_PER_TICK = 5.0F;
    private static final int MIN_GLANCE_TICKS = 30;
    private static final int MAX_GLANCE_TICKS = 80;
    private static final float CHANCE_TO_GLANCE_AT_PLAYER = 0.25F;

    private final CreateDroneEntity drone;
    private final double range;
    private Player player;
    private Vec3 scanTarget;
    private int glanceTicks;

    public LookAtNearestPlayerGoal(CreateDroneEntity drone, double range) {
        this.drone = drone;
        this.range = range;
        this.setFlags(EnumSet.of(Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.drone.isCombatActive()) {
            return false;
        }
        this.player = this.drone.findLeader(this.range);
        return this.player != null && !this.player.isSpectator();
    }

    @Override
    public boolean canContinueToUse() {
        return this.drone.isCombatActive()
                && this.player != null
                && this.player.isAlive()
                && !this.player.isSpectator()
                && this.drone.distanceToSqr(this.player) <= this.range * this.range;
    }

    @Override
    public void stop() {
        this.player = null;
        this.scanTarget = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!this.drone.isIdling()) {
            this.scanTarget = null;
            this.drone.getLookControl().setLookAt(this.player, CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK, CreateDroneEntity.TURN_SPEED_DEGREES_PER_TICK);
            return;
        }

        if (--this.glanceTicks <= 0) {
            this.glanceTicks = MIN_GLANCE_TICKS + this.drone.getRandom().nextInt(MAX_GLANCE_TICKS - MIN_GLANCE_TICKS + 1);
            this.scanTarget = this.drone.getRandom().nextFloat() < CHANCE_TO_GLANCE_AT_PLAYER ? null : this.randomScanPoint();
        }

        if (this.scanTarget == null) {
            this.drone.getLookControl().setLookAt(this.player, SCAN_TURN_SPEED_DEGREES_PER_TICK, SCAN_TURN_SPEED_DEGREES_PER_TICK);
        } else {
            this.drone.getLookControl().setLookAt(this.scanTarget.x, this.scanTarget.y, this.scanTarget.z,
                    SCAN_TURN_SPEED_DEGREES_PER_TICK, SCAN_TURN_SPEED_DEGREES_PER_TICK);
        }
    }

    private Vec3 randomScanPoint() {
        double angle = this.drone.getRandom().nextDouble() * Math.PI * 2.0D;
        double distance = 8.0D + this.drone.getRandom().nextDouble() * 12.0D;
        double height = -3.0D + this.drone.getRandom().nextDouble() * 4.0D;
        return this.drone.getEyePosition().add(Math.cos(angle) * distance, height, Math.sin(angle) * distance);
    }
}
