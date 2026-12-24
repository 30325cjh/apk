package kr.lastclass.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** A quiet school-echo that freezes while the player looks directly at it. */
public final class EmptySeatEntity extends PathfinderMob {
    public EmptySeatEntity(EntityType<? extends EmptySeatEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.FOLLOW_RANGE, 34.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new StareApproachGoal(this, 0.98D));
    }

    private static final class StareApproachGoal extends Goal {
        private final EmptySeatEntity mob;
        private final double speed;
        private Player target;

        private StareApproachGoal(EmptySeatEntity mob, double speed) {
            this.mob = mob;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            this.target = this.mob.level().getNearestPlayer(this.mob, 30.0D);
            return this.target != null && this.mob.distanceToSqr(this.target) > 12.0D;
        }

        @Override
        public boolean canContinueToUse() {
            return this.target != null && this.target.isAlive()
                    && this.mob.distanceToSqr(this.target) < 30.0D * 30.0D;
        }

        @Override
        public void tick() {
            if (this.target == null) return;
            this.mob.getLookControl().setLookAt(this.target, 25.0F, 25.0F);
            if (isBeingWatched(this.target, this.mob)) {
                this.mob.getNavigation().stop();
                return;
            }
            if (this.mob.distanceToSqr(this.target) > 12.0D) {
                this.mob.getNavigation().moveTo(this.target, this.speed);
            } else {
                this.mob.getNavigation().stop();
            }

            if (this.mob.tickCount % 105 == 0 && this.mob.distanceToSqr(this.target) < 15.0D * 15.0D) {
                this.mob.level().playSound(null, this.mob.blockPosition(),
                        SoundEvents.BOOK_PAGE_TURN, SoundSource.AMBIENT, 0.32F, 0.55F);
            }
        }

        private static boolean isBeingWatched(Player player, EmptySeatEntity mob) {
            Vec3 look = player.getViewVector(1.0F).normalize();
            Vec3 toMob = mob.position().add(0.0D, 0.8D, 0.0D)
                    .subtract(player.getEyePosition()).normalize();
            return look.dot(toMob) > 0.78D && player.hasLineOfSight(mob);
        }
    }
}
