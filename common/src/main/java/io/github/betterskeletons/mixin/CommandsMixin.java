package io.github.betterskeletons.mixin;

import io.github.betterskeletons.Patrols;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
abstract class CommandsMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void betterSkeletons$register(Commands.CommandSelection selection, CommandBuildContext context,
                                         CallbackInfo ci) {
        Commands commands = (Commands) (Object) this;
        commands.getDispatcher().register(Commands.literal("betterskeletons")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("patrol")
                        .then(Commands.argument("position", BlockPosArgument.blockPos()).executes(command -> {
                            var source = command.getSource();
                            if (!Patrols.spawn(source.getLevel(), BlockPosArgument.getLoadedBlockPos(command, "position"))) {
                                source.sendFailure(Component.literal("无法生成巡逻队，请选择已加载、开阔且平坦的地面。"));
                                return 0;
                            }
                            source.sendSuccess(() -> Component.literal("已生成骷髅巡逻队：4 骑兵、4 步兵。"), true);
                            return 1;
                        }))));
    }
}
