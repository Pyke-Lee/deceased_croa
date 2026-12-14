package kr.pyke.deceased_croa.manager;

import kr.pyke.deceased_croa.DeceasedCroa;
import kr.pyke.deceased_croa.config.ConfigLoader;
import kr.pyke.deceased_croa.config.HordeConfig;
import kr.pyke.deceased_croa.type.HORDE_TYPE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HordeManager {
    /** 접속을 끊었거나 죽은 플레이어가 돌아온 뒤 호드를 다시 시작하기까지의 시간 */
    private static final int RESUME_DELAY = 100;
    private static final int RETRY_DELAY = 20;
    private static final int MAX_RETRIES = 5;
    private static final int POSITION_TRIES = 8;
    /** 소환 위치를 고를 최소한의 폭 */
    private static final int MIN_RING_WIDTH = 6;

    private static final Map<UUID, Deque<ActiveHorde>> HORDE_QUEUES = new ConcurrentHashMap<>();
    private static int turn = 0;

    private static class ActiveHorde {
        final HORDE_TYPE hordeType;
        final List<HordeConfig.MobEntry> entries;
        final int interval;
        final int glowDuration;
        final int minDistance;
        final int maxDistance;
        final double scale;
        int index = 0;
        int ticksUntilNext;

        EntityType<?> type;
        int remaining = 0;
        int retries = 0;
        List<BlockPos> positions;
        int nextPosition = 0;
        boolean waitLogged = false;

        int spawned = 0;
        int skipped = 0;

        ActiveHorde(HORDE_TYPE hordeType, List<HordeConfig.MobEntry> entries, int interval, HordeConfig config, double scale) {
            this.hordeType = hordeType;
            this.entries = entries;
            this.interval = interval;
            this.ticksUntilNext = interval;
            this.glowDuration = config.glowDuration;
            this.minDistance = Math.max(2, config.spawnMinDistance);
            this.maxDistance = Math.max(config.spawnRadius, this.minDistance + MIN_RING_WIDTH);
            this.scale = scale;
        }
    }

    /** @param participants 같은 이벤트로 동시에 호드를 받는 인원. SERVER 호드의 전체 마릿수를 나눌 때 씁니다. */
    public static void startHorde(ServerPlayer player, HORDE_TYPE hordeType, int participants) {
        HordeConfig config = ConfigLoader.getHordeConfig();

        List<HordeConfig.MobEntry> entries;
        int interval;
        double scale = 1.0;
        if (hordeType == HORDE_TYPE.NORMAL) {
            entries = config.normal_hordeMobs;
            interval = config.normal_spawn_interval;
        }
        else if (hordeType == HORDE_TYPE.SPECIAL) {
            entries = config.special_hordeMobs;
            interval = config.special_spawn_interval;
        }
        else {
            entries = config.server_horde_mobs;
            interval = config.server_spawn_interval;

            int total = participants * entries.stream().mapToInt(entry -> Math.max(entry.min_spawns, entry.max_spawns)).sum();
            if (total > config.serverHordeMaxTotal) { scale = Math.max(0, config.serverHordeMaxTotal) / (double) total; }
        }
        if (entries.isEmpty()) { return; }

        HORDE_QUEUES.computeIfAbsent(player.getUUID(), key -> new ArrayDeque<>()).addLast(new ActiveHorde(hordeType, entries, interval, config, scale));
    }

    public static void clear() { HORDE_QUEUES.clear(); }

    public static void tick(MinecraftServer server) {
        if (HORDE_QUEUES.isEmpty()) { return; }

        Map<ServerPlayer, ActiveHorde> ready = new LinkedHashMap<>();
        Iterator<Map.Entry<UUID, Deque<ActiveHorde>>> iterator = HORDE_QUEUES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Deque<ActiveHorde>> entry = iterator.next();
            Deque<ActiveHorde> queue = entry.getValue();

            ActiveHorde horde = queue.peekFirst();
            if (horde != null && horde.index >= horde.entries.size()) {
                DeceasedCroa.LOGGER.info("호드 종료: {} ({}마리 소환, {}마리 실패)", horde.hordeType, horde.spawned, horde.skipped);
                queue.removeFirst();
                horde = queue.peekFirst();
            }
            if (horde == null) {
                iterator.remove();
                continue;
            }

            // 부활하거나 다시 접속하면 플레이어 객체가 바뀌므로 매번 다시 찾습니다.
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                horde.ticksUntilNext = Math.max(horde.ticksUntilNext, RESUME_DELAY);
                horde.positions = null;
                continue;
            }

            if (horde.ticksUntilNext > 0) {
                --horde.ticksUntilNext;
                continue;
            }

            if (horde.remaining <= 0) { beginEntry(horde, player.getRandom()); }
            if (horde.remaining > 0) { ready.put(player, horde); }
        }

        if (!ready.isEmpty()) { spawnReady(new ArrayList<>(ready.entrySet())); }
    }

    /** 한 틱에 정해진 수만, 플레이어마다 번갈아 소환합니다. 위치 탐색도 한 틱에 한 명만 합니다. */
    private static void spawnReady(List<Map.Entry<ServerPlayer, ActiveHorde>> ready) {
        HordeConfig config = ConfigLoader.getHordeConfig();
        int budget = Math.max(1, config.maxSpawnsPerTick);
        Map<ServerLevel, Integer> hostiles = new HashMap<>();
        boolean searched = false;
        turn = (turn + 1) % ready.size();

        boolean progressed = true;
        while (budget > 0 && progressed) {
            progressed = false;
            for (int i = 0; i < ready.size() && budget > 0; ++i) {
                ServerPlayer player = ready.get((turn + i) % ready.size()).getKey();
                ActiveHorde horde = ready.get((turn + i) % ready.size()).getValue();
                if (horde.remaining <= 0 || horde.ticksUntilNext > 0) { continue; }

                // 적이 너무 많으면 자리가 날 때까지 기다렸다가 이어서 소환합니다.
                ServerLevel level = player.serverLevel();
                if (config.maxHostileMobs > 0 && hostiles.computeIfAbsent(level, HordeManager::countHostiles) >= config.maxHostileMobs) {
                    if (!horde.waitLogged) { DeceasedCroa.LOGGER.info("적이 {}마리 이상이라 호드 소환을 미룹니다: {}", config.maxHostileMobs, horde.hordeType); }
                    horde.waitLogged = true;
                    horde.positions = null;
                    continue;
                }

                if (horde.positions == null) {
                    if (searched) { continue; }
                    searched = true;
                    horde.positions = HordeSpawnFinder.find(level, player.blockPosition(), horde.minDistance, horde.maxDistance, player.getRandom());
                    horde.nextPosition = 0;
                }

                --budget;
                progressed = true;
                if (spawnOne(horde, player)) {
                    ++horde.spawned;
                    hostiles.computeIfPresent(level, (key, count) -> count + 1);
                    --horde.remaining;
                    horde.retries = 0;
                }
                else if (++horde.retries > MAX_RETRIES) {
                    DeceasedCroa.LOGGER.warn("호드 몬스터를 소환하지 못해 건너뜁니다: {} {}마리 (소환할 자리가 없거나 다른 모드가 막았습니다)", BuiltInRegistries.ENTITY_TYPE.getKey(horde.type), horde.remaining);
                    horde.skipped += horde.remaining;
                    horde.remaining = 0;
                }
                else {
                    horde.positions = null;
                    horde.ticksUntilNext = RETRY_DELAY;
                }

                if (horde.remaining <= 0) { finishEntry(horde); }
            }
        }
    }

    private static int countHostiles(ServerLevel level) {
        int count = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob && entity instanceof Enemy) { ++count; }
        }

        return count;
    }

    private static void beginEntry(ActiveHorde horde, RandomSource random) {
        HordeConfig.MobEntry entry = horde.entries.get(horde.index);
        int count = entry.min_spawns + (entry.max_spawns > entry.min_spawns ? random.nextInt(entry.max_spawns - entry.min_spawns + 1) : 0);
        if (horde.scale < 1.0) {
            double scaled = count * horde.scale;
            count = Mth.floor(scaled);
            if (random.nextDouble() < scaled - count) { ++count; }
        }

        horde.type = resolveType(entry.entity);
        if (horde.type == null) { DeceasedCroa.LOGGER.warn("호드 설정에 없는 몬스터가 있습니다: {}", entry.entity); }

        horde.remaining = horde.type == null ? 0 : count;
        horde.retries = 0;
        if (horde.remaining <= 0) { finishEntry(horde); }
    }

    private static void finishEntry(ActiveHorde horde) {
        ++horde.index;
        horde.positions = null;
        horde.ticksUntilNext = horde.interval;
    }

    private static boolean spawnOne(ActiveHorde horde, ServerPlayer player) {
        ServerLevel level = player.serverLevel();

        for (int i = 0; i < Math.min(POSITION_TRIES, horde.positions.size()); ++i) {
            BlockPos pos = horde.positions.get(horde.nextPosition++ % horde.positions.size());
            // 탐색한 뒤 플레이어가 다가왔거나 몸집이 커서 끼는 자리는 건너뜁니다.
            if (pos.distSqr(player.blockPosition()) < horde.minDistance * horde.minDistance) { continue; }
            if (!level.noCollision(horde.type.getAABB(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5))) { continue; }

            Entity entity = horde.type.create(level, null, null, pos, MobSpawnType.EVENT, false, false);
            if (!(entity instanceof LivingEntity livingEntity)) {
                if (entity != null) { entity.discard(); }
                return false;
            }
            if (!level.addFreshEntity(entity)) { continue; }

            if (entity instanceof Monster monster) { monster.setTarget(player); }
            livingEntity.addEffect(new MobEffectInstance(MobEffects.GLOWING, horde.glowDuration, 0, false, false, false));
            return true;
        }

        return false;
    }

    private static EntityType<?> resolveType(String id) {
        ResourceLocation resourceLocation = ResourceLocation.tryParse(id);
        if (resourceLocation == null) { return null; }

        Optional<EntityType<?>> optional = BuiltInRegistries.ENTITY_TYPE.getOptional(resourceLocation);
        return optional.orElse(null);
    }
}
