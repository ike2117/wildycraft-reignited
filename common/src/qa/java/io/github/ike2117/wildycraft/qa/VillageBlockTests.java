package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.block.StarWindowBlock;
import io.github.ike2117.wildycraft.world.block.TimberedPlasterBlock;
import io.github.ike2117.wildycraft.world.block.TimberedPlasterBlock.Pattern;
import io.github.ike2117.wildycraft.world.block.VillageBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The blocks that Gielinor's villages add and players craft: Timbered Plaster and Star Windows of every wood, and Star Windows of stone. */
final class VillageBlockTests {
    private static final int GROUND = QaSuite.FLOOR;
    private static final BlockPos BENCH = new BlockPos(0, GROUND + 1, 3);
    private static final List<String> PLASTER = List.of("P/P", "/a/", "P/P");
    private static final List<String> WINDOW = List.of("PlP", "lYl", "PlP");
    private static final String KIND = "_timbered_plaster";
    private static final String STAR = "_star_window";
    /** The woods of vanilla's in the picture, below Gielinor's own. */
    private static final int PER_ROW = 12;
    private static final int WALL = 5;

    private VillageBlockTests() {
    }

    // ---- What they are ----

    /** Planks of each wood make plaster and windows of that wood, and mixed ones those of oak. All of them break, burn and drop as they should. */
    static void blocks(QaContext q) {
        List<String> woods = List.copyOf(VillageBlocks.timberedPlasters().keySet());
        //? if >=26.1 {
        QaContext.equal(woods.size(), 19, "woods with Timbered Plaster");
        //?} else {
        /*QaContext.equal(woods.size(), 18, "woods with Timbered Plaster");
        *///?}
        QaContext.equal(List.copyOf(VillageBlocks.woodenStarWindows().keySet()), woods, "woods with a Star Window");
        q.server(() -> {
            for (String wood : woods) {
                recipes(q, PLASTER, KIND, wood, woods);
                recipes(q, WINDOW, STAR, wood, woods);
                plaster(q, wood);
                woodenWindow(q, wood);
            }
            QaContext.equal(WoodSetTests.made(q, List.of("P/P", "/a/", "P/ "), List.of("willow", "oak")), "0 minecraft:air", "plaster without all planks");
            window(q, "star_window", "stone_bricks", BlockTags.MINEABLE_WITH_PICKAXE);
            window(q, "sandstone_star_window", "cut_sandstone", BlockTags.MINEABLE_WITH_PICKAXE);
        });
        q.note(woods.size() + " woods");
    }

    /** What planks of a wood make in a pattern, alone and mixed with each of the others. */
    private static void recipes(QaContext q, List<String> pattern, String kind, String wood, List<String> woods) {
        QaContext.equal(WoodSetTests.made(q, pattern, List.of(wood)), "4 wildycraft:" + wood + kind, "made of planks of " + wood);
        for (String other : woods) {
            if (!other.equals(wood)) {
                QaContext.equal(WoodSetTests.made(q, pattern, List.of(wood, other)), "4 wildycraft:oak" + kind, "made of " + wood + " and " + other);
            }
        }
    }

    private static Block planks(String wood) {
        return WoodSetTests.WOODS.contains(wood) ? QaItems.block(wood + "_planks") : QaItems.vanillaBlock(wood + "_planks");
    }

    /** Glass as the Star Windows of stone, in a frame that burns and breaks as wood. */
    private static void woodenWindow(QaContext q, String wood) {
        String name = wood + STAR;
        Block block = QaItems.block(name);
        BlockState state = block.defaultBlockState();
        BlockState stone = QaItems.block("star_window").defaultBlockState();
        BlockState like = planks(wood).defaultBlockState();
        window(q, name, (WoodSetTests.WOODS.contains(wood) ? "wildycraft:" : "minecraft:") + wood + "_planks", BlockTags.MINEABLE_WITH_AXE);
        QaContext.equal(block.builtInRegistryHolder().tags().map(QaCompat::id).collect(Collectors.toSet()),
                QaItems.block("oak" + STAR).builtInRegistryHolder().tags().map(QaCompat::id).collect(Collectors.toSet()), "tags of " + name);
        QaContext.check(!state.requiresCorrectToolForDrops(), name + " needs a tool");
        QaContext.equal(state.getDestroySpeed(q.level(), BENCH), stone.getDestroySpeed(q.level(), BENCH), "how hard " + name + " is");
        QaContext.check(state.getSoundType() == stone.getSoundType() && !state.canOcclude(), name + " is no glass");
        QaContext.equal(state.getMapColor(q.level(), BENCH), like.getMapColor(q.level(), BENCH), "color of " + name + " on maps");
        QaContext.equal(state.ignitedByLava(), like.ignitedByLava(), "whether lava lights " + name);
        QaContext.equal(GielinorTreeTests.burns(q.level(), state), GielinorTreeTests.burns(q.level(), like), "whether fire eats " + name);
        QaContext.equal(QaItems.burnTime(q, new ItemStack(block)), 0, "burn time of " + name);
    }

