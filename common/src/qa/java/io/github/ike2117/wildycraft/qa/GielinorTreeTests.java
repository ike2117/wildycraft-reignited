package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.block.GielinorLogBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.AABB;

/** Gielinor's trees and giant mushrooms: how they stand, what becomes of their leaves, and what their wood is good for. */
final class GielinorTreeTests {
    private static final List<String> LEAFY = List.of("common", "oak", "great_oak", "shrub", "willow", "yew", "teak", "palm",
            "maple", "elven_elder", "elven_pine", "elven_wall", "magic_tree", "bottle_tree", "jungle_palm", "date_palm", "coast_palm", "palm_shrub", "jungle_sapling", "jungle_bush", "mahogany",
            "arctic_pine", "wind_pine", "umbrella", "cypress");
    private static final List<String> OTHERS = List.of("charred_snag", "bleached_snag", "charred_stump", "bleached_stump",
            "tall_mushroom", "yellow_bell", "slate_bell", "terracotta_bell", "small_mushroom", "mushtree", "sulliuscep",
            "elven_snag", "isafdar_mushrooms", "mire_snag", "mire_log", "mire_root", "mire_mushroom", "haunted_tree");
    /** Thin ones, whose blocks may touch at an edge only. */
    private static final Set<String> SLENDER = Set.of("elven_snag", "mire_snag", "haunted_tree", "jungle_sapling", "wind_pine", "umbrella");
    private static final List<String> LEAVES = List.of("willow_leaves", "yew_leaves", "maple_leaves", "palm_leaves", "magic_leaves");
    private static final int SEEDS = 12;
    /** A place of its own in the test world, and the height of a slope there, high over the ground. */
    static final BlockPos MIDDLE = new BlockPos(200, -30, 0);
    private static final int AROUND = 9;
    private static final int ABOVE = 36;
    private static final int LIVING = LeavesBlock.DECAY_DISTANCE - 1;
    /**
     * Places with many trees in the seed of the tests' world: Misthalin's woods and river, Fossil Island's valley and coast,
     * Kandarin, Tirannwn around a magic tree, and Karamja.
     */
    private static final List<GielinorMap.Spot> WOODS = List.of(new GielinorMap.Spot(-80, 360), new GielinorMap.Spot(-150, -360),
            new GielinorMap.Spot(1700, 1100), new GielinorMap.Spot(1330, 1250), new GielinorMap.Spot(-1600, 1220),
            new GielinorMap.Spot(1970, 64), new GielinorMap.Spot(450, -2560));

    private GielinorTreeTests() {
    }

