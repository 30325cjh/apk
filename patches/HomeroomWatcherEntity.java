package kr.lastclass.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.EnumSet;

/** The teacher-shaped echo follows quietly and keeps a little distance. */
public final class HomeroomWatcherEntity extends PathfinderMob {
    public HomeroomWatcherEntity(EntityType<? extends HomeroomWatcherEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.13D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FollowAtDistanceGoal(this, 0.42D));
    }

    private static final class FollowAtDistanceGoal extends Goal {
        private final HomeroomWatcherEntity mob;
        private final double speed;
        private Player target;

        private FollowAtDistanceGoal(HomeroomWatcherEntity mob, double speed) {
            this.mob = mob;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            this.target = this.mob.level().getNearestPlayer(this.mob, 36.0D);
            return this.target != null && this.mob.distanceToSqr(this.target) > 18.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return this.target != null && this.target.isAlive()
                    && this.mob.distanceToSqr(this.target) < 36.0D * 36.0D;
        }

        @Override
        public void tick() {
            if (this.target == null) return;
            this.mob.getLookControl().setLookAt(this.target, 20.0F, 20.0F);
            if (this.mob.distanceToSqr(this.target) > 18.0D) {
                this.mob.getNavigation().moveTo(this.target, this.speed);
            } else {
                this.mob.getNavigation().stop();
            }

            if (this.mob.tickCount % 175 == 0 && this.mob.distanceToSqr(this.target) < 14.0D * 14.0D) {
                this.mob.level().playSound(null, this.mob.blockPosition(),
                        SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 0.22F, 0.48F);
            }
        }
    }
}