    private static void plaster(QaContext q, String wood) {
        String name = wood + KIND;
        Block block = QaItems.block(name);
        Block planks = planks(wood);
        BlockState like = planks.defaultBlockState();
        BlockState state = block.defaultBlockState();
        QaContext.equal(state.getValue(TimberedPlasterBlock.PATTERN), Pattern.CROSS, "pattern of new " + name);
        QaContext.equal(block.builtInRegistryHolder().tags().map(QaCompat::id).collect(Collectors.toSet()),
                QaItems.block("oak" + KIND).builtInRegistryHolder().tags().map(QaCompat::id).collect(Collectors.toSet()), "tags of " + name);
        QaContext.check(state.is(BlockTags.MINEABLE_WITH_AXE) && !state.requiresCorrectToolForDrops(), "how " + name + " is broken");
        QaContext.equal(state.getDestroySpeed(q.level(), BENCH), like.getDestroySpeed(q.level(), BENCH), "how hard " + name + " is");
        QaContext.check(state.getSoundType() == like.getSoundType(), "sound of " + name);
        QaContext.check(state.canOcclude(), name + " lets light through");
        QaContext.equal(state.ignitedByLava(), like.ignitedByLava(), "whether lava lights " + name);
        QaContext.equal(GielinorTreeTests.burns(q.level(), state), GielinorTreeTests.burns(q.level(), like), "whether fire eats " + name);
        QaContext.equal(QaItems.burnTime(q, new ItemStack(block)), 0, "burn time of " + name);
        for (Pattern pattern : Pattern.values()) {
            BlockState each = state.setValue(TimberedPlasterBlock.PATTERN, pattern);
            QaContext.equal(drops(q, each), List.of("1 wildycraft:" + name), "drops of " + each);
            Pattern mirrored = pattern == Pattern.LEFT ? Pattern.RIGHT : pattern == Pattern.RIGHT ? Pattern.LEFT : Pattern.CROSS;
            for (Mirror mirror : List.of(Mirror.LEFT_RIGHT, Mirror.FRONT_BACK)) {
                QaContext.equal(each.mirror(mirror).getValue(TimberedPlasterBlock.PATTERN), mirrored, "mirrored " + each);
            }
            QaContext.equal(each.mirror(Mirror.NONE), each, "not mirrored");
        }
    }

    private static List<String> drops(QaContext q, BlockState state) {
        return Block.getDrops(state, q.level(), BENCH, null, q.player(), ItemStack.EMPTY).stream().map(QaItems::label).toList();
    }