    private static boolean grow(ServerLevel level, String kind, int seed) {
        String json = "{\"type\":\"wildycraft:gielinor_tree\",\"config\":{\"kind\":\"" + kind + "\"}}";
        ConfiguredFeature<?, ?> tree = ConfiguredFeature.DIRECT_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
                .result().orElseThrow();
        return tree.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed * 7919L + kind.hashCode()), MIDDLE);
    }

    static Iterable<BlockPos> box() {
        return BlockPos.betweenClosed(MIDDLE.offset(-AROUND, -12, -AROUND), MIDDLE.offset(AROUND, ABOVE, AROUND));
    }

    /** Everything in the box that is of the mod's or of a tree, by position. */
    static Map<BlockPos, BlockState> grown(ServerLevel level) {
        Map<BlockPos, BlockState> found = new LinkedHashMap<>();
        for (BlockPos pos : box()) {
            BlockState state = level.getBlockState(pos);
            if (QaServerContext.id(state).startsWith(WildycraftMod.MOD_ID) || state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.BROWN_MUSHROOM_BLOCK)
                    || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(Blocks.VINE)) {
                found.put(pos.immutable(), state);
            }
        }
        return found;
    }

    /**
     * A thin slope with a cave under it, a stream, and a stream of lava.
     *
     * @param run how many blocks it goes along X for each it goes up
     */
    static void lay(ServerLevel level, int run) {
        for (BlockPos pos : box()) {
            int depth = MIDDLE.getY() - 1 + Math.floorDiv(pos.getX() - MIDDLE.getX(), run) - pos.getY();
            int across = pos.getZ() - MIDDLE.getZ();
            Block top = across == 3 ? Blocks.WATER : across == -4 ? Blocks.LAVA : Blocks.GRASS_BLOCK;
            Block block = depth == 0 ? top : depth == 1 ? Blocks.DIRT : Blocks.AIR;
            level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---- Standing ----

    /** On a slope, by water and over a cave, no tree floats, replaces a fluid or reaches into the cave, and nor do its vines. */
    static void stand(QaServerContext q) {
        for (int run : new int[] {40, 3, 1}) {
            q.server(() -> lay(q.level(), run));
            for (String kind : Stream.concat(LEAFY.stream(), OTHERS.stream()).toList()) {
                int count = q.server(() -> standing(q.level(), kind, run));
                QaServerContext.check(count > 0 || run < 40, "no " + kind + " grows on level ground");
            }
        }
        q.server(() -> box().forEach(pos -> q.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS)));
    }

    private static int standing(ServerLevel level, String kind, int run) {
        int count = 0;
        for (int seed = 0; seed < SEEDS; seed++) {
            boolean grew = grow(level, kind, seed);
            Map<BlockPos, BlockState> tree = grown(level);
            String name = kind + " " + seed + " on a slope of 1 in " + run;
            QaServerContext.equal(tree.isEmpty(), !grew, "whether nothing is there of " + name);
            for (BlockPos pos : tree.keySet()) {
                int ground = MIDDLE.getY() - 1 + Math.floorDiv(pos.getX() - MIDDLE.getX(), run);
                QaServerContext.check(pos.getY() > ground, name + " is in the ground, a stream or the cave at " + pos.toShortString());
            }
            List<BlockPos> floating = floating(level, tree, SLENDER.contains(kind));
            QaServerContext.check(floating.isEmpty(), floating.size() + " blocks of " + name + " float: " + floating.stream().limit(5).toList());
            tree.keySet().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
            count += grew ? 1 : 0;
        }
        return count;
    }

    /** What does not hang together with a block that stands on the ground, and vines that hold on to no wood. */
    static List<BlockPos> floating(ServerLevel level, Map<BlockPos, BlockState> grown, boolean slender) {
        // A vine holds nothing, also if it reaches the ground.
        Map<BlockPos, BlockState> tree = new LinkedHashMap<>(grown);
        tree.values().removeIf(state -> state.is(Blocks.VINE));
        Map<BlockPos, Integer> held = new HashMap<>();
        for (BlockPos pos : tree.keySet()) {
            if (level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK) || level.getBlockState(pos.below()).is(Blocks.SAND)) {
                held.put(pos, 0);
            }
        }
        for (int i = 0; i < ABOVE; i++) {
            spread(held, tree, Integer.MAX_VALUE);
            // The wood beyond one more bend.
            List<BlockPos> next = !slender ? List.of() : tree.entrySet().stream().filter(block -> !held.containsKey(block.getKey())
                    && block.getValue().is(BlockTags.LOGS) && isAtEdge(held, tree, block.getKey())).map(Map.Entry::getKey).toList();
            if (next.isEmpty()) {
                break;
            }
            next.forEach(pos -> held.put(pos, 0));
        }
        return grown.entrySet().stream().filter(block -> block.getValue().is(Blocks.VINE) ? !clings(tree, block.getKey(), block.getValue())
                : !held.containsKey(block.getKey())).map(Map.Entry::getKey).toList();
    }

    private static boolean clings(Map<BlockPos, BlockState> tree, BlockPos pos, BlockState vine) {
        return Direction.Plane.HORIZONTAL.stream().filter(side -> vine.getValue(VineBlock.getPropertyForFace(side)))
                .map(side -> tree.get(pos.relative(side))).anyMatch(wood -> wood != null && wood.is(BlockTags.LOGS));
    }

    private static boolean isAtEdge(Map<BlockPos, Integer> held, Map<BlockPos, BlockState> tree, BlockPos pos) {
        return BlockPos.betweenClosedStream(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))
                .anyMatch(near -> near.distManhattan(pos) == 2 && held.containsKey(near) && tree.get(near).is(BlockTags.LOGS));
    }

    /** Small mushrooms stand around a large one of Isafdar, each on a stem of its own. */
    static void families(QaServerContext q) {
        q.server(() -> {
            lay(q.level(), 40);
            int whole = 0;
            for (int seed = 0; seed < SEEDS; seed++) {
                boolean grew = grow(q.level(), "isafdar_mushrooms", seed);
                Map<BlockPos, BlockState> family = grown(q.level());
                long stems = family.entrySet().stream().filter(part -> part.getValue().is(Blocks.MUSHROOM_STEM)
                        && q.level().getBlockState(part.getKey().below()).is(Blocks.GRASS_BLOCK)).count();
                whole += grew && stems > 1 ? 1 : 0;
                family.keySet().forEach(pos -> q.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
            }
            box().forEach(pos -> q.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
            // Some small ones would stand in the streams beside.
            QaServerContext.check(whole >= SEEDS * 2 / 3, "only " + whole + " of " + SEEDS + " families have small mushrooms");
        });
    }

    /** Adds what can be reached from the positions in the first map by way of those in the second, with the steps it takes. */
    static void spread(Map<BlockPos, Integer> reached, Map<BlockPos, BlockState> way, int most) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(reached.keySet());
        while (!queue.isEmpty()) {
            BlockPos pos = queue.remove();
            int steps = reached.get(pos) + 1;
            for (Direction side : Direction.values()) {
                BlockPos beside = pos.relative(side);
                if (steps <= most && way.containsKey(beside) && !reached.containsKey(beside)) {
                    reached.put(beside, steps);
                    queue.add(beside);
                }
            }
        }
    }

    // ---- Leaves ----

    /** Leaves stay as long as the tree stands, and all of them fall once its logs are gone. */
    static void leaves(QaServerContext q) {
        q.server(() -> lay(q.level(), 40));
        for (String kind : LEAFY) {
            q.server(() -> {
                for (int seed = 0; seed < SEEDS; seed++) {
                    if (grow(q.level(), kind, seed)) {
                        falls(q.level(), kind + " " + seed);
                    }
                }
            });
        }
        q.server(() -> {
            box().forEach(pos -> q.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
            q.level().getEntitiesOfClass(ItemEntity.class, new AABB(MIDDLE).inflate(ABOVE)).forEach(ItemEntity::discard);
        });
    }

    static void falls(ServerLevel level, String name) {
        List<BlockPos> leaves = leavesOf(level);
        List<BlockState> barked = grown(level).values().stream().filter(GielinorTreeTests::hasBarkAllRound).toList();
        QaServerContext.check(barked.isEmpty(), name + " has wood with bark on its ends: " + barked);
        QaServerContext.check(!leaves.isEmpty(), name + " has " + leaves.size() + " leaves");
        QaServerContext.check(leaves.stream().noneMatch(pos -> level.getBlockState(pos).getValue(LeavesBlock.PERSISTENT)),
                name + " has leaves that never fall");
        age(level, leaves, 2);
        QaServerContext.equal(leavesOf(level).size(), leaves.size(), "leaves of " + name + " while it stands");
        grown(level).forEach((pos, state) -> {
            if (state.is(BlockTags.LOGS)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
        age(level, leaves, 3 * LeavesBlock.DECAY_DISTANCE);
        // Vines do not age, but fall with the wood that they hold on to.
        QaServerContext.equal(grown(level).size(), 0, "leaves and vines of " + name + " after it was felled");
    }

    /** Trees are made of ordinary logs, as Minecraft's are. The blocks with bark on all six sides are for builders. */
    static boolean hasBarkAllRound(BlockState state) {
        return state.is(BlockTags.LOGS) && (QaServerContext.id(state).endsWith("_wood")
                || state.hasProperty(GielinorLogBlock.BARK) && state.getValue(GielinorLogBlock.BARK));
    }

    private static List<BlockPos> leavesOf(ServerLevel level) {
        List<BlockPos> leaves = new ArrayList<>();
        grown(level).forEach((pos, state) -> {
            if (state.is(BlockTags.LEAVES)) {
                leaves.add(pos);
            }
        });
        return leaves;
    }

    /** Has every leaf look for wood, and then fall if it found none. */
    private static void age(ServerLevel level, List<BlockPos> leaves, int times) {
        RandomSource random = RandomSource.create(1);
        for (int i = 0; i < times; i++) {
            leaves.stream().filter(pos -> level.getBlockState(pos).is(BlockTags.LEAVES))
                    .forEach(pos -> level.getBlockState(pos).tick(level, pos, random));
            leaves.stream().filter(pos -> level.getBlockState(pos).is(BlockTags.LEAVES))
                    .forEach(pos -> level.getBlockState(pos).randomTick(level, pos, random));
        }
    }

    /** The same in the woods as they were generated, where trees grow through each other and against slopes. */
    static void woods(QaServerContext q) {
        for (GielinorMap.Spot spot : WOODS) {
            Map<BlockPos, BlockState> leaves = new HashMap<>();
            Map<BlockPos, BlockState> logs = new HashMap<>();
            for (int i = 0; i < 25; i++) {
                int chunkX = (spot.x() >> 4) + i % 5 - 2;
                int chunkZ = (spot.z() >> 4) + i / 5 - 2;
                q.server(() -> collect(GielinorMap.level(q), chunkX << 4, chunkZ << 4, leaves, logs));
            }
            Map<BlockPos, Integer> alive = new HashMap<>();
            logs.keySet().forEach(pos -> alive.put(pos, 0));
            spread(alive, leaves, LIVING);
            List<BlockPos> inner = leaves.keySet().stream().filter(pos -> Math.abs((pos.getX() >> 4) - (spot.x() >> 4)) < 2
                    && Math.abs((pos.getZ() >> 4) - (spot.z() >> 4)) < 2).toList();
            List<BlockPos> dying = inner.stream().filter(pos -> !alive.containsKey(pos)).toList();
            long persistent = inner.stream().filter(pos -> leaves.get(pos).getValue(LeavesBlock.PERSISTENT)).count();
            QaServerContext.check(logs.values().stream().noneMatch(GielinorTreeTests::hasBarkAllRound), "wood with bark on its ends around " + spot);
            QaServerContext.check(inner.size() > 200, "only " + inner.size() + " leaves around " + spot);
            QaServerContext.check(dying.isEmpty(), dying.size() + " leaves around " + spot + " are too far from wood: "
                    + dying.stream().limit(5).toList());
            QaServerContext.equal(persistent, 0L, "leaves around " + spot + " that never fall");
            q.note(inner.size() + " leaves live around " + spot.x() + ", " + spot.z());
        }
    }

    private static void collect(ServerLevel level, int minX, int minZ, Map<BlockPos, BlockState> leaves, Map<BlockPos, BlockState> logs) {
        level.getChunk(minX >> 4, minZ >> 4);
        for (BlockPos pos : BlockPos.betweenClosed(minX, 50, minZ, minX + 15, 170, minZ + 15)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LEAVES)) {
                leaves.put(pos.immutable(), state);
            } else if (state.is(BlockTags.LOGS)) {
                logs.put(pos.immutable(), state);
            }
        }
    }

    // ---- Timber ----

    /** The game knows leaves for what they are. */
    static void timber(QaServerContext q) {
        q.server(() -> LEAVES.forEach(leaves -> QaServerContext.check(QaItems.stack(leaves).is(ItemTags.LEAVES), leaves + " are no leaves")));
    }

    static final List<String> WOOD_NAMES = List.of("willow", "yew", "charred", "bleached", "maple", "palm", "magic");
    private static final BlockPos BENCH = new BlockPos(0, QaServerContext.FLOOR + 1, 4);
    private static final int BURNING = 6000;

    static boolean burns(String wood) {
        return !wood.equals("charred");
    }

    /** A composter takes all leaves. The first of them always counts. */
    static void compost(QaServerContext q) {
        q.server(() -> LEAVES.forEach(leaves -> {
            BlockState empty = Blocks.COMPOSTER.defaultBlockState();
            q.level().setBlockAndUpdate(BENCH, empty);
            BlockState filled = ComposterBlock.insertItem(null, empty, q.level(), QaItems.stack(leaves), BENCH);
            QaServerContext.equal(filled.getValue(ComposterBlock.LEVEL), 1, "how full a composter is with " + leaves);
        }));
    }

    /** The stars in magic leaves and the embers in charred logs shine in the dark but light nothing. Fire eats logs and leaves as it eats vanilla's, but not charred logs or leaves full of water. */
    static void fire(QaServerContext q) {
        q.server(() -> {
            List<String> burnt = new ArrayList<>(LEAVES);
            WOOD_NAMES.stream().filter(GielinorTreeTests::burns).forEach(wood -> burnt.add(wood + "_log"));
            for (String block : burnt) {
                QaServerContext.check(burns(q.level(), QaItems.block(block).defaultBlockState()), block + " does not burn");
            }
            QaServerContext.check(!burns(q.level(), QaItems.block("charred_log").defaultBlockState()), "charred logs burn again");
            for (String leaves : LEAVES) {
                BlockState wet = QaItems.block(leaves).defaultBlockState().setValue(LeavesBlock.WATERLOGGED, true);
                QaServerContext.check(!burns(q.level(), wet), leaves + " burn under water");
            }
            for (String dark : List.of("magic_leaves", "charred_log")) {
                for (BlockState state : QaItems.block(dark).getStateDefinition().getPossibleStates()) {
                    QaServerContext.equal(state.getLightEmission(), 0, "light from " + state);
                }
            }
        });
    }

    /** Whether something beside a lasting fire is gone after a while. */
    static boolean burns(ServerLevel level, BlockState fuel) {
        BlockPos fire = BENCH.above();
        BlockState flame = Blocks.FIRE.defaultBlockState();
        level.setBlock(BENCH, Blocks.NETHERRACK.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(fire.east(), fuel, Block.UPDATE_CLIENTS);
        RandomSource random = RandomSource.create(1);
        boolean gone = false;
        for (int i = 0; i < BURNING && !gone; i++) {
            level.setBlock(fire, flame, Block.UPDATE_CLIENTS);
            flame.tick(level, fire, random);
            gone = !level.getBlockState(fire.east()).is(fuel.getBlock());
        }
        BlockPos.betweenClosed(fire.offset(-3, -1, -3), fire.offset(3, 6, 3))
                .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        return gone;
    }
}
