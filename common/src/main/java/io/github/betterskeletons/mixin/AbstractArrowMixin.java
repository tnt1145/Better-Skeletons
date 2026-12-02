package io.github.betterskeletons.mixin;

import io.github.betterskeletons.Patrols;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractArrow.class)
abstract class AbstractArrowMixin {
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void betterSkeletons$skipPatrolAllies(Entity target, CallbackInfoReturnable<Boolean> result) {
        AbstractArrow arrow = (AbstractArrow) (Object) this;
        if (!arrow.level().isClientSide && Patrols.isPatrolAlly(target)
                && (arrow.getTags().contains(Patrols.PATROL_ARROW_TAG) || Patrols.isPatrolSkeleton(arrow.getOwner()))) {
            result.setReturnValue(false);
        }
    }
}