    private static void window(QaContext q, String id, String frame, TagKey<Block> tool) {
        ItemStack corner = frame.startsWith("wildycraft:") ? QaItems.stack(frame.substring(frame.indexOf(':') + 1)) : QaItems.vanilla(frame.substring(frame.indexOf(':') + 1));
        ItemStack blue = QaItems.vanilla("blue_stained_glass_pane");
        List<ItemStack> grid = List.of(corner, blue, corner, blue, QaItems.vanilla("yellow_stained_glass_pane"), blue, corner, blue, corner);
        QaContext.equal(QaItems.craftAll(q, 3, 3, grid).stream().map(QaItems::label).toList(), List.of("4 wildycraft:" + id), "windows of " + frame);
        Block block = QaItems.block(id);
        BlockState state = block.defaultBlockState();
        QaContext.equal(drops(q, state), List.of("1 wildycraft:" + id), "drops of " + id + " without Silk Touch");
        QaContext.check(state.is(tool), id + " is not in " + tool.location());
        for (Direction view : Direction.Plane.HORIZONTAL) {
            set(q, BENCH, Blocks.AIR.defaultBlockState());
            q.player().setYRot(view.toYRot());
            use(q, new ItemStack(block), InteractionHand.MAIN_HAND, BENCH.below(), Direction.UP);
            BlockState placed = q.level().getBlockState(BENCH);
            QaContext.check(placed.is(block), "no " + id + " stands where it was set");
            Direction.Axis across = view.getClockWise().getAxis();
            QaContext.equal(placed.getValue(StarWindowBlock.AXIS), across, "how a window stands that was set by somebody who looks " + view);
            AABB box = placed.getShape(q.level(), BENCH).bounds();
            QaContext.equal(across == Direction.Axis.X ? box.getXsize() + " " + box.getZsize() : box.getZsize() + " " + box.getXsize(), "1.0 0.5", "its size");
            QaContext.equal(placed.rotate(Rotation.CLOCKWISE_90).getValue(StarWindowBlock.AXIS), view.getAxis(), "a window that is turned");
            QaContext.equal(placed.rotate(Rotation.COUNTERCLOCKWISE_90).getValue(StarWindowBlock.AXIS), view.getAxis(), "a window that is turned back");
            QaContext.equal(placed.rotate(Rotation.CLOCKWISE_180), placed, "a window that is turned around");
        }
        set(q, BENCH, Blocks.AIR.defaultBlockState());
        q.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    // ---- Axes ----

    private static void set(QaContext q, BlockPos pos, BlockState state) {
        q.level().setBlockAndUpdate(pos, state);
    }

    private static void use(QaContext q, ItemStack stack, InteractionHand hand, BlockPos pos, Direction side) {
        q.player().setItemInHand(hand, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false);
        q.player().gameMode.useItemOn(q.player(), q.level(), stack, hand, hit);
    }

    private static Pattern after(QaContext q, ItemStack stack, InteractionHand hand) {
        set(q, BENCH, QaItems.block("oak" + KIND).defaultBlockState());
        use(q, stack, hand, BENCH, Direction.NORTH);
        return q.level().getBlockState(BENCH).getValue(TimberedPlasterBlock.PATTERN);
    }

    /** An axe turns the brace of a placed block from one pattern to the next, and is worn by it. Nothing else does. */
    static void patterns(QaContext q) {
        try {
            q.gameMode(GameType.SURVIVAL);
            q.server(() -> set(q, BENCH, QaItems.block("willow" + KIND).defaultBlockState()));
            q.input.hold("minecraft:iron_axe");
            q.cmd("tp @s 0.5 " + (GROUND + 1) + " 0.5 0 30");
            q.ticks(3);
            int used = 0;
            for (Pattern wanted : List.of(Pattern.LEFT, Pattern.RIGHT, Pattern.CROSS)) {
                q.input.use();
                used++;
                q.waitClient("the pattern " + wanted, 20, () -> q.mc.level.getBlockState(BENCH).getValue(TimberedPlasterBlock.PATTERN) == wanted);
                q.ticks(5);
                QaContext.equal(q.server(() -> q.level().getBlockState(BENCH).getValue(TimberedPlasterBlock.PATTERN)), wanted, "the pattern on the server");
                QaContext.equal(q.mainHand().getDamageValue(), used, "how worn the axe is");
            }
            q.server(() -> {
                ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
                QaContext.equal(after(q, shovel, InteractionHand.MAIN_HAND), Pattern.CROSS, "after a shovel");
                QaContext.equal(after(q, new ItemStack(Items.IRON_AXE), InteractionHand.OFF_HAND), Pattern.LEFT, "after an axe in the other hand");
                QaContext.equal(after(q, QaItems.stack("rune_hatchet"), InteractionHand.MAIN_HAND), Pattern.LEFT, "after a hatchet of ours");
                q.player().setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
                QaContext.equal(after(q, new ItemStack(Items.IRON_AXE), InteractionHand.MAIN_HAND), Pattern.CROSS, "after an axe beside a shield");
                q.player().stopUsingItem();
                q.player().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            });
            q.gameMode(GameType.ADVENTURE);
            q.server(() -> QaContext.equal(after(q, new ItemStack(Items.IRON_AXE), InteractionHand.MAIN_HAND), Pattern.CROSS, "after an axe in adventure mode"));
            q.gameMode(GameType.CREATIVE);
            q.server(() -> {
                ItemStack axe = new ItemStack(Items.IRON_AXE);
                QaContext.equal(after(q, axe, InteractionHand.MAIN_HAND), Pattern.LEFT, "after an axe in creative mode");
                QaContext.equal(axe.getDamageValue(), 0, "how worn an axe is in creative mode");
            });
        } finally {
            q.gameMode(GameType.CREATIVE);
            q.server(() -> set(q, BENCH, Blocks.AIR.defaultBlockState()));
            q.clearInventory();
        }
    }

    // ---- Looks ----

    /** Three rows for some woods: from the ground up, a brace that rises, one that falls, and both. */
    static void wall(QaContext q, List<Block> plasters, int left, int bottom, int z) {
        List<Pattern> rows = List.of(Pattern.RIGHT, Pattern.LEFT, Pattern.CROSS);
        for (int i = 0; i < plasters.size(); i++) {
            for (int row = 0; row < rows.size(); row++) {
                set(q, new BlockPos(left - i, GROUND + bottom + row, z),
                        plasters.get(i).defaultBlockState().setValue(TimberedPlasterBlock.PATTERN, rows.get(row)));
            }
        }
    }

    /** Three windows in a wall of what frames them, and in front of it one along each axis alone. */
    private static void windows(QaContext q, String id, String frame, int right) {
        BlockState window = QaItems.block(id).defaultBlockState();
        BlockState wall = QaItems.vanillaBlock(frame).defaultBlockState();
        BlockPos.betweenClosed(right, GROUND + 1, WALL, right + 4, GROUND + 3, WALL).forEach(pos -> set(q, pos, wall));
        BlockPos.betweenClosed(right + 1, GROUND + 2, WALL, right + 3, GROUND + 2, WALL).forEach(pos -> set(q, pos, window));
        set(q, new BlockPos(right + 1, GROUND + 1, 3), window);
        set(q, new BlockPos(right + 3, GROUND + 1, 3), window.setValue(StarWindowBlock.AXIS, Direction.Axis.Z));
    }

    /** One window of each wood side by side from some place on, which is the left end for who looks at them. */
    static void rowOfWindows(QaContext q, List<Block> windows, int left, int up, int z) {
        for (int i = 0; i < windows.size(); i++) {
            set(q, new BlockPos(left - i, GROUND + up, z), windows.get(i).defaultBlockState());
        }
    }

    /** The windows of all woods in two rows, each on planks of its wood. */
    private static void woodenWindows(QaContext q) {
        List<String> names = List.copyOf(VillageBlocks.woodenStarWindows().keySet());
        List<List<String>> rows = List.of(names.subList(0, names.size() / 2), names.subList(names.size() / 2, names.size()));
        q.server(() -> {
            for (int row = 0; row < rows.size(); row++) {
                int up = 4 - 3 * row;
                List<String> woods = rows.get(row);
                for (int i = 0; i < woods.size(); i++) {
                    set(q, new BlockPos(woods.size() / 2 - i, GROUND + up, WALL), planks(woods.get(i)).defaultBlockState());
                }
                rowOfWindows(q, woods.stream().map(wood -> QaItems.block(wood + STAR)).toList(), woods.size() / 2, up + 1, WALL);
            }
        });
        WoodUseTests.picture(q, -0.6, 2.4, 0, "village-blocks_wooden_windows.png");
    }

    /** All woods in all patterns, with windows beside them, and some blocks alone. */
    static void look(QaContext q) {
        List<String> names = List.copyOf(VillageBlocks.timberedPlasters().keySet());
        int vanilla = names.size() - WoodSetTests.WOODS.size();
        List<Block> blocks = new ArrayList<>();
        names.forEach(name -> blocks.add(QaItems.block(name + KIND)));
        BlockState window = QaItems.block("star_window").defaultBlockState();
        q.gameMode(GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        try {
            q.server(() -> {
                wall(q, blocks.subList(0, vanilla), PER_ROW / 2, 1, WALL);
                wall(q, blocks.subList(vanilla, blocks.size()), PER_ROW / 2, 4, WALL);
                BlockPos.betweenClosed(-5, GROUND + 4, WALL, -1, GROUND + 6, WALL).forEach(pos -> set(q, pos, Blocks.STONE_BRICKS.defaultBlockState()));
                BlockPos.betweenClosed(-4, GROUND + 4, WALL, -2, GROUND + 6, WALL).forEach(pos -> set(q, pos, window));
            });
            WoodUseTests.picture(q, -1, 2.4, 0, "village-blocks.png");
            WoodUseTests.clear(q);
            q.server(() -> {
                for (int i = 0; i < 3; i++) {
                    BlockState oak = QaItems.block("oak" + KIND).defaultBlockState();
                    set(q, new BlockPos(4 - 2 * i, GROUND + 1, 3), oak.setValue(TimberedPlasterBlock.PATTERN, Pattern.values()[i]));
                }
                set(q, new BlockPos(-2, GROUND + 1, 3), window);
                set(q, new BlockPos(-4, GROUND + 1, 3), window.setValue(StarWindowBlock.AXIS, Direction.Axis.Z));
            });
            WoodUseTests.picture(q, -0.6, 1.6, 30, "village-blocks_alone.png");
            WoodUseTests.clear(q);
            q.server(() -> {
                windows(q, "star_window", "stone_bricks", 1);
                windows(q, "sandstone_star_window", "cut_sandstone", -5);
            });
            WoodUseTests.picture(q, -0.6, 2, 15, "village-blocks_windows.png");
            WoodUseTests.clear(q);
            woodenWindows(q);
        } finally {
            WoodUseTests.clear(q);
            q.resetView();
            q.gameMode(GameType.CREATIVE);
        }
    }
}
