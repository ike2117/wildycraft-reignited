package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import io.github.ike2117.wildycraft.world.block.StarWindowBlock;
import io.github.ike2117.wildycraft.world.block.TimberedPlasterBlock;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Altars, Timbered Plaster and Star Windows of the woods of other mods. A normal run has no such mods, so there it only checks that nothing depends on them.
 * qa/README.md says how to run it with them.
 */
final class OtherWoodTests {
    /** Where Every Compat puts what our module makes. */
    private static final String MADE = "ec/";
    private static final List<Kind> KINDS = List.of(new Kind(PrayerAltarBlock.class, "_prayer_altar", " Prayer Altar", 1),
            new Kind(TimberedPlasterBlock.class, "_timbered_plaster", " Timbered Plaster", 4),
            new Kind(StarWindowBlock.class, "_star_window", " Star Window", 4));
    private static final int GROUND = QaSuite.FLOOR;
    private static final int PER_ROW = 6;

    /** What gradle/qa.gradle has been asked to add: none, planks, compat or waystones. */
    private static final String MODS = System.getProperty("wildycraft.qa.other_woods", "none");
    /** All the woods of Biomes O' Plenty, the mod that is added. */
    private static final List<String> WOODS = List.of("dead", "empyreal", "fir", "hellbark", "jacaranda", "magic", "mahogany", "maple",
            //? if >=26.1
            "origin_oak",
            "palm", "pine", "redwood", "umbran", "willow");

    /** What each wood makes: its class, how its names end, and how many come of one crafting. */
    private record Kind(Class<? extends Block> type, String id, String title, int count) {
        Block oak() {
            return QaItems.block("oak" + id);
        }

        List<ItemStack> grid(Item planks) {
            ItemStack wood = new ItemStack(planks);
            if (type == TimberedPlasterBlock.class) {
                ItemStack stick = new ItemStack(Items.STICK);
                return List.of(wood, stick, wood, stick, new ItemStack(Items.CALCITE), stick, wood, stick, wood);
            }
            if (type == StarWindowBlock.class) {
                ItemStack blue = QaItems.vanilla("blue_stained_glass_pane");
                return List.of(wood, blue, wood, blue, QaItems.vanilla("yellow_stained_glass_pane"), blue, wood, blue, wood);
            }
            ItemStack gold = new ItemStack(Items.GOLD_INGOT);
            return List.of(gold, QaItems.vanilla("white_wool"), gold, wood, new ItemStack(Items.BONE_BLOCK), wood, wood, wood, wood);
        }
    }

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

