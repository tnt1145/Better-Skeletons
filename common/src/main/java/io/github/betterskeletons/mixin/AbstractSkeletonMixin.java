package io.github.betterskeletons.mixin;

import io.github.betterskeletons.FormationGoal;
import io.github.betterskeletons.SkeletonBowGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSkeleton.class)
abstract class AbstractSkeletonMixin extends Monster {
    @Shadow @Final private RangedBowAttackGoal<AbstractSkeleton> bowGoal;
    @Unique private SkeletonBowGoal betterSkeletons$bow;

    protected AbstractSkeletonMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Inject(method = "registerGoals", at = @At("RETURN"))
    private void betterSkeletons$registerGoals(CallbackInfo ci) {
        if (!((Object) this instanceof Skeleton skeleton)) {
            return;
        }
        goalSelector.addGoal(4, new FormationGoal(skeleton));
        for (var wrapped : targetSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof NearestAttackableTargetGoal<?> goal) {
                goal.setUnseenMemoryTicks(120);
            }
        }
    }

    @Inject(method = "reassessWeaponGoal", at = @At("RETURN"))
    private void betterSkeletons$replaceBow(CallbackInfo ci) {
        if (!((Object) this instanceof Skeleton skeleton) || skeleton.level().isClientSide) {
            return;
        }
        if (betterSkeletons$bow == null) {
            betterSkeletons$bow = new SkeletonBowGoal(skeleton);
        }
        goalSelector.removeGoal(bowGoal);
        boolean hasBow = skeleton.getMainHandItem().is(Items.BOW) || skeleton.getOffhandItem().is(Items.BOW);
        if (!hasBow) {
            goalSelector.removeGoal(betterSkeletons$bow);
        } else if (goalSelector.getAvailableGoals().stream().noneMatch(goal -> goal.getGoal() == betterSkeletons$bow)) {
            goalSelector.addGoal(4, betterSkeletons$bow);
        }
    }
}
