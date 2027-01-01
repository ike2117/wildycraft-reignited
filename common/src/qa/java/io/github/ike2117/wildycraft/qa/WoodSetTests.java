package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Everything that Gielinor's own woods are made into. Nearly all of it is compared with what vanilla makes of spruce: a wood has
 * to be the same in every way but its looks, its sounds, how hard its logs are and whether it burns.
 */
final class WoodSetTests {
    static final List<String> WOODS = GielinorTreeTests.WOOD_NAMES;
    /** What spruce is made into. S stands for the wood's name. */
    private static final List<String> BLOCKS = Stream.concat(Stream.of("S_log", "S_wood", "stripped_S_log", "stripped_S_wood", "S_planks",
            "S_stairs", "S_slab", "S_fence", "S_fence_gate", "S_door", "S_trapdoor", "S_sign", "S_wall_sign", "S_hanging_sign",
            "S_wall_hanging_sign"), only26("S_shelf")).toList();
    private static final List<String> ITEMS = Stream.concat(BLOCKS.stream().filter(name -> !name.contains("wall")),
            Stream.of("S_boat", "S_chest_boat")).toList();
    private static final Set<String> LOGS = Set.of("S_log", "S_wood", "stripped_S_log", "stripped_S_wood");
    private static final Set<String> BURNING = Set.of("S_log", "S_wood", "stripped_S_log", "stripped_S_wood", "S_planks", "S_stairs", "S_slab",
            "S_fence", "S_fence_gate", "S_shelf");
    private static final BlockPos BENCH = new BlockPos(0, QaSuite.FLOOR + 1, 4);

    private WoodSetTests() {
    }

    private static Stream<String> only26(String name) {
        //? if >=26.1 {
        return Stream.of(name);
        //?} else {
        /*return Stream.empty();
        *///?}
    }

    static boolean burns(String wood) {
        return GielinorTreeTests.burns(wood);
    }

    private static Block spruce(String name) {
        return QaItems.vanillaBlock(name.replace("S", "spruce"));
    }

    private static Block ours(String name, String wood) {
        return QaItems.block(name.replace("S", wood));
    }

    private static String asSpruce(String id, String wood) {
        return id.replace("wildycraft:stripped_" + wood, "minecraft:stripped_spruce").replace("wildycraft:" + wood, "minecraft:spruce");
    }

    // ---- The same as spruce ----

    /** Tags, strength, shapes, how fire takes it and how long it burns in a furnace. */
    static void likeVanilla(QaContext q) {
        q.server(() -> {
            for (String wood : WOODS) {
                BLOCKS.forEach(name -> sameBlock(q, name, wood));
                ITEMS.forEach(name -> sameItem(q, name, wood));
                connects(q, wood);
            }
        });
        q.note(BLOCKS.size() + " blocks and " + ITEMS.size() + " items of each of " + WOODS.size() + " woods");
    }

    private static Set<String> tags(Stream<? extends TagKey<?>> tags, String wood) {
        return tags.map(tag -> asSpruce(QaCompat.id(tag), wood)).collect(Collectors.toCollection(TreeSet::new));
    }

    private static void sameBlock(QaContext q, String name, String wood) {
        Block ours = ours(name, wood);
        Block spruce = spruce(name);
        Set<String> wanted = tags(spruce.builtInRegistryHolder().tags(), wood);
        if (!burns(wood)) {
            wanted.remove("minecraft:logs_that_burn");
        }
        QaContext.equal(tags(ours.builtInRegistryHolder().tags(), wood), wanted, "tags of the block " + name + " of " + wood);
        QaContext.equal(ours.getClass().getSuperclass() == spruce.getClass() ? spruce.getClass() : ours.getClass(), spruce.getClass(),
                "kind of " + name + " of " + wood);
        BlockState state = ours.defaultBlockState();
        BlockState like = spruce.defaultBlockState();
        String what = name + " of " + wood;
        QaContext.equal(ours.getExplosionResistance() == spruce.getExplosionResistance() || LOGS.contains(name), true, "blasts on " + what);
        QaContext.check(LOGS.contains(name) || state.getDestroySpeed(q.level(), BENCH) == like.getDestroySpeed(q.level(), BENCH),
                "how hard " + what + " is");
        QaContext.equal(state.getPistonPushReaction(), like.getPistonPushReaction(), "what pistons do to " + what);
        QaContext.equal(state.canOcclude(), like.canOcclude(), "whether light passes " + what);
        QaContext.equal(state.getLightEmission(), 0, "light of " + what);
        QaContext.equal(state.ignitedByLava(), burns(wood), "whether lava lights " + what);
        QaContext.equal(state.instrument(), like.instrument(), "note above " + what);
        if (LOGS.contains(name)) {
            QaContext.check(sound(ours) == sound(ours("S_log", wood)), what + " does not sound like its log");
        } else if (burns(wood) && !name.equals("S_shelf")) {
            QaContext.check(sound(ours) == sound(spruce), what + " does not sound like wood, as its log does");
        }
        for (BlockState each : ours.getStateDefinition().getPossibleStates()) {
            BlockState same = copy(each, like);
            QaContext.check(each.getShape(q.level(), BENCH, CollisionContext.empty()).toAabbs()
                    .equals(same.getShape(q.level(), BENCH, CollisionContext.empty()).toAabbs())
                    && each.getCollisionShape(q.level(), BENCH).toAabbs().equals(same.getCollisionShape(q.level(), BENCH).toAabbs()),
                    "shape of " + each);
            List<String> drops = drops(q, each).stream().map(drop -> asSpruce(drop, wood)).toList();
            QaContext.equal(drops, drops(q, same), "drops of " + each);
        }
        QaContext.equal(fireOdds(q, state), burns(wood) ? fireOdds(q, like) : List.of(0, 0), "how fast fire lights and eats " + what);
        QaContext.equal(GielinorTreeTests.burns(q.level(), state), BURNING.contains(name) && burns(wood), "whether fire eats " + what);
    }