    private static List<Block> made(Kind kind) {
        return BuiltInRegistries.BLOCK.stream().filter(kind.type()::isInstance)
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

    /** All planks make exactly one thing of each kind: of their own wood if Every Compat has made one, and the oak one otherwise. */
    static void all(QaContext q) {
        List<Item> planks = otherPlanks();
        Set<String> woods = foundWoods();
        q.note(planks.size() + " other planks, woods found: " + (woods == null ? "no Every Compat" : woods.size()));
        // By what the run was asked for, so that a mod that is missing or has stopped to work cannot pass.
        QaContext.equal(sorted(planks.stream().map(OtherWoodTests::name)),
                sorted(MODS.equals("none") || MODS.equals(QaWaystones.MODE) ? Stream.of() : WOODS.stream().map(wood -> "biomesoplenty:" + wood + "_planks")), "planks of other mods");
        QaContext.equal(woods != null, MODS.equals("compat"), "whether Every Compat is there");
        if (woods != null) {
            q.note(String.join(", ", woods));
            WoodSetTests.WOODS.forEach(wood -> QaContext.check(woods.stream().anyMatch(found -> found.contains("wildycraft:" + wood)),
                    "Every Compat does not know " + wood + " as a wood: " + woods));
        }
        KINDS.forEach(kind -> check(q, kind, planks));
        if (!planks.isEmpty()) {
            show(q, orOak(KINDS.get(0)), orOak(KINDS.get(1)), orOak(KINDS.get(2)));
        }
    }

    private static List<Block> orOak(Kind kind) {
        List<Block> made = made(kind);
        return made.isEmpty() ? List.of(kind.oak()) : made;
    }

    private static void check(QaContext q, Kind kind, List<Item> planks) {
        List<Block> made = made(kind);
        QaContext.equal(sorted(made.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).getPath())),
                sorted(MODS.equals("compat") ? WOODS.stream().map(wood -> MADE + "biomesoplenty/" + wood + kind.id()) : Stream.of()),
                "blocks of the kind" + kind.title() + " that Every Compat has made");
        Set<String> crafted = new HashSet<>();
        q.server(() -> {
            planks.forEach(item -> crafted.add(madeOf(q, kind, item)));
            made.forEach(block -> {
                String name = BuiltInRegistries.BLOCK.getKey(block).toString();
                QaContext.check(crafted.contains(kind.count() + " " + name), "no planks make " + name);
                likeOak(q, kind, block, name);
            });
        });
        q.client(() -> {
            made.forEach(block -> QaContext.check(new ItemStack(block).getHoverName().getString().endsWith(kind.title()),
                    "the name of " + block + " is " + new ItemStack(block).getHoverName().getString()));
            return null;
        });
    }

    /** What one kind of planks makes, after checking that it is right. */
    private static String madeOf(QaContext q, Kind kind, Item planks) {
        List<String> results = QaItems.craftAll(q, 3, 3, kind.grid(planks)).stream().map(QaItems::label).toList();
        String id = name(planks);
        String own = "wildycraft:" + MADE + id.replace(':', '/').replaceFirst("_planks$", "") + kind.id();
        String wanted = MODS.equals("compat") ? own : "wildycraft:oak" + kind.id();
        QaContext.equal(results, List.of(kind.count() + " " + wanted), "what " + id + " make of the kind" + kind.title());
        q.note(id + " -> " + results.get(0));
        if (kind.type() != PrayerAltarBlock.class && MODS.equals("compat")) {
            BlockState wood = Block.byItem(planks).defaultBlockState();
            BlockState made = made(kind).stream().filter(block -> own.equals(BuiltInRegistries.BLOCK.getKey(block).toString())).findFirst()
                    .orElseThrow().defaultBlockState();
            QaContext.equal(GielinorTreeTests.burns(q.level(), made), wood.ignitedByLava(), "whether fire eats " + own);
            BlockState sounds = kind.type() == StarWindowBlock.class ? kind.oak().defaultBlockState() : wood;
            QaContext.check(made.getSoundType() == sounds.getSoundType(), "sound of " + own);
        }
        return results.get(0);
    }

    private static void likeOak(QaContext q, Kind kind, Block block, String name) {
        Block oak = kind.oak();
        BlockState state = block.defaultBlockState();
        BlockState like = oak.defaultBlockState();
        QaContext.check(!(block instanceof PrayerAltarBlock altar) || altar.tier() == PrayerAltarBlock.Tier.OAK, name + " is another altar");
        if (block instanceof PrayerAltarBlock) {
            MonkTests.isJobSite(block);
        }
        List<String> missing = oak.builtInRegistryHolder().tags().filter(tag -> !block.builtInRegistryHolder().is(tag))
                .map(tag -> tag.location().toString())
                // Every Compat's library notes there which wood a block is of.
                .filter(tag -> !tag.startsWith("minecraft:wood_type/")).toList();
        QaContext.equal(missing, List.of(), "tags that only the oak one has, and not " + name);
        QaContext.equal(Block.getDrops(state, q.level(), BlockPos.ZERO, null).stream().map(QaItems::label).toList(), List.of("1 " + name), "drops of " + name);
        QaContext.equal(state.requiresCorrectToolForDrops(), like.requiresCorrectToolForDrops(), "whether " + name + " needs a tool");
        QaContext.check(state.is(BlockTags.MINEABLE_WITH_AXE), "axes do not break " + name);
        QaContext.equal(state.getDestroySpeed(q.level(), BlockPos.ZERO), like.getDestroySpeed(q.level(), BlockPos.ZERO), "strength of " + name);
        QaContext.equal(state.getLightEmission(), like.getLightEmission(), "light of " + name);
    }

    private static void show(QaContext q, List<Block> altars, List<Block> plasters, List<Block> windows) {
        q.gameMode(GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        try {
            q.server(() -> IntStream.range(0, altars.size()).forEach(i -> q.level().setBlockAndUpdate(
                    new BlockPos(5 - 2 * (i % PER_ROW), GROUND + 1 + i / PER_ROW, 3 + 2 * (i / PER_ROW)), altars.get(i).defaultBlockState())));
            WoodUseTests.picture(q, -0.5, 3.4, 27, "woods-other_mods.png");
            WoodUseTests.clear(q);
            q.server(() -> VillageBlockTests.wall(q, plasters, plasters.size() / 2, 1, 6));
            WoodUseTests.picture(q, -0.5, 1, 0, "woods-other_mods_plaster.png");
            WoodUseTests.clear(q);
            q.server(() -> VillageBlockTests.rowOfWindows(q, windows, windows.size() / 2, 2, 6));
            WoodUseTests.picture(q, -0.5, 1, 0, "woods-other_mods_windows.png");
        } finally {
            WoodUseTests.clear(q);
            q.resetView();
            q.gameMode(GameType.CREATIVE);
        }
    }
}
