package io.github.betterskeletons;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class Patrols {
    public static final String MOUNT_TAG = "better_skeletons.mount";
    public static final String PATROL_ARROW_TAG = "better_skeletons.patrol_arrow";
    private static final String MEMBER_TAG = "better_skeletons.patrol.";
    private static final Map<ServerLevel, Patrols> LEVELS = new WeakHashMap<>();
    private static final int SIZE = 8;
    private static final int[] COLUMNS = {-5, -2, 2, 5};
    private static final int VOLLEY_DELAY = 52;
    private static final int ALTERNATE_DELAY = 8;

    private final Map<UUID, Group> groups = new HashMap<>();
    private long nextSpawnCheck = -1;

    private Patrols() {}

    private static Patrols of(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, unused -> new Patrols());
    }

    public static void tick(ServerLevel level) {
        long tick = level.getGameTime();
        Patrols patrols = of(level);
        if (tick % 200 == 0) {
            patrols.groups.values().removeIf(group -> tick - group.lastUpdate > 1200);
        }
        if (patrols.nextSpawnCheck == -1) {
            patrols.nextSpawnCheck = tick + 1200;
        }
        if (tick < patrols.nextSpawnCheck) {
            return;
        }

        RandomSource random = level.getRandom();
        patrols.nextSpawnCheck = tick + 3600 + random.nextInt(3601);
        if (level.dimension() != Level.OVERWORLD || level.isDay() || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || !level.getGameRules().getBoolean(GameRules.RULE_DO_PATROL_SPAWNING)
                || random.nextInt(5) >= 2) {
            return;
        }

        List<ServerPlayer> players = level.players().stream()
                .filter(player -> !player.isSpectator() && !player.isCreative())
                .toList();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer player = players.get(random.nextInt(players.size()));
        if (!level.getEntitiesOfClass(Skeleton.class, player.getBoundingBox().inflate(96),
                skeleton -> membership(skeleton) != null).isEmpty()) {
            return;
        }
        for (int attempt = 0; attempt < 5; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int distance = 35 + random.nextInt(21);
            BlockPos center = player.blockPosition().offset((int) (Math.cos(angle) * distance), 0,
                    (int) (Math.sin(angle) * distance));
            if (players.stream().noneMatch(other -> horizontalDistanceSqr(other, center) < 32 * 32)
                    && spawn(level, center)) {
                return;
            }
        }
    }

    public static boolean spawn(ServerLevel level, BlockPos center) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        List<BlockPos> positions = new ArrayList<>(SIZE);
        for (int slot = 0; slot < SIZE; slot++) {
            BlockPos column = center.offset(COLUMNS[slot % 4], 0, slot < 4 ? -2 : 2);
            BlockPos surface = findSurface(level, column);
            if (surface == null || !level.canSeeSky(surface)
                    || (!positions.isEmpty() && Math.abs(surface.getY() - positions.get(0).getY()) > 3)
                    || (slot < 4 && !level.getBlockState(surface.above(2)).getCollisionShape(level,
                            surface.above(2)).isEmpty())) {
                return false;
            }
            positions.add(surface);
        }

        UUID patrolId = UUID.randomUUID();
        List<Entity> spawned = new ArrayList<>(SIZE + 4);
        for (int slot = 0; slot < SIZE; slot++) {
            BlockPos pos = positions.get(slot);
            Skeleton skeleton = EntityType.SKELETON.create(level);
            SkeletonHorse horse = slot < 4 ? EntityType.SKELETON_HORSE.create(level) : null;
            if (skeleton == null || (slot < 4 && horse == null)) {
                return discard(spawned);
            }
            skeleton.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180, 0);
            skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            skeleton.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(38);
            skeleton.addTag(MEMBER_TAG + patrolId + "." + slot);
            ItemStack helmet = new ItemStack(Items.LEATHER_HELMET);
            ((DyeableLeatherItem) helmet.getItem()).setColor(helmet,
                    slot == 0 ? DyeColor.ORANGE.getFireworkColor()
                            : slot < 4 ? DyeColor.BLUE.getFireworkColor() : DyeColor.GRAY.getFireworkColor());
            skeleton.setItemSlot(EquipmentSlot.HEAD, helmet);
            skeleton.setDropChance(EquipmentSlot.HEAD, 0);
            skeleton.setDropChance(EquipmentSlot.MAINHAND, 0);

            if (horse != null) {
                horse.moveTo(skeleton.getX(), skeleton.getY(), skeleton.getZ(), 180, 0);
                horse.addTag(MOUNT_TAG);
                if (!level.noCollision(horse) || !level.addFreshEntity(horse)) {
                    return discard(spawned);
                }
                spawned.add(horse);
                if (!skeleton.startRiding(horse, true)) {
                    return discard(spawned);
                }
            } else if (!level.noCollision(skeleton)) {
                return discard(spawned);
            }
            if (!level.addFreshEntity(skeleton)) {
                skeleton.stopRiding();
                return discard(spawned);
            }
            spawned.add(skeleton);
        }
        return true;
    }

    private static boolean discard(List<Entity> entities) {
        for (int index = entities.size() - 1; index >= 0; index--) {
            entities.get(index).discard();
        }
        return false;
    }

    private static BlockPos findSurface(ServerLevel level, BlockPos column) {
        if (!level.getWorldBorder().isWithinBounds(column) || !level.isPositionEntityTicking(column)) {
            return null;
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        return level.getFluidState(pos.below()).isEmpty()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                ? pos : null;
    }

    private static double horizontalDistanceSqr(Entity entity, BlockPos pos) {
        double dx = entity.getX() - (pos.getX() + 0.5);
        double dz = entity.getZ() - (pos.getZ() + 0.5);
        return dx * dx + dz * dz;
    }

    private record Membership(UUID id, int slot) {}

    private static Membership membership(Skeleton skeleton) {
        for (String tag : skeleton.getTags()) {
            if (tag.startsWith(MEMBER_TAG) && tag.length() == MEMBER_TAG.length() + 38) {
                int offset = MEMBER_TAG.length();
                int slot = tag.charAt(offset + 37) - '0';
                if (tag.charAt(offset + 36) != '.' || slot < 0 || slot >= SIZE) {
                    continue;
                }
                try {
                    return new Membership(UUID.fromString(tag.substring(offset, offset + 36)), slot);
                } catch (IllegalArgumentException ignored) {
                    // An unrelated or manually edited tag does not enroll this skeleton.
                }
            }
        }
        return null;
    }

    static Group group(Skeleton skeleton) {
        if (!(skeleton.level() instanceof ServerLevel level)) {
            return null;
        }
        Membership membership = membership(skeleton);
        if (membership == null) {
            return null;
        }
        Group group = of(level).groups.computeIfAbsent(membership.id(), Group::new);
        group.update(level, skeleton);
        return group;
    }

    public static boolean isPatrolSkeleton(Entity entity) {
        return entity instanceof Skeleton skeleton && membership(skeleton) != null;
    }

    public static boolean isPatrolAlly(Entity entity) {
        return isPatrolSkeleton(entity)
                || entity instanceof SkeletonHorse horse && horse.getTags().contains(MOUNT_TAG);
    }

    static LivingEntity validTarget(Skeleton skeleton, LivingEntity target) {
        if (target == null || !target.isAlive() || !skeleton.canAttack(target)
                || isPatrolSkeleton(skeleton) && isPatrolAlly(target)
                || target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return null;
        }
        return target;
    }

    static final class Group {
        private final UUID id;
        private long lastUpdate = Long.MIN_VALUE;
        private long lastSeen;
        private UUID target;
        private UUID leader;
        private long nextFire;
        private boolean engaged;
        private boolean volley;
        private int firingSlot = -1;
        private int lastFiredSlot = -1;
        private Vec3 waypoint;
        private Vec3 forward = new Vec3(0, 0, -1);
        private long nextWaypoint;

        private Group(UUID id) {
            this.id = id;
        }

        private void update(ServerLevel level, Skeleton member) {
            long tick = level.getGameTime();
            if (lastUpdate == tick) {
                return;
            }
            lastUpdate = tick;
            List<Skeleton> roster = level.getEntitiesOfClass(Skeleton.class, member.getBoundingBox().inflate(56),
                    other -> {
                        Membership membership = membership(other);
                        return other.isAlive() && membership != null && membership.id().equals(id);
                    });
            roster.sort(Comparator.comparingInt(other -> membership(other).slot()));
            if (roster.isEmpty()) {
                return;
            }

            Skeleton front = roster.get(0);
            leader = front.getUUID();
            Vec3 center = Vec3.ZERO;
            for (Skeleton other : roster) {
                center = center.add(other.position());
            }
            center = center.scale(1.0 / roster.size());

            LivingEntity observed = null;
            double nearest = Double.POSITIVE_INFINITY;
            for (Skeleton other : roster) {
                LivingEntity candidate = validTarget(other, other.getTarget());
                if (candidate != null && (other.getSensing().hasLineOfSight(candidate)
                        || other.getLastHurtByMob() == candidate && other.getLastHurtByMobTimestamp() + 100 >= other.tickCount)) {
                    double distance = candidate.distanceToSqr(center);
                    if (distance < nearest) {
                        observed = candidate;
                        nearest = distance;
                    }
                }
            }
            if (observed != null) {
                lastSeen = tick;
                target = observed.getUUID();
            }

            LivingEntity current = targetFor(front);
            firingSlot = -1;
            volley = false;
            if (current == null) {
                engaged = false;
                return;
            }
            if (!engaged) {
                engaged = true;
                nextFire = tick + 20;
            }
            if (tick < nextFire) {
                return;
            }
            if (current.distanceToSqr(center) > 16 * 16) {
                volley = true;
                nextFire = tick + VOLLEY_DELAY;
                return;
            }

            // Rotate through the surviving slots, skipping members that cannot complete a shot.
            for (int offset = 1; offset <= SIZE; offset++) {
                int slot = Math.floorMod(lastFiredSlot + offset, SIZE);
                for (Skeleton other : roster) {
                    if (membership(other).slot() == slot && !other.isNoAi() && other.getTicksUsingItem() >= 12
                            && (other.getMainHandItem().is(Items.BOW) || other.getOffhandItem().is(Items.BOW))
                            && validTarget(other, current) != null && BowTrajectory.find(other, current) != null) {
                        firingSlot = slot;
                        nextFire = tick + ALTERNATE_DELAY;
                        return;
                    }
                }
            }
            nextFire = tick + ALTERNATE_DELAY;
        }

        LivingEntity targetFor(Skeleton member) {
            ServerLevel level = (ServerLevel) member.level();
            if (target == null || level.getGameTime() - lastSeen > 100
                    || !(level.getEntity(target) instanceof LivingEntity current)
                    || member.distanceToSqr(current) > 38 * 38) {
                return null;
            }
            return validTarget(member, current);
        }

        boolean mayFire(Skeleton member, long tick) {
            return lastUpdate == tick && (volley || firingSlot == membership(member).slot());
        }

        void fired(Skeleton member) {
            if (!volley) {
                lastFiredSlot = membership(member).slot();
            }
        }

        Vec3 destination(Skeleton member, long tick) {
            ServerLevel level = (ServerLevel) member.level();
            if (leader == null || !(level.getEntity(leader) instanceof Skeleton front)) {
                return null;
            }
            if (tick >= nextWaypoint || waypoint == null || front.distanceToSqr(waypoint) < 4 * 4) {
                nextWaypoint = tick + 160;
                waypoint = null;
                RandomSource random = front.getRandom();
                for (int attempt = 0; attempt < 4; attempt++) {
                    BlockPos pos = findSurface(level, front.blockPosition().offset(
                            random.nextInt(29) - 14, 0, random.nextInt(29) - 14));
                    if (pos != null && horizontalDistanceSqr(front, pos) > 8 * 8) {
                        waypoint = Vec3.atBottomCenterOf(pos);
                        Vec3 heading = waypoint.subtract(front.position());
                        forward = new Vec3(heading.x, 0, heading.z).normalize();
                        break;
                    }
                }
            }
            if (waypoint == null) {
                return null;
            }
            int slot = membership(member).slot();
            Vec3 side = new Vec3(-forward.z, 0, forward.x).scale((slot % 4 - 1.5) * 2.3);
            Vec3 offset = waypoint.add(side).add(forward.scale(slot < 4 ? 1.5 : -3));
            BlockPos ground = findSurface(level, BlockPos.containing(offset));
            return ground == null ? waypoint : Vec3.atBottomCenterOf(ground);
        }
    }
}
