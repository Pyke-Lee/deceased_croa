package kr.pyke.deceased_croa.config;

import com.google.gson.annotations.SerializedName;
import kr.pyke.deceased_croa.DeceasedCroa;

import java.util.ArrayList;
import java.util.List;

public class HordeConfig {
    @SerializedName("normal_horde_mobs")
    public List<MobEntry> normal_hordeMobs = new ArrayList<>();

    @SerializedName("special_horde_mobs")
    public List<MobEntry> special_hordeMobs = new ArrayList<>();

    @SerializedName("server_horde_mobs")
    public List<MobEntry> server_horde_mobs = new ArrayList<>();

    @SerializedName("normal_spawn_interval")
    public int normal_spawn_interval = 10;

    @SerializedName("special_spawn_interval")
    public int special_spawn_interval = 10;

    @SerializedName("server_spawn_interval")
    public int server_spawn_interval = 10;

    @SerializedName("spawn_radius")
    public int spawnRadius = 16;

    /** 플레이어와 이 거리보다 가까운 곳에는 소환하지 않습니다. */
    @SerializedName("spawn_min_distance")
    public int spawnMinDistance = 12;

    /** 모든 호드를 합쳐 한 틱에 소환하는 최대 마릿수 */
    @SerializedName("max_spawns_per_tick")
    public int maxSpawnsPerTick = 2;

    /** 서버 전체 호드가 한 번에 소환하는 총 마릿수. 인원이 많으면 나눠 가집니다. */
    @SerializedName("server_horde_max_total")
    public int serverHordeMaxTotal = 200;

    /** 월드에 적이 이만큼 있으면 줄어들 때까지 호드 소환을 미룹니다. InControl 의 제한과 같은 값이며, 0 이면 확인하지 않습니다. */
    @SerializedName("max_hostile_mobs")
    public int maxHostileMobs = 300;

    @SerializedName("glow_duration")
    public int glowDuration = 600;

    public static class MobEntry {
        public String entity;
        public int min_spawns;
        public int max_spawns;

        /** 설정 파일에 마릿수가 없으면 1마리로 읽습니다. */
        private MobEntry() {
            this(null, 1, 1);
        }

        public MobEntry(String id) {
            this(id, 1, 1);
        }

        public MobEntry(String entity, int min_spawns, int max_spawns) {
            this.entity = entity;
            this.min_spawns = min_spawns;
            this.max_spawns = max_spawns;

            if (this.min_spawns == 0 && this.max_spawns == 0) {
                this.min_spawns = 1;
                this.max_spawns = 1;
            }
        }
    }
}
