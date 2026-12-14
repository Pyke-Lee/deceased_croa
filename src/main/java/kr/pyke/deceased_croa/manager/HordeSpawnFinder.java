package kr.pyke.deceased_croa.manager;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** 몬스터가 플레이어에게 걸어서 올 수 있는 소환 위치를 찾습니다. */
public class HordeSpawnFinder {
    /** 이보다 적게 찾으면 다음 방법으로 찾은 위치를 더합니다. */
    private static final int ENOUGH = 8;
    private static final int MAX_NODES = 3072;
    private static final int MAX_DROP = 3;
    private static final int FLOOR_RANGE = 4;
    private static final int RANDOM_TRIES = 48;
    /** 카펫처럼 걷는 데 방해되지 않는 높이 */
    private static final double LOW_SHAPE = 0.2;

    private record Node(BlockPos pos, int steps) { }

    private HordeSpawnFinder() { }

    /** 걸어서 올 수 있는 곳, 같은 층 근처, 지표면 순서로 찾습니다. 모두 minDistance 이상 떨어져 있습니다. */
    public static List<BlockPos> find(ServerLevel level, BlockPos center, int minDistance, int maxDistance, RandomSource random) {
        List<BlockPos> result = findReachable(level, center, minDistance, maxDistance, random);
        if (result.size() < ENOUGH) { addNearby(result, level, center, minDistance, maxDistance, random, false); }
        if (result.size() < ENOUGH) { addNearby(result, level, center, minDistance, maxDistance, random, true); }

        return result;
    }

    static List<BlockPos> findReachable(ServerLevel level, BlockPos center, int minDistance, int maxDistance, RandomSource random) {
        ObjectArrayList<BlockPos> found = new ObjectArrayList<>();
        BlockPos start = findStart(level, center);
        if (start == null) { return found; }

        Deque<Node> queue = new ArrayDeque<>();
        Deque<Node> behindDoors = new ArrayDeque<>();
        LongSet visited = new LongOpenHashSet();
        queue.add(new Node(start, 0));
        visited.add(start.asLong());

        while (visited.size() < MAX_NODES) {
            // 닫힌 문 너머는 열린 길에서 자리를 충분히 찾지 못했을 때만 살펴봅니다.
            if (queue.isEmpty()) {
                if (behindDoors.isEmpty() || found.size() >= ENOUGH) { break; }
                queue.addAll(behindDoors);
                behindDoors.clear();
            }

            Node node = queue.poll();
            BlockPos pos = node.pos();
            double distance = pos.distSqr(center);
            if (distance >= minDistance * minDistance && distance <= maxDistance * maxDistance && canSpawnAt(level, pos)) { found.add(pos); }
            // 좀비의 길 찾기 거리(약 24칸)보다 멀리 돌아와야 하는 자리는 쓰지 않습니다.
            if (node.steps() >= maxDistance * 3 / 2) { continue; }

            for (Direction direction : Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= MAX_DROP; ++dy) {
                    BlockPos next = pos.relative(direction).above(dy);
                    if (Math.abs(next.getX() - center.getX()) > maxDistance || Math.abs(next.getZ() - center.getZ()) > maxDistance) { continue; }
                    if (visited.contains(next.asLong()) || !level.isLoaded(next) || !canStand(level, next) || !canMove(level, next, pos, dy)) { continue; }

                    visited.add(next.asLong());
                    boolean door = isClosedDoor(level.getBlockState(next)) || isClosedDoor(level.getBlockState(next.above()));
                    (door ? behindDoors : queue).add(new Node(next, node.steps() + 1));
                }
            }
        }

        // 다른 층은 계단까지 돌아와야 해서 길을 못 찾는 경우가 많으므로, 같은 층 자리가 부족할 때만 씁니다.
        ObjectArrayList<BlockPos> sameFloor = new ObjectArrayList<>();
        for (BlockPos pos : found) {
            if (Math.abs(pos.getY() - start.getY()) <= FLOOR_RANGE) { sameFloor.add(pos); }
        }

        ObjectArrayList<BlockPos> result = sameFloor.size() >= ENOUGH ? sameFloor : found;
        Util.shuffle(result, random);
        return result;
    }

    private static void addNearby(List<BlockPos> result, ServerLevel level, BlockPos center, int minDistance, int maxDistance, RandomSource random, boolean surface) {
        for (int i = 0; i < RANDOM_TRIES && result.size() < ENOUGH; ++i) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = minDistance + 1 + random.nextDouble() * Math.max(0, maxDistance - minDistance - 1);
            int x = center.getX() + Mth.floor(Math.cos(angle) * distance + 0.5);
            int z = center.getZ() + Mth.floor(Math.sin(angle) * distance + 0.5);
            if (!level.isLoaded(new BlockPos(x, center.getY(), z))) { continue; }

            if (surface) {
                BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (canSpawnAt(level, pos)) { result.add(pos); }
                continue;
            }

            for (int offset = 0; offset <= FLOOR_RANGE * 2; ++offset) {
                int dy = (offset % 2 == 0) ? offset / 2 : -(offset + 1) / 2;
                BlockPos pos = new BlockPos(x, center.getY() + dy, z);
                if (canSpawnAt(level, pos)) {
                    result.add(pos);
                    break;
                }
            }
        }
    }

    /** 플레이어가 점프 중이거나 반 블록 위에 있어도 서 있는 자리를 찾습니다. */
    private static BlockPos findStart(ServerLevel level, BlockPos center) {
        if (canStand(level, center)) { return center; }
        if (canStand(level, center.above())) { return center.above(); }

        for (int dy = 1; dy <= FLOOR_RANGE; ++dy) {
            BlockPos pos = center.below(dy);
            if (canStand(level, pos)) { return pos; }
            if (!isPassable(level, pos)) { break; }
        }

        // 블록 모서리에 걸쳐 서 있는 경우
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos pos = center.relative(direction);
            if (canStand(level, pos)) { return pos; }
        }

        return null;
    }

    /** 몬스터가 from 에서 to 로 한 칸 올라오거나 뛰어내릴 때 머리가 걸리지 않는지 확인합니다. */
    private static boolean canMove(ServerLevel level, BlockPos from, BlockPos to, int dy) {
        if (dy < 0) { return isPassable(level, from.above(2)); }
        for (int i = 0; i < dy; ++i) {
            if (!isPassable(level, to.above(2 + i))) { return false; }
        }

        return true;
    }

    private static boolean canSpawnAt(ServerLevel level, BlockPos pos) {
        if (!canStand(level, pos)) { return false; }

        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DoorBlock || !state.getFluidState().isEmpty() || state.is(BlockTags.FIRE)) { return false; }

        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    private static boolean canStand(ServerLevel level, BlockPos pos) {
        if (!isPassable(level, pos) || !isPassable(level, pos.above())) { return false; }

        BlockPos below = pos.below();
        VoxelShape shape = level.getBlockState(below).getCollisionShape(level, below);
        if (shape.isEmpty()) { return false; }

        double top = shape.max(Direction.Axis.Y);
        return top > LOW_SHAPE && top <= 1.0;
    }

    private static boolean isPassable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) { return true; }
        if (state.getFluidState().is(FluidTags.LAVA)) { return false; }
        if (state.getBlock() instanceof DoorBlock) { return state.getValue(DoorBlock.OPEN) || DoorBlock.isWoodenDoor(state); }

        VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() || shape.max(Direction.Axis.Y) <= LOW_SHAPE;
    }

    private static boolean isClosedDoor(BlockState state) {
        return state.getBlock() instanceof DoorBlock && !state.getValue(DoorBlock.OPEN);
    }
}