    private static SoundType sound(Block block) {
        return block.defaultBlockState().getSoundType();
    }

    /** What fire asks of a block, which the loaders add to it. */
    private static List<Object> fireOdds(QaContext q, BlockState state) {
        try {
            List<Object> odds = new ArrayList<>();
            for (String name : List.of("getFireSpreadSpeed", "getFlammability")) {
                odds.add(Block.class.getMethod(name, BlockState.class, BlockGetter.class, BlockPos.class, Direction.class)
                        .invoke(state.getBlock(), state, q.level(), BENCH, Direction.UP));
            }
            return odds;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("fire has no odds", e);
        }
    }

    /** The same state of another block, as far as that has one. */
    private static BlockState copy(BlockState from, BlockState to) {
        BlockState result = to;
        for (Property<?> property : from.getProperties()) {
            result = result.hasProperty(property) ? with(from, result, property) : result;
        }
        return result;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState from, BlockState to, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }

    private static List<String> drops(QaContext q, BlockState state) {
        return Block.getDrops(state, q.level(), BENCH, null, q.player(), ItemStack.EMPTY).stream().map(QaItems::label).toList();
    }

    private static void sameItem(QaContext q, String name, String wood) {
        ItemStack ours = QaItems.stack(name.replace("S", wood));
        ItemStack spruce = QaItems.vanilla(name.replace("S", "spruce"));
        Set<String> wanted = tags(spruce.getItem().builtInRegistryHolder().tags(), wood);
        if (!burns(wood)) {
            wanted.remove("minecraft:logs_that_burn");
            wanted.add("minecraft:non_flammable_wood");
        }
        QaContext.equal(tags(ours.getItem().builtInRegistryHolder().tags(), wood), wanted, "tags of the item " + name + " of " + wood);
        QaContext.equal(ours.getMaxStackSize(), spruce.getMaxStackSize(), "how many of " + name + " of " + wood + " are in a stack");
        QaContext.equal(QaItems.burnTime(q, ours), burns(wood) ? QaItems.burnTime(q, spruce) : 0, "burn time of " + name + " of " + wood);
        QaContext.equal(ours.getItem().getClass().getSimpleName().replace("Gielinor", ""), spruce.getItem().getClass().getSimpleName(),
                "kind of the item " + name + " of " + wood);
    }

    /** Fences hold on to those of other woods and to gates. */
    private static void connects(QaContext q, String wood) {
        for (Block beside : List.of(Blocks.OAK_FENCE, ours("S_fence", WOODS.get(0)), ours("S_planks", wood))) {
            q.level().setBlockAndUpdate(BENCH, ours("S_fence", wood).defaultBlockState());
            q.level().setBlockAndUpdate(BENCH.east(), beside.defaultBlockState());
            QaContext.check(q.level().getBlockState(BENCH).getValue(FenceBlock.EAST), wood + " fence beside " + beside);
            QaContext.check(!(beside instanceof FenceBlock) || q.level().getBlockState(BENCH.east()).getValue(FenceBlock.WEST),
                    beside + " beside a " + wood + " fence");
        }
        q.level().setBlockAndUpdate(BENCH, Blocks.AIR.defaultBlockState());
        q.level().setBlockAndUpdate(BENCH.east(), Blocks.AIR.defaultBlockState());
    }

