package io.github.betterskeletons.mixin;

import io.github.betterskeletons.Patrols;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void betterSkeletons$tick(BooleanSupplier hasTime, CallbackInfo ci) {
        Patrols.tick((ServerLevel) (Object) this);
    }
}
