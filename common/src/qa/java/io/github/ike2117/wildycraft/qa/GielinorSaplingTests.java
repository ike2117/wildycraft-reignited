package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Saplings of Gielinor's own woods: how they grow and when they do not, where they come from and what else they are good for. */
final class GielinorSaplingTests {
    /** Each wood, and the tree of the wild that its sapling becomes, or null for palms, of which there are several. */
    private static final List<String> WOODS = List.of("willow", "yew", "maple", "palm", "magic");
    private static final Map<String, String> SAME = Map.of("willow", "willow", "yew", "yew", "maple", "maple", "magic", "magic_tree");
    private static final int SEEDS = 8;
    /** More random ticks than any sapling needs. */
    private static final int PATIENCE = 20_000;
    private static final int TRIES = 14_000;
    /** Ordinary saplings take 2 steps, each in one of 7 random ticks or with 45% of all bone meal. Magic ones take ten times as long. */
    private static final double TICK = 1 / 7.0;
    private static final double MEAL = 0.45;
    private static final double MAGIC = 0.1;
    private static final int LEAVES = 8000;
    /** The top of the overworld. */
    private static final int TOP = 320;
    private static final BlockPos PLACE = GielinorTreeTests.MIDDLE;
    private static final BlockPos BENCH = new BlockPos(0, QaSuite.FLOOR + 1, 4);
    private static final int GARDEN = 30;

    private GielinorSaplingTests() {
    }

    private static Block sapling(String wood) {
        return QaItems.block(wood + "_sapling");
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void clear(ServerLevel level) {
        GielinorTreeTests.box().forEach(pos -> set(level, pos, Blocks.AIR));
        level.getEntitiesOfClass(ItemEntity.class, new AABB(PLACE).inflate(GARDEN)).forEach(ItemEntity::discard);
    }

    /** Uses an item on top of a block, as a player does. */
    private static void use(QaContext q, ItemStack stack, BlockPos ground) {
        q.player().setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false);
        q.player().getMainHandItem().useOn(new UseOnContext(q.player(), InteractionHand.MAIN_HAND, hit));
    }

