package io.github.ike2117.wildycraft.qa;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;

/** Forinthry Stone and what is built of it: how the blocks behave, what makes them, and how they look by day and by night. */
final class StoneTests {
    private static final String STONE = "forinthry_stone";
    private static final String BRICKS = "forinthry_bricks";
    /** Every block, with the tag of its shape if it has one. */
    private static final Map<String, String> BLOCKS = blocks();
    private static final BlockPos BENCH = new BlockPos(0, QaSuite.FLOOR + 1, 4);
    private static final int GROUND = QaSuite.FLOOR;

    private StoneTests() {
    }

    private static Map<String, String> blocks() {
        Map<String, String> blocks = new LinkedHashMap<>();
        for (String name : List.of(STONE, BRICKS, "cracked_forinthry_bricks", "smouldering_forinthry_bricks", "forinthry_pillar",
                "chiseled_forinthry_stone", "smouldering_chiseled_forinthry_stone")) {
            blocks.put(name, "");
        }
        for (String of : List.of("stone", "brick")) {
            blocks.put("forinthry_" + of + "_stairs", "minecraft:stairs");
            blocks.put("forinthry_" + of + "_slab", "minecraft:slabs");
            blocks.put("forinthry_" + of + "_wall", "minecraft:walls");
        }
        return blocks;
    }

    // ---- How they behave ----

    /**
     * Any pickaxe gets each block whole, and a hand gets nothing. None gives light, and none is in a tag by which a recipe or a machine
     * would take it for plain stone. Walls hold on to others.
     */
    static void behavior(QaContext q) {
        q.server(() -> {
            BLOCKS.forEach((name, shape) -> block(q, name, shape));
            for (String wall : List.of("forinthry_stone_wall", "forinthry_brick_wall")) {
                for (Block beside : List.of(Blocks.COBBLESTONE_WALL, QaItems.block("forinthry_brick_wall"), QaItems.block(STONE))) {
                    q.level().setBlockAndUpdate(BENCH, QaItems.block(wall).defaultBlockState());
                    q.level().setBlockAndUpdate(BENCH.east(), beside.defaultBlockState());
                    BlockState held = q.level().getBlockState(BENCH);
                    //? if >=26.1 {
                    WallSide side = held.getValue(WallBlock.EAST);
                    //?} else {
                    /*WallSide side = held.getValue(WallBlock.EAST_WALL);
                    *///?}
                    QaContext.check(side != WallSide.NONE, wall + " does not hold on to " + beside);
                }
            }
            q.level().setBlockAndUpdate(BENCH, Blocks.AIR.defaultBlockState());
            q.level().setBlockAndUpdate(BENCH.east(), Blocks.AIR.defaultBlockState());
        });
        q.note(BLOCKS.size() + " blocks");
    }

    private static void block(QaContext q, String name, String shape) {
        Block block = QaItems.block(name);
        BlockState state = block.defaultBlockState();
        Set<String> tags = new TreeSet<>(Set.of("minecraft:mineable/pickaxe"));
        if (!shape.isEmpty()) {
            tags.add(shape);
        }
        QaContext.equal(ours(block.builtInRegistryHolder().tags().map(QaCompat::id)), tags, "tags of the block " + name);
        tags.remove("minecraft:mineable/pickaxe");
        QaContext.equal(ours(QaItems.item(name).builtInRegistryHolder().tags().map(QaCompat::id)), tags, "tags of the item " + name);
        QaContext.equal(state.getDestroySpeed(q.level(), BENCH), 2.0F, "hardness of " + name);
        QaContext.equal(block.getExplosionResistance(), 6.0F, "blast resistance of " + name);
        QaContext.check(state.requiresCorrectToolForDrops(), name + " needs no tool");
        QaContext.check(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "a wooden pickaxe is no tool for " + name);
        QaContext.check(!ItemStack.EMPTY.isCorrectToolForDrops(state), "a hand is a tool for " + name);
        for (BlockState each : block.getStateDefinition().getPossibleStates()) {
            QaContext.equal(each.getLightEmission(), 0, "light of " + each);
            QaContext.check(!each.ignitedByLava(), "lava lights " + each);
            boolean two = each.toString().contains("type=double");
            List<String> drops = Block.getDrops(each, q.level(), BENCH, null, q.player(), new ItemStack(Items.WOODEN_PICKAXE)).stream()
                    .map(QaItems::label).toList();
            QaContext.equal(drops, List.of((two ? 2 : 1) + " wildycraft:" + name), "drops of " + each);
        }
    }

    /** Without the tags that the loaders and libraries give to shapes and to all that can be mined, which say nothing of stone. */
    private static Set<String> ours(Stream<String> tags) {
        return tags.filter(tag -> tag.startsWith("minecraft:") || tag.contains("stone")).collect(Collectors.toCollection(TreeSet::new));
    }

    // ---- What makes them ----

