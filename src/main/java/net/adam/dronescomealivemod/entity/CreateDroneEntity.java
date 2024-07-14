package net.adam.dronescomealivemod.entity;

import net.adam.dronescomealivemod.EntityInit;
import net.adam.dronescomealivemod.entity.ai.FollowPlayerGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

import java.security.cert.CertPathBuilder;

public class CreateDroneEntity extends PathfinderMob  {

    public CreateDroneEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public CreateDroneEntity(Level level, double x, double y, double z){
        this(EntityInit.CREATE_DRONE_ENTITY.get(), level);
        setPos(x,y,z);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FollowPlayerGoal(this, 1.0D, 10.0F, 2.0F));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    }

}