    /** One step of growth, which a magic sapling most often does not take. */
    private static void advance(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SaplingBlock sapling) {
            sapling.advanceTree(level, pos, state, random);
        }
    }

    private static boolean stands(ServerLevel level, BlockPos pos, String wood) {
        return level.getBlockState(pos).is(sapling(wood));
    }

    // ---- Growth ----

    /**
     * A sapling that is planted by hand grows in daylight and not at night, into a whole tree of its wood that lives and falls as
     * those in the wild do. Except for palms, it is the very same tree for the same random numbers.
     */
    static void grow(QaContext q) {
        try {
            q.server(() -> {
                GielinorTreeTests.lay(q.level(), 40);
                // Lava gives light.
                GielinorTreeTests.box().forEach(pos -> {
                    if (q.level().getBlockState(pos).is(Blocks.LAVA)) {
                        set(q.level(), pos, Blocks.GRASS_BLOCK);
                    }
                });
            });
            q.cmd("time set 18000");
            q.waitServer("night", 40, () -> q.level().getMaxLocalRawBrightness(PLACE.above()) < 9);
            q.server(() -> WOODS.forEach(wood -> {
                use(q, QaItems.stack(wood + "_sapling"), PLACE.below());
                QaContext.check(stands(q.level(), PLACE, wood), "no " + wood + " sapling where it was planted");
                RandomSource random = RandomSource.create(1);
                for (int i = 0; i < PATIENCE; i++) {
                    q.level().getBlockState(PLACE).randomTick(q.level(), PLACE, random);
                }
                QaContext.equal(q.level().getBlockState(PLACE), sapling(wood).defaultBlockState(), wood + " sapling after a long night");
                set(q.level(), PLACE, Blocks.AIR);
            }));
            q.cmd("time set 1000");
            Map<String, Integer> leaves = new LinkedHashMap<>();
            for (int i = 0; i < SEEDS * WOODS.size(); i++) {
                String wood = WOODS.get(i / SEEDS);
                int seed = i % SEEDS;
                // The shade of the last tree takes a tick to go.
                q.waitServer("daylight", 40, () -> q.level().getMaxLocalRawBrightness(PLACE.above()) >= 9);
                q.server(() -> {
                    use(q, QaItems.stack(wood + "_sapling"), PLACE.below());
                    RandomSource random = RandomSource.create(seed);
                    for (int tick = 0; tick < PATIENCE && stands(q.level(), PLACE, wood); tick++) {
                        q.level().getBlockState(PLACE).randomTick(q.level(), PLACE, random);
                    }
                    leaves.merge(wood, whole(q.level(), wood, "planted " + wood + " " + seed), Integer::sum);
                });
            }
            leaves.replaceAll((wood, count) -> count / SEEDS);
            q.note("leaves of an average tree: " + leaves);
            q.server(() -> SAME.forEach((wood, tree) -> sameAsWild(q.level(), wood, tree)));
        } finally {
            q.cmd("time set 1000");
            q.server(() -> clear(q.level()));
        }
    }

    /** Checks a grown tree, fells it and returns how many leaves it had. */
    private static int whole(ServerLevel level, String wood, String name) {
        Map<BlockPos, BlockState> tree = GielinorTreeTests.grown(level);
        Set<String> blocks = tree.values().stream().map(QaContext::id).collect(Collectors.toSet());
        QaContext.equal(blocks, Set.of("wildycraft:" + wood + "_log", "wildycraft:" + wood + "_leaves"), "blocks of " + name);
        QaContext.check(tree.get(PLACE) != null && tree.get(PLACE).is(BlockTags.LOGS), name + " has no trunk where its sapling was");
        List<BlockPos> floating = GielinorTreeTests.floating(level, tree, false);
        QaContext.check(floating.isEmpty(), floating.size() + " blocks of " + name + " float");
        GielinorTreeTests.falls(level, name);
        return (int) tree.values().stream().filter(state -> state.is(BlockTags.LEAVES)).count();
    }

    private static void sameAsWild(ServerLevel level, String wood, String tree) {
        for (int seed = 0; seed < SEEDS; seed++) {
            Map<BlockPos, BlockState> planted = place(level, "{\"type\":\"wildycraft:planted_tree\",\"config\":{\"trees\":[{\"tree\":\""
                    + tree + "\",\"weight\":1}]}}", RandomSource.create(seed));
            RandomSource random = RandomSource.create(seed);
            // Which of the wood's trees it is.
            random.nextInt(1);
            Map<BlockPos, BlockState> wild =
                    place(level, "{\"type\":\"wildycraft:gielinor_tree\",\"config\":{\"kind\":\"" + tree + "\"}}", random);
            QaContext.check(!wild.isEmpty(), "no wild " + tree);
            QaContext.check(planted.equals(wild), "a planted " + wood + " is not the same as one in the wild: seed " + seed);
        }
    }

    /** What a feature makes, which is gone again afterwards. */
    private static Map<BlockPos, BlockState> place(ServerLevel level, String json, RandomSource random) {
        ConfiguredFeature.DIRECT_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).result().orElseThrow()
                .place(level, level.getChunkSource().getGenerator(), random, PLACE);
        Map<BlockPos, BlockState> grown = GielinorTreeTests.grown(level);
        grown.keySet().forEach(pos -> set(level, pos, Blocks.AIR));
        return grown;
    }

    /** Without room a sapling stays as it is, whatever is done to it, and grows once it has some. */
    static void room(QaContext q) {
        q.server(() -> {
            ServerLevel level = q.level();
            GielinorTreeTests.lay(level, 40);
            BlockPos roof = PLACE.above(3);
            for (String wood : WOODS) {
                set(level, PLACE, sapling(wood));
                BlockPos.betweenClosed(roof.offset(-1, 0, -1), roof.offset(2, 0, 2)).forEach(pos -> set(level, pos, Blocks.STONE));
                Map<BlockPos, BlockState> before = around(level);
                RandomSource random = RandomSource.create(2);
                for (int i = 0; i < 400; i++) {
                    advance(level, PLACE, random);
                }
                QaContext.equal(level.getBlockState(PLACE), sapling(wood).defaultBlockState().setValue(SaplingBlock.STAGE, 1),
                        "a " + wood + " sapling below a roof");
                before.put(PLACE, level.getBlockState(PLACE));
                QaContext.check(before.equals(around(level)), "a " + wood + " sapling without room has changed something else");
                BlockPos.betweenClosed(roof.offset(-1, 0, -1), roof.offset(2, 0, 2)).forEach(pos -> set(level, pos, Blocks.AIR));
                for (int i = 0; i < 400; i++) {
                    advance(level, PLACE, random);
                }
                whole(level, wood, wood + " that has got room");
                underTheSky(level, wood);
            }
            neighbours(level);
            strangers(level);
            clear(level);
            WOODS.forEach(wood -> noticed(level, wood));
        });
    }

    /** Saplings of other kinds stand in the way of a trunk two blocks wide, whichever of the four places they have. */
    private static void strangers(ServerLevel level) {
        List<BlockPos> places = List.of(PLACE.east(), PLACE.south(), PLACE.south().east());
        for (String wood : List.of("yew", "magic")) {
            for (Block other : List.of(sapling("maple"), sapling(wood.equals("yew") ? "magic" : "yew"), Blocks.OAK_SAPLING)) {
                for (BlockPos place : places) {
                    clear(level);
                    GielinorTreeTests.lay(level, 40);
                    set(level, PLACE, sapling(wood));
                    places.forEach(pos -> set(level, pos, pos.equals(place) ? other : sapling(wood)));
                    Map<BlockPos, BlockState> before = around(level);
                    before.put(PLACE, sapling(wood).defaultBlockState().setValue(SaplingBlock.STAGE, 1));
                    RandomSource random = RandomSource.create(5);
                    for (int i = 0; i < 100; i++) {
                        advance(level, PLACE, random);
                    }
                    QaContext.check(before.equals(around(level)), "a " + wood + " tree has grown over " + other);
                }
            }
        }
    }

    /** What people have built beside a sapling notices the tree: fences hold on to it, observers see it, and lamps look for power. */
    private static void noticed(ServerLevel level, String wood) {
        clear(level);
        GielinorTreeTests.lay(level, 40);
        BlockPos observer = PLACE.offset(-1, 1, 0);
        level.setBlock(PLACE.north(), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(PLACE.west(), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true), Block.UPDATE_CLIENTS);
        level.setBlock(observer, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS);
        set(level, PLACE, sapling(wood));
        // Those of the tree before, and of what has just been built.
        level.getBlockTicks().clearArea(new BoundingBox(PLACE).inflatedBy(3));
        QaContext.check(!level.getBlockTicks().hasScheduledTick(observer, Blocks.OBSERVER)
                && !level.getBlockTicks().hasScheduledTick(PLACE.west(), Blocks.REDSTONE_LAMP), "something has been noticed before the " + wood + " tree grew");
        RandomSource random = RandomSource.create(6);
        for (int i = 0; i < 400 && stands(level, PLACE, wood); i++) {
            advance(level, PLACE, random);
        }
        QaContext.check(level.getBlockState(PLACE).is(BlockTags.LOGS), "no " + wood + " tree has grown");
        QaContext.check(level.getBlockState(PLACE.north()).getValue(FenceBlock.SOUTH), "a fence does not hold on to a " + wood + " tree");
        QaContext.check(level.getBlockTicks().hasScheduledTick(observer, Blocks.OBSERVER), "an observer has missed a " + wood + " tree");
        QaContext.check(level.getBlockTicks().hasScheduledTick(PLACE.west(), Blocks.REDSTONE_LAMP), "a lamp has missed a " + wood + " tree");
        clear(level);
    }

    private static Map<BlockPos, BlockState> around(ServerLevel level) {
        return BlockPos.betweenClosedStream(GielinorTreeTests.MIDDLE.offset(-9, -3, -9), GielinorTreeTests.MIDDLE.offset(9, 20, 9))
                .map(BlockPos::immutable).collect(Collectors.toMap(pos -> pos, level::getBlockState));
    }

    /** No tree is cut off by the top of the world. */
    private static void underTheSky(ServerLevel level, String wood) {
        BlockPos high = new BlockPos(PLACE.getX(), TOP - 4, PLACE.getZ());
        Consumer<Block> ground = block -> BlockPos.betweenClosed(high.offset(-3, -1, -3), high.offset(3, -1, 3))
                .forEach(pos -> set(level, pos, block));
        ground.accept(Blocks.DIRT);
        set(level, high, sapling(wood));
        RandomSource random = RandomSource.create(3);
        for (int i = 0; i < 400; i++) {
            advance(level, high, random);
        }
        boolean stands = stands(level, high, wood);
        BlockPos.betweenClosed(high.offset(-8, 0, -8), high.offset(8, 3, 8)).forEach(pos -> set(level, pos, Blocks.AIR));
        ground.accept(Blocks.AIR);
        QaContext.check(stands, "a " + wood + " sapling has grown into the top of the world");
    }

    /** A trunk two blocks wide takes the place of the saplings it needs, and no tree takes that of others beside it. */
    private static void neighbours(ServerLevel level) {
        for (String wood : List.of("yew", "magic")) {
            BlockPos.betweenClosed(PLACE.offset(0, 0, 0), PLACE.offset(1, 0, 1)).forEach(pos -> set(level, pos, sapling(wood)));
            List<BlockPos> beside = List.of(PLACE.offset(0, 0, -1), PLACE.offset(2, 0, 1));
            beside.forEach(pos -> set(level, pos, sapling("maple")));
            RandomSource random = RandomSource.create(4);
            for (int i = 0; i < 400; i++) {
                advance(level, PLACE, random);
            }
            BlockPos.betweenClosed(PLACE, PLACE.offset(1, 0, 1)).forEach(pos -> QaContext.check(level.getBlockState(pos).is(BlockTags.LOGS),
                    "no trunk of four " + wood + " saplings at " + pos.toShortString()));
            beside.forEach(pos -> QaContext.check(stands(level, pos, "maple"), "a " + wood + " tree has destroyed a sapling beside it"));
            GielinorTreeTests.grown(level).keySet().forEach(pos -> set(level, pos, Blocks.AIR));
        }
    }

    /** All saplings stand on what vanilla's stand on. Palms stand and grow on sand, too. */
    static void sand(QaContext q) {
        q.server(() -> {
            ServerLevel level = q.level();
            GielinorTreeTests.lay(level, 40);
            List<Block> soils = List.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.MOSS_BLOCK, Blocks.MUD,
                    Blocks.FARMLAND);
            for (String wood : WOODS) {
                BlockState state = sapling(wood).defaultBlockState();
                soils.forEach(soil -> QaContext.check(stays(level, state, soil), "no " + wood + " sapling on " + soil));
                for (Block sand : List.of(Blocks.SAND, Blocks.RED_SAND)) {
                    QaContext.equal(stays(level, state, sand), wood.equals("palm"), "whether a " + wood + " sapling stays on " + sand);
                }
                QaContext.check(!stays(level, state, Blocks.STONE), "a " + wood + " sapling on stone");
            }
            GielinorTreeTests.box().forEach(pos -> {
                if (level.getBlockState(pos).is(Blocks.GRASS_BLOCK)) {
                    set(level, pos, Blocks.SAND);
                }
            });
            for (int seed = 0; seed < SEEDS; seed++) {
                use(q, QaItems.stack("palm_sapling"), PLACE.below());
                RandomSource random = RandomSource.create(seed);
                advance(level, PLACE, random);
                advance(level, PLACE, random);
                whole(level, "palm", "palm " + seed + " on sand");
            }
            clear(level);
        });
    }

    private static boolean stays(ServerLevel level, BlockState state, Block ground) {
        BlockState old = level.getBlockState(PLACE.below());
        set(level, PLACE.below(), ground);
        boolean stays = state.canSurvive(level, PLACE);
        level.setBlock(PLACE.below(), old, Block.UPDATE_CLIENTS);
        return stays;
    }

    /** By itself and by bone meal, a magic sapling takes ten times as long as any other. */
    static void rarity(QaContext q) {
        q.server(() -> {
            GielinorTreeTests.lay(q.level(), 40);
            for (String wood : WOODS) {
                double part = wood.equals("magic") ? MAGIC : 1;
                double ticked = steps(q.level(), wood, (state, random) -> state.randomTick(q.level(), PLACE, random));
                double fed = steps(q.level(), wood, (state, random) -> {
                    SaplingBlock sapling = (SaplingBlock) state.getBlock();
                    if (sapling.isBonemealSuccess(q.level(), random, PLACE, state)) {
                        sapling.performBonemeal(q.level(), random, PLACE, state);
                    }
                });
                near(ticked, part * TICK, TRIES, "steps of a " + wood + " sapling for each random tick");
                near(fed, part * MEAL, TRIES, "steps of a " + wood + " sapling for each bone meal");
                q.note(String.format(java.util.Locale.ROOT, "%s: %.4f steps for each random tick, %.4f for each bone meal", wood, ticked, fed));
            }
            // And in fact with the item.
            set(q.level(), PLACE, sapling("maple"));
            for (int i = 0; i < 200 && stands(q.level(), PLACE, "maple"); i++) {
                use(q, new ItemStack(Items.BONE_MEAL), PLACE);
            }
            QaContext.check(q.level().getBlockState(PLACE).is(BlockTags.LOGS), "bone meal does not make a sapling grow");
            clear(q.level());
        });
    }

    private interface Push {
        void on(BlockState state, RandomSource random);
    }

    private static double steps(ServerLevel level, String wood, Push push) {
        BlockState young = sapling(wood).defaultBlockState();
        RandomSource random = RandomSource.create(5);
        int steps = 0;
        level.setBlock(PLACE, young, Block.UPDATE_CLIENTS);
        for (int i = 0; i < TRIES; i++) {
            push.on(young, random);
            if (level.getBlockState(PLACE).getValue(SaplingBlock.STAGE) == 1) {
                steps++;
                level.setBlock(PLACE, young, Block.UPDATE_CLIENTS);
            }
        }
        set(level, PLACE, Blocks.AIR);
        return (double) steps / TRIES;
    }

    /** Whether a share is what it should be, but for five times the usual scatter. */
    private static void near(double found, double wanted, int tries, String what) {
        double scatter = 5 * Math.sqrt(wanted * (1 - wanted) / tries);
        QaContext.check(Math.abs(found - wanted) <= scatter, what + " are " + found + " and not " + wanted);
    }

    // ---- Drops ----

    /** Leaves drop saplings and sticks as vanilla's do, more with Fortune. Magic ones have fewer. Shears and Silk Touch bring the leaves. */
    static void drops(QaContext q) {
        q.server(() -> {
            ItemStack plain = new ItemStack(Items.IRON_HOE);
            //? if >=1.21 {
            ItemStack lucky = QaItems.enchant(q, new ItemStack(Items.IRON_HOE), Enchantments.FORTUNE, 3);
            //?} else {
            /*ItemStack lucky = QaItems.enchant(q, new ItemStack(Items.IRON_HOE), Enchantments.BLOCK_FORTUNE, 3);
            *///?}
            ItemStack silk = QaItems.enchant(q, new ItemStack(Items.IRON_HOE), Enchantments.SILK_TOUCH, 1);
            for (String wood : WOODS) {
                Block leaves = QaItems.block(wood + "_leaves");
                boolean magic = wood.equals("magic");
                shares(q, leaves, plain, wood, magic ? 0.01 : 0.05, 0.02);
                shares(q, leaves, lucky, wood, magic ? 0.02 : 0.1, 0.033333335);
                for (ItemStack tool : List.of(new ItemStack(Items.SHEARS), silk)) {
                    for (int i = 0; i < 200; i++) {
                        QaContext.equal(drops(q, leaves, tool), List.of("1 wildycraft:" + wood + "_leaves"), "drops with " + tool);
                    }
                }
                String sapling = "1 wildycraft:" + wood + "_sapling";
                QaContext.equal(drops(q, sapling(wood), ItemStack.EMPTY), List.of(sapling), "drops of a sapling");
                QaContext.equal(drops(q, QaItems.block("potted_" + wood + "_sapling"), ItemStack.EMPTY),
                        List.of("1 minecraft:flower_pot", sapling), "drops of a sapling in a pot");
            }
        });
    }

    private static List<String> drops(QaContext q, Block block, ItemStack tool) {
        return Block.getDrops(block.defaultBlockState(), q.level(), BENCH, null, q.player(), tool).stream().map(QaItems::label).toList();
    }

    private static void shares(QaContext q, Block leaves, ItemStack tool, String wood, double saplings, double sticks) {
        int saplingsFound = 0;
        int sticksFound = 0;
        for (int i = 0; i < LEAVES; i++) {
            for (String drop : drops(q, leaves, tool)) {
                boolean stick = drop.endsWith(" minecraft:stick");
                QaContext.check(stick || drop.equals("1 wildycraft:" + wood + "_sapling"), wood + " leaves drop " + drop);
                sticksFound += stick ? 1 : 0;
                saplingsFound += stick ? 0 : 1;
            }
        }
        near((double) saplingsFound / LEAVES, saplings, LEAVES, "saplings for each block of " + wood + " leaves");
        near((double) sticksFound / LEAVES, sticks, LEAVES, "drops of sticks for each block of " + wood + " leaves");
    }

    // ---- Uses ----

    /** Pots, compost, fuel, tags, names and the creative inventory. */
    static void uses(QaContext q) {
        q.server(() -> WOODS.forEach(wood -> {
            ItemStack stack = QaItems.stack(wood + "_sapling");
            QaContext.check(stack.is(ItemTags.SAPLINGS) && sapling(wood).defaultBlockState().is(BlockTags.SAPLINGS), "tags of " + wood);
            QaContext.equal(QaItems.burnTime(q, stack), 100, "how long a " + wood + " sapling burns");
            BlockState empty = Blocks.COMPOSTER.defaultBlockState();
            q.level().setBlockAndUpdate(BENCH, empty);
            // The first always counts.
            BlockState filled = ComposterBlock.insertItem(q.player(), empty, q.level(), stack.copy(), BENCH);
            QaContext.equal(filled.getValue(ComposterBlock.LEVEL), 1, "how full a composter is with a " + wood + " sapling");
            pot(q, wood);
        }));
        List<String> names = q.client(() -> WOODS.stream().flatMap(wood -> List.of(QaItems.stack(wood + "_sapling").getHoverName().getString(),
                QaItems.block("potted_" + wood + "_sapling").getName().getString()).stream()).toList());
        QaContext.equal(names, WOODS.stream().map(wood -> wood.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + wood.substring(1) + " Sapling")
                .flatMap(name -> List.of(name, "Potted " + name).stream()).toList(), "names");
        q.input.openInventory();
        List<String> shown = q.input.creativeTabItems("natural_blocks");
        WOODS.forEach(wood -> QaContext.check(shown.contains("wildycraft:" + wood + "_sapling"), "no " + wood + " sapling in the creative tab"));
        q.input.closeScreen();
    }

    private static void pot(QaContext q, String wood) {
        String potted = "potted_" + wood + "_sapling";
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(BENCH), Direction.UP, BENCH, false);
        q.level().setBlockAndUpdate(BENCH, Blocks.FLOWER_POT.defaultBlockState());
        ItemStack stack = QaItems.stack(wood + "_sapling");
        q.player().setItemInHand(InteractionHand.MAIN_HAND, stack);
        q.player().gameMode.useItemOn(q.player(), q.level(), stack, InteractionHand.MAIN_HAND, hit);
        BlockState state = q.level().getBlockState(BENCH);
        QaContext.equal(QaContext.id(state), "wildycraft:" + potted, "a pot with a " + wood + " sapling");
        QaContext.check(state.is(BlockTags.FLOWER_POTS), potted + " is no flower pot");
        QaContext.check(!BuiltInRegistries.ITEM.containsKey(WildycraftMod.id(potted)), potted + " is an item");
        q.player().getInventory().clearContent();
        q.player().gameMode.useItemOn(q.player(), q.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        QaContext.check(q.level().getBlockState(BENCH).is(Blocks.FLOWER_POT), "the " + wood + " sapling does not come out of its pot");
        QaContext.check(q.player().getInventory().contains(QaItems.stack(wood + "_sapling")), "the " + wood + " sapling from the pot is lost");
    }

    // ---- Looks ----

    /** The five saplings on the ground, in pots and as items, by day and by night, and then a tree of each. */
    static void look(QaContext q) {
        int ground = QaSuite.FLOOR;
        AABB garden = new AABB(-GARDEN, ground, -4, GARDEN, ground + 24, GARDEN);
        try {
            for (int i = 0; i < WOODS.size(); i++) {
                q.setblock(4 - 2 * i, ground + 1, 3, "wildycraft:" + WOODS.get(i) + "_sapling");
                q.setblock(4 - 2 * i, ground + 1, 1, "wildycraft:potted_" + WOODS.get(i) + "_sapling");
                q.cmd("item replace entity @s hotbar." + (i + 2) + " with wildycraft:" + WOODS.get(i) + "_sapling");
            }
            q.cmd("tp @s 0.5 " + (ground + 1) + " -3.2 0 16");
            q.ticks(20);
            q.screenshot("look-saplings.png");
            q.cmd("time set 18000");
            q.ticks(20);
            q.screenshot("look-saplings_night.png");
            q.cmd("time set 1000");
            q.server(() -> {
                BlockPos.betweenClosed(-4, ground + 1, 1, 4, ground + 1, 3).forEach(pos -> set(q.level(), pos, Blocks.AIR));
                for (int i = 0; i < WOODS.size(); i++) {
                    BlockPos pos = new BlockPos(24 - 12 * i, ground + 1, 20);
                    if (WOODS.get(i).equals("palm")) {
                        BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, -1, 4)).forEach(sand -> set(q.level(), sand, Blocks.SAND));
                    }
                    set(q.level(), pos, sapling(WOODS.get(i)));
                    RandomSource random = RandomSource.create(6);
                    for (int step = 0; step < 400; step++) {
                        advance(q.level(), pos, random);
                    }
                    QaContext.check(q.level().getBlockState(pos).is(BlockTags.LOGS), "no " + WOODS.get(i) + " in the picture");
                    set(q.level(), pos.offset(0, 0, -9), sapling(WOODS.get(i)));
                }
            });
            q.gameMode(net.minecraft.world.level.GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("tp @s 0.5 " + (ground + 7) + " -10 0 -4");
            GielinorVisit.see(q, 8);
            q.ticks(100);
            q.waitClient("the trees to be drawn", 200, () -> QaCompat.allSectionsRendered(q.mc));
            q.screenshot("look-planted_trees.png");
        } finally {
            q.server(() -> BlockPos.betweenClosed(BlockPos.containing(garden.minX, garden.minY + 1, garden.minZ),
                    BlockPos.containing(garden.maxX, garden.maxY, garden.maxZ)).forEach(pos -> set(q.level(), pos, Blocks.AIR)));
            q.cmd("time set 1000");
            GielinorVisit.see(q, GielinorVisit.USUAL_VIEW);
            q.resetView();
            q.gameMode(net.minecraft.world.level.GameType.CREATIVE);
            q.clearInventory();
        }
    }
}
