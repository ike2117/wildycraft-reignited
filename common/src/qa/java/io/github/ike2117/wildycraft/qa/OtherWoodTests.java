package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Altars of the woods of other mods. A normal run has no such mods, so there it only checks that nothing depends on them.
 * qa/README.md says how to run it with them.
 */
final class OtherWoodTests {
    /** Where Every Compat puts what our module makes. */
    private static final String MADE = "ec/";
    private static final String ALTAR = "_prayer_altar";
    private static final int GROUND = QaSuite.FLOOR;
    private static final int PER_ROW = 6;

    /** What gradle/qa.gradle has been asked to add: none, planks, compat or waystones. */
    private static final String MODS = System.getProperty("wildycraft.qa.other_woods", "none");
    /** All the woods of Biomes O' Plenty, the mod that is added. */
    private static final List<String> WOODS = List.of("dead", "empyreal", "fir", "hellbark", "jacaranda", "magic", "mahogany", "maple",
            //? if >=26.1
            "origin_oak",
            "palm", "pine", "redwood", "umbran", "willow");

    private OtherWoodTests() {
    }

    private static String name(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    private static List<String> sorted(Stream<String> names) {
        return names.sorted().toList();
    }

    private static List<Item> otherPlanks() {
        return BuiltInRegistries.ITEM.stream().filter(item -> new ItemStack(item).is(ItemTags.PLANKS))
                .filter(item -> !name(item).startsWith("minecraft:") && !name(item).startsWith("wildycraft:"))
                .sorted(Comparator.comparing(OtherWoodTests::name)).toList();
    }

    private static List<Block> madeAltars() {
        return BuiltInRegistries.BLOCK.stream().filter(PrayerAltarBlock.class::isInstance)
                .filter(block -> BuiltInRegistries.BLOCK.getKey(block).getPath().startsWith(MADE))
                .sorted(Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString())).toList();
    }

    /** The names of the woods that Every Compat's library has found, or null without it. The mod never needs its classes, so by name. */
    private static Set<String> foundWoods() {
        try {
            Class<?> type = Class.forName("net.mehvahdjukaar.moonlight.api.set.wood.WoodTypeRegistry");
            Object woods = type.getMethod("getValues").invoke(type.getField("INSTANCE").get(null));
            return ((Collection<?>) woods).stream().map(Object::toString).collect(Collectors.toSet());
        } catch (ClassNotFoundException e) {
            return null;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Every Compat's library has no list of woods", e);
        }
    }

    /** Leaves the loader's list of warnings before the title screen, which is about the other mods if they are there. */
    static boolean passWarnings(QaContext q) {
        if (q.mc.screen != null && q.mc.screen.getClass().getSimpleName().equals("LoadingErrorScreen") && (foundWoods() != null || MODS.equals(QaWaystones.MODE))) {
            q.mc.setScreen(new TitleScreen());
        }
        return q.mc.screen instanceof TitleScreen;
    }

