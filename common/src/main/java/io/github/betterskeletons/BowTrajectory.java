package io.github.betterskeletons;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class BowTrajectory {
    private static final double DRAG = 0.99F;
    private static final double GRAVITY = 0.05F;

    private BowTrajectory() {}

    static Vec3 find(LivingEntity shooter, LivingEntity target) {
        Vec3 origin = origin(shooter);
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.55, 0);
        double distance = origin.distanceTo(aim);
        if (distance > 38) {
            return null;
        }

        // A visible enemy gets a flatter shot. Occluded enemies get progressively higher arcs.
        int firstTick = Math.max(2, (int) Math.ceil(distance / 1.6));
        for (int ticks = firstTick; ticks <= 44; ticks += 2) {
            double dragSum = (1 - Math.pow(DRAG, ticks)) / (1 - DRAG);
            Vec3 drop = new Vec3(0, GRAVITY * (ticks - dragSum) / (1 - DRAG), 0);
            Vec3 velocity = aim.subtract(origin).add(drop).scale(1 / dragSum);
            if (velocity.lengthSqr() <= 1.75 * 1.75 && isClear(shooter, origin, velocity, ticks)) {
                return velocity;
            }
        }
        return null;
    }

    static Vec3 origin(LivingEntity shooter) {
        return shooter.getEyePosition().add(0, -0.1, 0);
    }

    private static boolean isClear(LivingEntity shooter, Vec3 position, Vec3 velocity, int ticks) {
        for (int step = 0; step < ticks; step++) {
            Vec3 next = position.add(velocity);
            ClipContext clip = new ClipContext(position, next, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.WATER, shooter);
            if (shooter.level().clip(clip).getType() != HitResult.Type.MISS) {
                return false;
            }
            position = next;
            velocity = velocity.scale(DRAG).add(0, -GRAVITY, 0);
        }
        return true;
    }
}