    /** Rows of a crafting grid and what they make. C is cinder, S stone, B bricks, L a stone slab, X chiseled stone, M magma. */
    private static final Map<List<String>, String> CRAFTED = Map.ofEntries(
            Map.entry(List.of("SS", "SS"), "4 " + BRICKS), Map.entry(List.of("S", "S"), "2 forinthry_pillar"),
            Map.entry(List.of("L", "L"), "1 chiseled_forinthry_stone"),
            Map.entry(List.of("BBB", "BMB", "BBB"), "8 smouldering_forinthry_bricks"),
            Map.entry(List.of(" X ", "XMX", " X "), "4 smouldering_chiseled_forinthry_stone"),
            Map.entry(List.of("S  ", "SS ", "SSS"), "4 forinthry_stone_stairs"), Map.entry(List.of("SSS"), "6 forinthry_stone_slab"),
            Map.entry(List.of("SSS", "SSS"), "6 forinthry_stone_wall"), Map.entry(List.of("B  ", "BB ", "BBB"), "4 forinthry_brick_stairs"),
            Map.entry(List.of("BBB"), "6 forinthry_brick_slab"), Map.entry(List.of("BBB", "BBB"), "6 forinthry_brick_wall"),
            // Cinder is no stone yet, and none of this makes stone tools or furnaces.
            Map.entry(List.of("CC", "CC"), "0 air"), Map.entry(List.of("SSS", "S S", "SSS"), "0 air"),
            Map.entry(List.of("CCC", "C C", "CCC"), "0 air"));
    private static final Map<Character, String> PARTS = Map.of('C', "forinthry_cinder", 'S', STONE, 'B', BRICKS, 'L', "forinthry_stone_slab",
            'X', "chiseled_forinthry_stone");
    /** What a stonecutter makes of each block, and nothing of the others. */
    private static final Map<String, List<String>> CARVED = Map.of(
            STONE, List.of("1 chiseled_forinthry_stone", "1 forinthry_brick_stairs", "1 forinthry_brick_wall", "1 forinthry_bricks",
                    "1 forinthry_pillar", "1 forinthry_stone_stairs", "1 forinthry_stone_wall", "2 forinthry_brick_slab", "2 forinthry_stone_slab"),
            BRICKS, List.of("1 chiseled_forinthry_stone", "1 forinthry_brick_stairs", "1 forinthry_brick_wall", "2 forinthry_brick_slab"));

    static void recipes(QaContext q) {
        q.server(() -> {
            CRAFTED.forEach((rows, made) -> {
                List<ItemStack> grid = new ArrayList<>();
                for (char part : String.join("", rows).toCharArray()) {
                    grid.add(part == ' ' ? ItemStack.EMPTY : part == 'M' ? new ItemStack(Items.MAGMA_BLOCK) : QaItems.stack(PARTS.get(part)));
                }
                String wanted = made.startsWith("0") ? "0 minecraft:air" : made.replace(" ", " wildycraft:");
                QaContext.equal(QaItems.label(QaItems.craft(q, rows.get(0).length(), rows.size(), grid)), wanted, "made of " + rows);
                QaContext.equal(QaItems.craftAll(q, rows.get(0).length(), rows.size(), grid).size(), made.startsWith("0") ? 0 : 1,
                        "how many recipes take " + rows);
            });
            Map<String, String> smelted = Map.of("forinthry_cinder", STONE, BRICKS, "cracked_forinthry_bricks");
            for (String name : Stream.concat(BLOCKS.keySet().stream(), Stream.of("forinthry_cinder")).toList()) {
                String made = smelted.containsKey(name) ? "1 wildycraft:" + smelted.get(name) : "0 minecraft:air";
                QaContext.equal(QaItems.label(QaItems.smelt(q, QaItems.stack(name))), made, "smelted from " + name);
                List<String> carved = QaItems.carve(q, QaItems.stack(name)).stream().map(QaItems::label).sorted().toList();
                QaContext.equal(carved, CARVED.getOrDefault(name, List.of()).stream().map(each -> each.replace(" ", " wildycraft:")).toList(),
                        "carved from " + name);
            }
            long own = QaItems.recipes(q).stream().filter(id -> id.contains("forinthry")).count();
            QaContext.equal(own, 26L, "recipes of the set");
        });
    }

    /** The recipe book shows what cinder is smelted into, and then each recipe as soon as somebody has what it is made of. */
    static void unlocks(QaContext q) {
        q.cmd("advancement revoke @s everything");
        List<String> all = q.server(() -> {
            q.player().getInventory().clearContent();
            q.player().resetRecipes(q.level().getServer().getRecipeManager().getRecipes());
            return QaItems.recipes(q).stream().filter(id -> id.contains("forinthry")).toList();
        });
        q.ticks(2);
        q.server(() -> {
            all.forEach(recipe -> QaContext.check(!QaItems.knows(q, recipe), recipe + " is known already"));
            q.player().getInventory().add(QaItems.stack("forinthry_cinder"));
        });
        q.waitServer("the recipe of stone", 60, () -> QaItems.knows(q, STONE));
        q.server(() -> {
            QaContext.equal(all.stream().filter(recipe -> QaItems.knows(q, recipe)).toList(), List.of(STONE), "recipes known from cinder");
            List.of(STONE, BRICKS, "forinthry_stone_slab", "chiseled_forinthry_stone").forEach(item -> q.player().getInventory().add(QaItems.stack(item)));
        });
        q.waitServer("all recipes of the set", 60, () -> all.stream().allMatch(recipe -> QaItems.knows(q, recipe)));
        q.clearInventory();
    }

