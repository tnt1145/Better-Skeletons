package io.github.betterskeletons.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Skeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NearestAttackableTargetGoal.class)
abstract class NearestAttackableTargetGoalMixin extends TargetGoal {
    @Shadow protected TargetingConditions targetConditions;

    protected NearestAttackableTargetGoalMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    @Inject(method = "findTarget", at = @At("HEAD"))
    private void betterSkeletons$refreshRange(CallbackInfo ci) {
        if (mob instanceof Skeleton) {
            // The vanilla goal snapshots the follow range before the patrol member is equipped.
            targetConditions.range(getFollowDistance());
        }
    }
}