    /** An axe strips logs and wood to those of the same kind, which go on lying as they did. */
    static void stripping(QaContext q) {
        q.server(() -> WOODS.forEach(wood -> List.of("S_log", "S_wood").forEach(name -> {
            for (Direction.Axis axis : Direction.Axis.values()) {
                q.level().setBlockAndUpdate(BENCH, ours(name, wood).defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
                q.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(BENCH), Direction.UP, BENCH, false);
                q.player().getMainHandItem().useOn(new UseOnContext(q.player(), InteractionHand.MAIN_HAND, hit));
                BlockState stripped = q.level().getBlockState(BENCH);
                QaContext.equal(stripped, ours("stripped_" + name, wood).defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis),
                        "stripped from " + name + " of " + wood);
            }
        })));
    }

    // ---- Recipes ----

    /** A recipe by its rows. P is planks, L a log, W wood, T a stripped log, U stripped wood, B a slab, and the rest is in OTHERS. */
    private static final Map<Character, String> PARTS = Map.of('P', "S_planks", 'L', "S_log", 'W', "S_wood", 'T', "stripped_S_log",
            'U', "stripped_S_wood", 'B', "S_slab", 'O', "S_boat");
    private static final Map<Character, Item> OTHERS = Map.ofEntries(Map.entry('/', Items.STICK), Map.entry('i', Items.IRON_INGOT),
            Map.entry('c', Items.COBBLESTONE), Map.entry('r', Items.REDSTONE), Map.entry('b', Items.BOOK), Map.entry('w', Items.WHITE_WOOL),
            Map.entry('d', Items.DIAMOND), Map.entry('s', Items.STRING), Map.entry('p', Items.PAPER), Map.entry('h', Items.HONEYCOMB),
            Map.entry('o', Items.COAL), Map.entry('t', Items.STONE_SLAB), Map.entry('f', Items.FLINT), Map.entry('q', Items.QUARTZ),
            Map.entry('g', Items.GLASS), Map.entry('C', Items.CHEST), Map.entry('H', Items.TRIPWIRE_HOOK), Map.entry('e', Items.SOUL_SAND),
            Map.entry('n', QaItems.chain()), Map.entry('F', Items.FURNACE), Map.entry('k', Items.BOOKSHELF), Map.entry('x', Items.COPPER_INGOT),
            Map.entry('G', Items.GOLD_INGOT), Map.entry('y', Items.BONE_BLOCK), Map.entry('a', Items.CALCITE),
            Map.entry('l', QaItems.vanilla("blue_stained_glass_pane").getItem()), Map.entry('Y', QaItems.vanilla("yellow_stained_glass_pane").getItem()));
    /** What only one wood makes, and what comes of it. */
    private static final Map<List<String>, String> OWN = own();
    /** What any wood makes, also several mixed. */
    private static final Map<List<String>, String> SHARED = shared();

    private static Map<List<String>, String> own() {
        Map<List<String>, String> own = new LinkedHashMap<>();
        for (String log : List.of("L", "W", "T", "U")) {
            own.put(List.of(log), "4 S_planks");
        }
        own.put(List.of("LL", "LL"), "3 S_wood");
        own.put(List.of("TT", "TT"), "3 stripped_S_wood");
        own.put(List.of("P  ", "PP ", "PPP"), "4 S_stairs");
        own.put(List.of("PPP"), "6 S_slab");
        own.put(List.of("P/P", "P/P"), "3 S_fence");
        own.put(List.of("/P/", "/P/"), "1 S_fence_gate");
        own.put(List.of("PP", "PP", "PP"), "3 S_door");
        own.put(List.of("PPP", "PPP"), "2 S_trapdoor");
        own.put(List.of("PPP", "PPP", " / "), "3 S_sign");
        own.put(List.of("n n", "TTT", "TTT"), "6 S_hanging_sign");
        own.put(List.of("P P", "PPP"), "1 S_boat");
        own.put(List.of("CO"), "1 S_chest_boat");
        //? if >=26.1
        own.put(List.of("TTT", "   ", "TTT"), "6 S_shelf");
        own.put(List.of("GwG", "PyP", "PPP"), "1 S_prayer_altar");
        own.put(List.of("P/P", "/a/", "P/P"), "4 S_timbered_plaster");
        own.put(List.of("PlP", "lYl", "PlP"), "4 S_star_window");
        return own;
    }

    private static Map<List<String>, String> shared() {
        Map<List<String>, String> shared = new LinkedHashMap<>();
        shared.put(List.of("P", "P"), "4 stick");
        shared.put(List.of("PP", "PP"), "1 crafting_table");
        shared.put(List.of("PPP", "P P", "PPP"), "1 chest");
        shared.put(List.of("P P", " P "), "4 bowl");
        shared.put(List.of("PBP", "P P", "PBP"), "1 barrel");
        shared.put(List.of("PiP", "PPP", " P "), "1 shield");
        shared.put(List.of("P", "P", "/"), "1 wooden_sword");
        shared.put(List.of("PPP", " / ", " / "), "1 wooden_pickaxe");
        shared.put(List.of("PP", "P/", " /"), "1 wooden_axe");
        shared.put(List.of("P", "/", "/"), "1 wooden_shovel");
        shared.put(List.of("PP", " /", " /"), "1 wooden_hoe");
        shared.put(List.of("www", "PPP"), "1 white_bed");
        shared.put(List.of("PPP", "bbb", "PPP"), "1 bookshelf");
        shared.put(List.of("PPP", "BBB", "PPP"), "1 chiseled_bookshelf");
        shared.put(List.of("PPP", "PrP", "PPP"), "1 note_block");
        shared.put(List.of("PPP", "PdP", "PPP"), "1 jukebox");
        shared.put(List.of("PPP", "cic", "crc"), "1 piston");
        shared.put(List.of("i", "/", "P"), "2 tripwire_hook");
        shared.put(List.of("ss", "PP"), "1 loom");
        shared.put(List.of("pp", "PP", "PP"), "1 cartography_table");
        shared.put(List.of("ff", "PP", "PP"), "1 fletching_table");
        shared.put(List.of("ii", "PP", "PP"), "1 smithing_table");
        shared.put(List.of("PPP", "hhh", "PPP"), "1 beehive");
        shared.put(List.of("/t/", "P P"), "1 grindstone");
        shared.put(List.of("BBB", " k ", " B "), "1 lectern");
        shared.put(List.of("B B", "B B", "BBB"), "1 composter");
        shared.put(List.of("ggg", "qqq", "BBB"), "1 daylight_detector");
        shared.put(List.of(" / ", "/o/", "LTW"), "1 campfire");
        shared.put(List.of(" / ", "/e/", "LUL"), "1 soul_campfire");
        shared.put(List.of(" L ", "TFW", " U "), "1 smoker");
        return shared;
    }

    private static List<ItemStack> grid(List<String> rows, List<String> woods) {
        List<ItemStack> grid = new ArrayList<>();
        int next = 0;
        for (char part : String.join("", rows).toCharArray()) {
            if (part == ' ') {
                grid.add(ItemStack.EMPTY);
            } else if (OTHERS.containsKey(part)) {
                grid.add(new ItemStack(OTHERS.get(part)));
            } else {
                String wood = woods.get(next++ % woods.size());
                String name = PARTS.get(part).replace("S", wood);
                grid.add(WOODS.contains(wood) ? QaItems.stack(name) : QaItems.vanilla(name));
            }
        }
        return grid;
    }

    /** What a grid makes, which has to be one thing only, whichever recipe the game finds first. */
    static String made(QaContext q, List<String> rows, List<String> woods) {
        List<ItemStack> grid = grid(rows, woods);
        List<String> found = QaItems.craftAll(q, rows.get(0).length(), rows.size(), grid).stream().map(QaItems::label).toList();
        QaContext.check(found.size() < 2, rows + " of " + woods + " makes one of " + found);
        String made = QaItems.label(QaItems.craft(q, rows.get(0).length(), rows.size(), grid));
        QaContext.equal(found.isEmpty() ? "0 minecraft:air" : found.get(0), made, "what " + rows + " of " + woods + " makes");
        return made;
    }

    /** Each wood makes its own set, and stands in for any other in every recipe that takes just any wood, also beside others. */
    static void recipes(QaContext q) {
        q.server(() -> {
            for (String wood : WOODS) {
                OWN.forEach((rows, made) -> QaContext.equal(made(q, rows, List.of(wood)), made.replace(" ", " wildycraft:").replace("S", wood),
                        "made of " + rows + " of " + wood));
                OWN.keySet().stream().filter(rows -> String.join("", rows).chars().filter(part -> part == 'P').count() > 1)
                        .filter(rows -> !rows.contains("PyP")).forEach(rows -> {
                            String mixed = made(q, rows, List.of(wood, "oak"));
                            QaContext.equal(mixed, made(q, rows, List.of("spruce", "oak")), "made of " + rows + " of " + wood + " and oak");
                        });
                for (List<String> woods : List.of(List.of(wood), List.of(wood, "oak"), List.of("birch", wood), WOODS, List.of("crimson", wood))) {
                    SHARED.forEach((rows, made) -> {
                        // The Nether's logs are called stems.
                        if (!woods.contains("crimson") || rows.stream().noneMatch(row -> row.matches(".*[LWTU].*"))) {
                            QaContext.equal(made(q, rows, woods), made.replace(" ", " minecraft:"), "made of " + rows + " of " + woods);
                        }
                    });
                }
                for (String log : LOGS) {
                    QaContext.equal(QaItems.label(QaItems.smelt(q, QaItems.stack(log.replace("S", wood)))), burns(wood) ? "1 minecraft:charcoal" : "0 minecraft:air",
                            "smelted from " + log + " of " + wood);
                }
            }
        });
        q.note(OWN.size() + " recipes of each wood and " + SHARED.size() + " of any wood");
    }

    /** Holding planks or a log shows what they make in the recipe book, as with vanilla's. */
    static void unlocks(QaContext q) {
        q.cmd("advancement revoke @s everything");
        q.server(() -> {
            q.player().getInventory().clearContent();
            q.player().resetRecipes(q.level().getServer().getRecipeManager().getRecipes());
        });
        q.ticks(2);
        List<String> wanted = WOODS.stream().flatMap(wood -> OWN.values().stream().map(made -> made.split(" ")[1].replace("S", wood)))
                .filter(made -> !made.endsWith("_boat")).distinct().toList();
        q.server(() -> {
            wanted.forEach(recipe -> QaContext.check(!QaItems.knows(q, recipe), recipe + " is known already"));
            for (String wood : WOODS) {
                List.of(wood + "_log", wood + "_planks", "stripped_" + wood + "_log").forEach(item -> q.player().getInventory().add(QaItems.stack(item)));
            }
            q.player().getInventory().add(new ItemStack(Items.BONE_BLOCK));
            q.player().getInventory().add(new ItemStack(Items.CALCITE));
            q.player().getInventory().add(QaItems.vanilla("yellow_stained_glass_pane"));
        });
        q.waitServer("the recipes of all woods", 60, () -> wanted.stream().allMatch(recipe -> QaItems.knows(q, recipe)));
        q.note(wanted.size() + " recipes");
        q.clearInventory();
    }

    // ---- Names and the creative inventory ----

    /** Everything the mod adds has a name, and every part of the sets is in the tab where vanilla has its own. */
    static void names(QaContext q) {
        List<String> nameless = q.client(() -> Stream.concat(
                BuiltInRegistries.BLOCK.stream().filter(block -> QaContext.id(block.defaultBlockState()).startsWith(WildycraftMod.MOD_ID))
                        .map(Block::getDescriptionId),
                Stream.concat(BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(stack -> QaContext.id(stack).startsWith(WildycraftMod.MOD_ID))
                                .map(stack -> stack.getItem().getDescriptionId()),
                        BuiltInRegistries.ENTITY_TYPE.stream().map(type -> type.getDescriptionId()).filter(id -> id.contains(WildycraftMod.MOD_ID))))
                .filter(key -> !Language.getInstance().has(key)).distinct().toList());
        QaContext.equal(nameless, List.of(), "things without a name");
        Map<String, List<String>> tabs = Map.of("building_blocks", Stream.concat(ITEMS.stream().filter(name -> !name.matches(".*(sign|boat|shelf)")), Stream.of("S_timbered_plaster", "S_star_window")).toList(),
                "functional_blocks", Stream.concat(ITEMS.stream().filter(name -> name.matches(".*(sign|shelf)")), Stream.of("S_prayer_altar")).toList(),
                "tools_and_utilities", ITEMS.stream().filter(name -> name.endsWith("boat")).toList());
        q.input.openInventory();
        tabs.forEach((tab, names) -> {
            List<String> shown = q.input.creativeTabItems(tab);
            for (String wood : WOODS) {
                List<String> wanted = names.stream().map(name -> "wildycraft:" + name.replace("S", wood)).toList();
                QaContext.equal(shown.stream().filter(wanted::contains).sorted().toList(), wanted.stream().sorted().toList(), "the " + tab + " tab");
            }
            QaContext.equal(shown.stream().filter(name -> name.startsWith("wildycraft:") && Collections.frequency(shown, name) > 1).distinct().toList(), List.of(), "twice in " + tab);
        });
        q.input.closeScreen();
        QaContext.equal(QaItems.anyNamed("_button").or(() -> QaItems.anyNamed("_pressure_plate")).orElse("none"), "none",
                "buttons and pressure plates");
    }
}
