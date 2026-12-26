package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** The groves of Gielinor's regions, on a field in the test world: the same in whatever order chunks are finished. */
final class GielinorGroveTests {
    /** The field's first chunk, and how many it has to each side. Only those inside its edge get trees. */
    private static final int CHUNK = 24;
    private static final int SIDE = 6;
    private static final int FLOOR = -30;
    private static final int TOP = FLOOR + 34;
    private static final int LIVING = LeavesBlock.DECAY_DISTANCE - 1;
    /** Each region's grove and the ground it stands on. */
    private static final Map<String, Block> GROVES = Map.ofEntries(Map.entry("kandarin", Blocks.GRASS_BLOCK),
            Map.entry("tirannwn", Blocks.GRASS_BLOCK), Map.entry("morytania_swamp", Blocks.MUD),
            Map.entry("morytania_forest", Blocks.GRASS_BLOCK), Map.entry("kharidian_desert", Blocks.SAND),
            Map.entry("kharidian_oasis", Blocks.GRASS_BLOCK), Map.entry("karamja_jungle", Blocks.GRASS_BLOCK),
            Map.entry("karamja_volcano", Blocks.BASALT), Map.entry("fremennik", Blocks.SNOW_BLOCK),
            Map.entry("troll_country", Blocks.TUFF), Map.entry("varlamore", Blocks.GRASS_BLOCK), Map.entry("beach", Blocks.SAND));
    /** Groves of which one wood has to have a certain part, in percent. */
    private static final List<Share> SHARES = List.of(new Share("kandarin", "wildycraft:maple_log", 8, 45),
            new Share("karamja_jungle", "wildycraft:palm_log", 60, 100), new Share("kharidian_oasis", "wildycraft:palm_log", 100, 100),
            new Share("varlamore", "minecraft:oak_log", 70, 100), new Share("morytania_swamp", "wildycraft:willow_log", 100, 100));

    private record Share(String grove, String wood, int least, int most) {
    }

    private GielinorGroveTests() {
    }

    static void sameInAnyOrder(QaContext q) {
        try {
            for (Map.Entry<String, Block> entry : GROVES.entrySet()) {
                String name = entry.getKey();
                ConfiguredFeature<?, ?> grove = q.server(() -> anywhere(q.level(), name));
                Map<BlockPos, BlockState> first = q.server(() -> grown(q.level(), grove, entry.getValue(), 1));
                for (int step : new int[] {-1, 7}) {
                    Map<BlockPos, BlockState> other = q.server(() -> grown(q.level(), grove, entry.getValue(), step));
                    Set<BlockPos> differ = new HashSet<>(first.keySet());
                    differ.addAll(other.keySet());
                    differ.removeIf(pos -> first.getOrDefault(pos, Blocks.AIR.defaultBlockState())
                            .equals(other.getOrDefault(pos, Blocks.AIR.defaultBlockState())));
                    QaContext.check(differ.isEmpty(), differ.size() + " of " + first.size() + " blocks of " + name
                            + " depend on the order of the chunks: " + differ.stream().limit(5)
                            .map(pos -> pos.toShortString() + " " + first.get(pos) + " or " + other.get(pos)).toList());
                }
                q.server(() -> sound(q.level(), name, first));
                q.note(name + ": " + first.size() + " blocks");
            }
        } finally {
            q.server(() -> lay(q.level(), Blocks.AIR));
        }
    }

    /** A region's grove from the data files, without the biomes it is bound to and without its clearings. */
    private static ConfiguredFeature<?, ?> anywhere(ServerLevel level, String name) {
        RegistryOps<com.google.gson.JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        ResourceKey<ConfiguredFeature<?, ?>> key = ResourceKey.create(Registries.CONFIGURED_FEATURE, WildycraftMod.id("grove_" + name));
        ConfiguredFeature<?, ?> grove = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(key).value();
        JsonObject json = ConfiguredFeature.DIRECT_CODEC.encodeStart(ops, grove).result().orElseThrow().getAsJsonObject();
        JsonObject config = json.getAsJsonObject("config");
        config.remove("biome");
        config.remove("clearings");
        config.getAsJsonArray("trees").forEach(tree -> tree.getAsJsonObject().remove("beside"));
        // The field lies far below the heights that some trees grow at.
        config.getAsJsonArray("trees").forEach(tree -> tree.getAsJsonObject().remove("from"));
        return ConfiguredFeature.DIRECT_CODEC.parse(ops, json).result().orElseThrow();
    }

