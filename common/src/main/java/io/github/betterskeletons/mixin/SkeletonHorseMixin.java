package io.github.betterskeletons.mixin;

import io.github.betterskeletons.Patrols;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkeletonHorse.class)
abstract class SkeletonHorseMixin {
    @Unique private int betterSkeletons$unoccupiedTime;

    @Inject(method = "aiStep", at = @At("RETURN"))
    private void betterSkeletons$tick(CallbackInfo ci) {
        SkeletonHorse horse = (SkeletonHorse) (Object) this;
        if (horse.level().isClientSide || !horse.getTags().contains(Patrols.MOUNT_TAG)) {
            return;
        }
        if (horse.isVehicle() || horse.isTamed()) {
            betterSkeletons$unoccupiedTime = 0;
        } else if (++betterSkeletons$unoccupiedTime >= 2400) {
            horse.discard();
        }
    }
}