    /** All planks make exactly one altar: of their own wood if Every Compat has made one, and the oak one otherwise. */
    static void altars(QaContext q) {
        List<Item> planks = otherPlanks();
        Set<String> woods = foundWoods();
        List<Block> made = madeAltars();
        q.note(planks.size() + " other planks, " + made.size() + " altars of them, woods found: " + (woods == null ? "no Every Compat" : woods.size()));
        // By what the run was asked for, so that a mod that is missing or has stopped to work cannot pass.
        QaContext.equal(sorted(planks.stream().map(OtherWoodTests::name)),
                sorted(MODS.equals("none") || MODS.equals(QaWaystones.MODE) ? Stream.of() : WOODS.stream().map(wood -> "biomesoplenty:" + wood + "_planks")), "planks of other mods");
        QaContext.equal(woods != null, MODS.equals("compat"), "whether Every Compat is there");
        QaContext.equal(sorted(made.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).getPath())),
                sorted(MODS.equals("compat") ? WOODS.stream().map(wood -> MADE + "biomesoplenty/" + wood + ALTAR) : Stream.of()),
                "altars that Every Compat has made");
        if (woods != null) {
            q.note(String.join(", ", woods));
            WoodSetTests.WOODS.forEach(wood -> QaContext.check(woods.stream().anyMatch(found -> found.contains("wildycraft:" + wood)),
                    "Every Compat does not know " + wood + " as a wood: " + woods));
        }
        Set<String> crafted = new HashSet<>();
        q.server(() -> planks.forEach(item -> crafted.add(altarOf(q, item))));
        q.server(() -> made.forEach(block -> {
            String name = "1 " + BuiltInRegistries.BLOCK.getKey(block);
            QaContext.check(crafted.contains(name), "no planks make " + name);
            likeOak(q, block, name);
        }));
        if (!planks.isEmpty()) {
            q.client(() -> {
                made.forEach(block -> QaContext.check(new ItemStack(block).getHoverName().getString().endsWith(" Prayer Altar"),
                        "the name of " + block + " is " + new ItemStack(block).getHoverName().getString()));
                return null;
            });
            show(q, made.isEmpty() ? List.of(QaItems.block("oak_prayer_altar")) : made);
        }
    }

    /** What one kind of planks makes, after checking that it is right. */
    private static String altarOf(QaContext q, Item planks) {
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        ItemStack wood = new ItemStack(planks);
        List<ItemStack> grid = List.of(gold, new ItemStack(QaItems.vanilla("white_wool").getItem()), gold,
                wood, new ItemStack(Items.BONE_BLOCK), wood, wood, wood, wood);
        List<String> results = QaItems.craftAll(q, 3, 3, grid).stream().map(QaItems::label).toList();
        String id = name(planks);
        String own = "wildycraft:" + MADE + id.replace(':', '/').replaceFirst("_planks$", "") + ALTAR;
        QaContext.equal(results, List.of("1 " + (MODS.equals("compat") ? own : "wildycraft:oak_prayer_altar")), "the altars that " + id + " makes");
        q.note(id + " -> " + results.get(0));
        return results.get(0);
    }

    private static void likeOak(QaContext q, Block block, String name) {
        Block oak = QaItems.block("oak_prayer_altar");
        BlockState state = block.defaultBlockState();
        QaContext.check(((PrayerAltarBlock) block).tier() == PrayerAltarBlock.Tier.OAK, name + " is another altar");
        List<String> missing = oak.builtInRegistryHolder().tags().filter(tag -> !block.builtInRegistryHolder().is(tag))
                .map(tag -> tag.location().toString())
                // Every Compat's library notes there which wood a block is of.
                .filter(tag -> !tag.startsWith("minecraft:wood_type/")).toList();
        QaContext.equal(missing, List.of(), "tags that only the oak altar has, and not " + name);
        QaContext.equal(Block.getDrops(state, q.level(), BlockPos.ZERO, null).stream().map(QaItems::label).toList(), List.of(name), "drops of " + name);
        QaContext.check(state.requiresCorrectToolForDrops() && new ItemStack(Items.WOODEN_AXE).isCorrectToolForDrops(state), name + " does not need an axe");
        QaContext.equal(state.getDestroySpeed(q.level(), BlockPos.ZERO), oak.defaultBlockState().getDestroySpeed(q.level(), BlockPos.ZERO),
                "strength of " + name);
        QaContext.equal(state.getLightEmission(), oak.defaultBlockState().getLightEmission(), "light of " + name);
    }

    private static void show(QaContext q, List<Block> altars) {
        q.gameMode(GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        try {
            q.server(() -> IntStream.range(0, altars.size()).forEach(i -> q.level().setBlockAndUpdate(
                    new BlockPos(5 - 2 * (i % PER_ROW), GROUND + 1 + i / PER_ROW, 3 + 2 * (i / PER_ROW)), altars.get(i).defaultBlockState())));
            WoodUseTests.picture(q, -0.5, 3.4, 27, "woods-other_mods.png");
        } finally {
            WoodUseTests.clear(q);
            q.resetView();
            q.gameMode(GameType.CREATIVE);
        }
    }
}
