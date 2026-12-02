package io.github.betterskeletons;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class SkeletonBowGoal extends Goal {
    private final Skeleton skeleton;
    private long nextShot;
    private long nextPositionCheck;
    private boolean clearShot;

    public SkeletonBowGoal(Skeleton skeleton) {
        this.skeleton = skeleton;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return skeleton.level() instanceof ServerLevel && hasBow() && target() != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        skeleton.setAggressive(true);
        nextPositionCheck = 0;
    }

    @Override
    public void stop() {
        skeleton.setAggressive(false);
        skeleton.stopUsingItem();
        skeleton.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = target();
        if (target == null) {
            return;
        }
        long tick = skeleton.level().getGameTime();
        skeleton.getLookControl().setLookAt(target, 30, 30);

        if (tick >= nextPositionCheck) {
            clearShot = BowTrajectory.find(skeleton, target) != null;
            nextPositionCheck = tick + 12;
            if (clearShot) {
                skeleton.getNavigation().stop();
            } else {
                skeleton.getNavigation().moveTo(target, 1.15);
            }
        }
        if (!clearShot) {
            skeleton.stopUsingItem();
            return;
        }

        if (!skeleton.isUsingItem()) {
            skeleton.startUsingItem(bowHand());
        }
        Patrols.Group group = Patrols.group(skeleton);
        int drawTime = group == null ? 20 : 12;
        boolean ready = skeleton.getTicksUsingItem() >= drawTime && (group == null || group.mayFire(skeleton, tick));
        if (tick < nextShot || !ready) {
            return;
        }

        Vec3 velocity = BowTrajectory.find(skeleton, target);
        if (velocity == null) {
            nextPositionCheck = tick;
            return;
        }
        if (shoot(velocity) && group != null) {
            group.fired(skeleton);
        }
        skeleton.stopUsingItem();
        nextShot = tick + (group == null ? 20 : 16);
    }

    private LivingEntity target() {
        Patrols.Group group = Patrols.group(skeleton);
        return group == null
                ? Patrols.validTarget(skeleton, skeleton.getTarget())
                : group.targetFor(skeleton);
    }

    private boolean hasBow() {
        return skeleton.getItemInHand(bowHand()).is(Items.BOW);
    }

    private InteractionHand bowHand() {
        return skeleton.getMainHandItem().is(Items.BOW) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    private boolean shoot(Vec3 velocity) {
        var bow = skeleton.getItemInHand(bowHand());
        AbstractArrow arrow = ProjectileUtil.getMobArrow(skeleton, skeleton.getProjectile(bow), 1.0F);
        if (Patrols.isPatrolSkeleton(skeleton)) {
            arrow.addTag(Patrols.PATROL_ARROW_TAG);
        }
        Vec3 origin = BowTrajectory.origin(skeleton);
        arrow.setPos(origin.x, origin.y, origin.z);
        arrow.shoot(velocity.x, velocity.y, velocity.z, (float) velocity.length(), 0);
        if (!skeleton.level().addFreshEntity(arrow)) {
            return false;
        }
        skeleton.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 0.9F + skeleton.getRandom().nextFloat() * 0.2F);
        return true;
    }
}