    /** Lets it grow in each chunk of the field, in steps of so many chunks around and around, and returns all that is there. */
    private static Map<BlockPos, BlockState> grown(ServerLevel level, ConfiguredFeature<?, ?> grove, Block ground, int step) {
        lay(level, ground);
        int inner = SIDE - 2;
        int chunks = inner * inner;
        for (int i = 0; i < chunks; i++) {
            int chunk = Math.floorMod(i * step, chunks);
            BlockPos corner = new BlockPos((CHUNK + 1 + chunk % inner) << 4, 0, (1 + chunk / inner) << 4);
            grove.place(level, level.getChunkSource().getGenerator(), RandomSource.create(i), corner);
        }
        Map<BlockPos, BlockState> found = new HashMap<>();
        for (BlockPos pos : field(FLOOR - 2, TOP)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && pos.getY() > height(pos.getX(), pos.getZ())) {
                found.put(pos.immutable(), state);
            }
        }
        return found;
    }

    private static Iterable<BlockPos> field(int from, int to) {
        return BlockPos.betweenClosed(CHUNK << 4, from, 0, ((CHUNK + SIDE) << 4) - 1, to, (SIDE << 4) - 1);
    }

    /** Low waves. */
    private static int height(int x, int z) {
        return FLOOR + (int) Math.round(1.6 * Math.sin(x / 9.0) + 1.2 * Math.cos(z / 7.0));
    }

    private static void lay(ServerLevel level, Block ground) {
        boolean clear = ground == Blocks.AIR;
        Block under = ground == Blocks.SAND ? Blocks.SANDSTONE : Blocks.DIRT;
        for (BlockPos pos : field(FLOOR - 6, TOP)) {
            int depth = height(pos.getX(), pos.getZ()) - pos.getY();
            Block block = depth < 0 || depth > 2 || clear ? Blocks.AIR : depth == 0 ? ground : under;
            if (!level.getBlockState(pos).is(block)) {
                level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ---- What has grown ----

    /** Nothing gives light, every plant can stay where it is, all leaves live, and the woods are mixed as they should be. */
    private static void sound(ServerLevel level, String name, Map<BlockPos, BlockState> grove) {
        QaContext.check(grove.size() > 40, "only " + grove.size() + " blocks grow in " + name);
        Map<BlockPos, BlockState> leaves = new HashMap<>();
        Map<BlockPos, Integer> alive = new HashMap<>();
        Map<String, Integer> woods = new HashMap<>();
        grove.forEach((pos, state) -> {
            QaContext.equal(state.getLightEmission(), 0, "light from " + state + " in " + name);
            QaContext.check(state.canSurvive(level, pos), state + " of " + name + " cannot stay at " + pos.toShortString());
            if (state.is(BlockTags.LEAVES)) {
                QaContext.check(!state.getValue(LeavesBlock.PERSISTENT), "leaves of " + name + " never fall");
                leaves.put(pos, state);
            } else if (state.is(BlockTags.LOGS)) {
                alive.put(pos, 0);
                woods.merge(QaContext.id(state).replace("_wood", "_log"), 1, Integer::sum);
            }
        });
        GielinorTreeTests.spread(alive, leaves, LIVING);
        List<BlockPos> dying = new ArrayList<>(leaves.keySet());
        dying.removeAll(alive.keySet());
        QaContext.check(dying.isEmpty(), dying.size() + " leaves of " + name + " are too far from wood: " + dying.stream().limit(5).toList());
        int all = woods.values().stream().mapToInt(Integer::intValue).sum();
        for (Share share : SHARES) {
            int part = share.grove().equals(name) ? 100 * woods.getOrDefault(share.wood(), 0) / Math.max(1, all) : share.least();
            QaContext.check(part >= share.least() && part <= share.most(), part + "% of the wood in " + share.grove() + " is "
                    + share.wood() + ": " + woods);
        }
    }

    /** Sunflowers stand whole, with both their halves. */
    static void sunflowers(QaContext q) {
        try {
            q.server(() -> {
                ServerLevel level = q.level();
                lay(level, Blocks.GRASS_BLOCK);
                ConfiguredFeature<?, ?> flowers = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                        .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, WildycraftMod.id("sunflowers"))).value();
                int middle = (CHUNK << 4) + 48;
                for (int i = 0; i < 24; i++) {
                    flowers.place(level, level.getChunkSource().getGenerator(), RandomSource.create(i), new BlockPos(middle, FLOOR, 48));
                }
                int halves = 0;
                for (BlockPos pos : field(FLOOR - 2, FLOOR + 8)) {
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.SUNFLOWER)) {
                        halves++;
                        QaContext.check(state.canSurvive(level, pos), "half a sunflower at " + pos.toShortString());
                    }
                }
                QaContext.check(halves > 10 && halves % 2 == 0, halves + " halves of sunflowers");
            });
        } finally {
            q.server(() -> lay(q.level(), Blocks.AIR));
        }
    }
}
