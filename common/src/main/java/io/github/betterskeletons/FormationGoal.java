package io.github.betterskeletons;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.phys.Vec3;

public final class FormationGoal extends Goal {
    private final Skeleton skeleton;
    private long nextPath;

    public FormationGoal(Skeleton skeleton) {
        this.skeleton = skeleton;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        Patrols.Group group = Patrols.group(skeleton);
        return group != null && group.targetFor(skeleton) == null;
    }

    @Override
    public void start() {
        nextPath = 0;
    }

    @Override
    public void stop() {
        skeleton.getNavigation().stop();
    }

    @Override
    public void tick() {
        long tick = skeleton.level().getGameTime();
        if (tick < nextPath) {
            return;
        }
        nextPath = tick + 12;
        Patrols.Group group = Patrols.group(skeleton);
        if (group == null) {
            return;
        }
        Vec3 destination = group.destination(skeleton, tick);
        if (destination != null && skeleton.distanceToSqr(destination) > 2.25) {
            skeleton.getNavigation().moveTo(destination.x, destination.y, destination.z,
                    skeleton.isPassenger() ? 0.85 : 1.0);
        }
    }
}