    // ---- Looks ----

    /** A ruin with every block of the set, by day and by night, from close by and from afar. */
    static void look(QaContext q) {
        q.gameMode(GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        try {
            ruin(q);
            views(q, "day");
            q.cmd("time set 18000");
            q.ticks(20);
            views(q, "night");
            q.cmd("time set 1000");
            WoodUseTests.clear(q);
            patterns(q);
            WoodUseTests.picture(q, -1.5, 3.4, 8, "stone-walls.png");
        } finally {
            q.cmd("time set 1000");
            WoodUseTests.clear(q);
            q.resetView();
            q.gameMode(GameType.CREATIVE);
        }
    }

    private static void views(QaContext q, String time) {
        WoodUseTests.picture(q, -1.6, 2.8, 14, "stone-" + time + ".png");
        q.cmd("tp @s 3 " + (GROUND + 0.6) + " 2.6 -20 2");
        q.ticks(10);
        q.screenshot("stone-" + time + "_close.png");
        WoodUseTests.picture(q, -22, 3.5, 4, "stone-" + time + "_far.png");
    }

    private static void ruin(QaContext q) {
        fill(q, -6, 1, 8, 6, 4, 8, BRICKS);
        fill(q, -4, 2, 8, -2, 4, 8, "cracked_forinthry_bricks");
        fill(q, -6, 1, 7, 6, 1, 7, STONE);
        for (int x : new int[]{-6, -1, 1, 6}) {
            fill(q, x, 2, 7, x, 3, 7, "forinthry_pillar");
            put(q, x, 4, 7, Math.abs(x) == 1 ? "smouldering_chiseled_forinthry_stone" : "chiseled_forinthry_stone");
        }
        put(q, 3, 2, 8, "smouldering_forinthry_bricks");
        put(q, 4, 3, 8, "smouldering_forinthry_bricks");
        put(q, 5, 1, 6, "smouldering_forinthry_bricks");
        put(q, 4, 1, 6, "smouldering_chiseled_forinthry_stone");
        put(q, 3, 1, 6, "chiseled_forinthry_stone");
        fill(q, -6, 5, 8, -3, 5, 8, "forinthry_brick_wall");
        fill(q, 2, 5, 8, 6, 5, 8, "forinthry_brick_slab");
        fill(q, -1, 1, 6, 1, 1, 6, "forinthry_brick_stairs[facing=south]");
        fill(q, -4, 1, 5, -3, 1, 5, "forinthry_stone_stairs[facing=south]");
        fill(q, -6, 1, 4, -5, 1, 4, "forinthry_stone_slab");
        fill(q, 5, 1, 3, 7, 1, 3, "forinthry_stone_wall");
        put(q, 7, 1, 4, "forinthry_stone_wall");
        fill(q, -3, 1, 3, -1, 1, 3, "forinthry_pillar[axis=x]");
        put(q, 2, 1, 3, "forinthry_brick_slab[type=top]");
        // Beside the blocks that it has to be told apart from.
        q.setblock(-8, GROUND + 1, 7, "wildycraft:forinthry_cinder");
        q.setblock(-8, GROUND + 2, 7, "blackstone");
        q.setblock(-8, GROUND + 3, 7, "deepslate_bricks");
        q.setblock(8, GROUND + 1, 7, "polished_blackstone_bricks");
        q.setblock(8, GROUND + 2, 7, "magma_block");
    }

    /** Whole walls of each block with a pattern, which has to go on from one block to the next. */
    private static void patterns(QaContext q) {
        List<String> shown = List.of(STONE, BRICKS, "cracked_forinthry_bricks", "forinthry_pillar", "chiseled_forinthry_stone",
                "smouldering_forinthry_bricks", "smouldering_chiseled_forinthry_stone");
        for (int i = 0; i < shown.size(); i++) {
            int x = 10 - 3 * i;
            fill(q, x - 2, 1, 7, x, 3, 7, shown.get(i));
        }
        fill(q, -6, 1, 4, -3, 1, 4, "forinthry_brick_slab");
        fill(q, -2, 1, 4, 1, 1, 4, "forinthry_brick_slab[type=top]");
        fill(q, 3, 1, 4, 6, 1, 4, "forinthry_brick_wall");
    }

    private static void put(QaContext q, int x, int y, int z, String block) {
        q.setblock(x, GROUND + y, z, "wildycraft:" + block);
    }

    private static void fill(QaContext q, int x, int y, int z, int toX, int toY, int toZ, String block) {
        q.cmd("fill " + x + " " + (GROUND + y) + " " + z + " " + toX + " " + (GROUND + toY) + " " + toZ + " wildycraft:" + block);
    }
}
