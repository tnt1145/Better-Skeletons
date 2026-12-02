package io.github.betterskeletons.mixin;

import io.github.betterskeletons.Patrols;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HurtByTargetGoal.class)
abstract class HurtByTargetGoalMixin extends TargetGoal {
    protected HurtByTargetGoalMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void betterSkeletons$ignorePatrolAllies(CallbackInfoReturnable<Boolean> result) {
        if (Patrols.isPatrolSkeleton(mob) && Patrols.isPatrolAlly(mob.getLastHurtByMob())) {
            result.setReturnValue(false);
        }
    }
}
