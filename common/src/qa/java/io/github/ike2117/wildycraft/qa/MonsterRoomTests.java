package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/** Gielinor's monster rooms: vanilla's, with the mobs of each region and loot of their own. */
final class MonsterRoomTests {
    /** The width in chunks of the square that is searched in each land. */
    private static final int CHUNKS = 14;
    /** In all lands together. The desert has few, as no cave cuts its sand. */
    private static final int FEWEST_ROOMS = 15;
    private static final int FEWEST_STACKS = 3;
    private static final Set<String> VANILLA = Set.of("zombie", "skeleton", "spider");
    /** One land of each region, with the mob that most of its rooms have first and then the others. */
    private static final Map<GielinorBiome, List<String>> LANDS = Map.of(
            GielinorBiome.MORYTANIA_FOREST, List.of("zombie", "skeleton", "spider"),
            GielinorBiome.KHARIDIAN_DESERT, List.of("husk", "skeleton", "spider"),
            GielinorBiome.TROLL_COUNTRY, List.of("stray", "zombie", "spider"),
            GielinorBiome.KARAMJA_JUNGLE, List.of("cave_spider", "spider", "skeleton"),
            GielinorBiome.WILDERNESS, List.of("skeleton", "zombie", "spider"));

    /** What was found: the mobs of the spawners, what was in the chests, and how many chests and how many rooms with a dark place there were. */
    private record Found(List<String> mobs, List<ItemStack> loot, int[] counts) {
        private Found() {
            this(new ArrayList<>(), new ArrayList<>(), new int[2]);
        }
    }

    private MonsterRoomTests() {
    }

    static void rooms(QaServerContext q) {
        // In Peaceful no spawner works.
        q.cmd("difficulty easy");
        try {
            searchAll(q);
        } finally {
            q.cmd("difficulty peaceful");
        }
    }

    private static void searchAll(QaServerContext q) {
        Found all = new Found();
        int usual = 0;
        for (Map.Entry<GielinorBiome, List<String>> land : LANDS.entrySet()) {
            Found found = search(q, land.getKey());
            List<String> mobs = found.mobs();
            q.note(land.getKey().path() + ": " + mobs + ", " + found.counts()[0] + " chests, " + found.counts()[1] + " dark");
            QaServerContext.check(!mobs.isEmpty(), "no monster rooms in " + land.getKey().path());
            QaServerContext.check(land.getValue().containsAll(mobs), "mobs that do not belong in " + land.getKey().path() + ": " + mobs);
            usual += (int) mobs.stream().filter(land.getValue().get(0)::equals).count();
            all.mobs().addAll(mobs);
            all.loot().addAll(found.loot());
            all.counts()[0] += found.counts()[0];
            all.counts()[1] += found.counts()[1];
        }
        QaServerContext.check(all.mobs().size() >= FEWEST_ROOMS, "only " + all.mobs().size() + " monster rooms");
        QaServerContext.check(usual * 2 > all.mobs().size(), "only " + usual + " of " + all.mobs().size() + " rooms have the usual mob of their land");
        Found plain = search(q, GielinorBiome.VARLAMORE_SAVANNAH);
        QaServerContext.check(!plain.mobs().isEmpty() && VANILLA.containsAll(plain.mobs()), "elsewhere there should be vanilla's mobs: " + plain.mobs());
        int chests = all.counts()[0];
        QaServerContext.check(chests > 0 && all.loot().size() >= FEWEST_STACKS * chests, all.loot().size() + " stacks in " + chests + " chests");
        QaServerContext.check(all.counts()[1] * 2 > all.mobs().size(), "only " + all.counts()[1] + " of " + all.mobs().size() + " rooms are dark");
        QaServerContext.check(all.loot().stream().noneMatch(ItemStack::isDamaged), "damaged loot: " + all.loot());
    }

    private static Found search(QaServerContext q, GielinorBiome biome) {
        GielinorMap.Spot spot = GielinorMap.known(q).inside(biome);
        Found found = new Found();
        for (int i = 0; i < CHUNKS * CHUNKS; i++) {
            int chunkX = (spot.x() >> 4) + i % CHUNKS - CHUNKS / 2;
            int chunkZ = (spot.z() >> 4) + i / CHUNKS - CHUNKS / 2;
            q.server(() -> search(GielinorMap.level(q), chunkX, chunkZ, biome, found));
        }
        return found;
    }

    private static void search(ServerLevel level, int chunkX, int chunkZ, GielinorBiome biome, Found found) throws ReflectiveOperationException {
        LevelChunk chunk = level.getChunk(chunkX, chunkZ);
        for (BlockPos pos : List.copyOf(chunk.getBlockEntities().keySet())) {
            if (level.getBiome(pos).is(biome.key()) && level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
                inspect(level, pos, spawner, found);
            }
        }
    }

    private static void inspect(ServerLevel level, BlockPos pos, SpawnerBlockEntity spawner, Found found) throws ReflectiveOperationException {
        String id = QaServerCompat.spawnerMob(level, spawner);
        String at = id + " at " + pos.toShortString();
        QaServerContext.check(id.startsWith("minecraft:"), "a spawner without a mob: " + at);
        found.mobs().add(id.substring("minecraft:".length()));
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-3, 0, -3), pos.offset(3, 0, 3))) {
            if (level.getBlockEntity(near) instanceof ChestBlockEntity chest) {
                QaServerContext.equal(QaServerCompat.lootTable(chest), "wildycraft:chests/monster_room", "the loot in the room of the " + at);
                found.counts()[0]++;
                open(chest, found.loot());
            }
        }
        found.counts()[1] += mayWork(level, pos, id, at) ? 1 : 0;
    }

    /** Looking into a chest fills it. */
    private static void open(ChestBlockEntity chest, List<ItemStack> loot) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty()) {
                loot.add(stack);
            }
        }
    }

    /** Whether there is a dark place beside a spawner. Its mob has to be able to appear there: husks and strays need the sky, but not from a spawner. */
    private static boolean mayWork(ServerLevel level, BlockPos pos, String id, String at) {
        EntityType<?> type = EntityType.byString(id).orElseThrow();
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))) {
            BlockPos floor = near.below();
            if (level.getBlockState(near).isAir() && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                    && level.getMaxLocalRawBrightness(near) == 0) {
                QaServerContext.check(QaServerCompat.maySpawnerSpawn(type, level, near, RandomSource.create(42)),
                        "nothing would come out of the spawner: " + at);
                return true;
            }
        }
        return false;
    }
}
