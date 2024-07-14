package net.adam.dronescomealivemod.entity.ai;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import java.util.EnumSet;

public class FollowPlayerGoal extends Goal {
    private final PathfinderMob entity;
    private Player player;
    private final Level level;
    private final double followSpeed;
    private final float maxDistance;
    private final float minDistance;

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
        this.player = this.level.getNearestPlayer(this.entity, (double)this.maxDistance);
        return this.player != null && this.entity.distanceToSqr(this.player) > (double)(this.minDistance * this.minDistance);
    }

    @Override
    public boolean canContinueToUse() {
        return this.player != null && this.entity.distanceToSqr(this.player) > (double)(this.minDistance * this.minDistance);
    }

    @Override
    public void start() {
        this.entity.getNavigation().moveTo(this.player, this.followSpeed);
    }

    @Override
    public void stop() {
        this.player = null;
        this.entity.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.entity.distanceToSqr(this.player) > (double)(this.maxDistance * this.maxDistance)) {
            this.entity.getNavigation().moveTo(this.player, this.followSpeed);
        }
    }
}
