package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.LumbridgeBridgePlan;
import io.github.ike2117.wildycraft.world.LumbridgeCastleStructure;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Server-safe checks for the bridge and the dock beside Lumbridge Castle in finished chunks: that they stand, can be walked,
 * hold what they should and keep monsters away. Must never import client classes.
 */
final class LumbridgeBridgeServer {
    private static final int MID = LumbridgeBridge.MID;
    private static final int WATER = LumbridgeBridge.WATER;
    private static final int BOARDS = LumbridgeBridge.BOARDS;
    private static final int DEEPEST = 40;
    private static final int HIGHEST = 16;
    private static final int PLACES = 60_000;
    /** So high above the river, everything has to be free for boats. */
    private static final int CLEARANCE = 3;
    /** The bridge reaches so far from the middle of its road. */
    private static final int WIDTH = 5;
    private static final int PIER = 3;
    /** So many eighths a fish on a barrel is turned, from the castle's side. One on the dock's stall is not. */
    private static final int FISH = 7;
    private static final int CAVES = 40;
    private static final List<String> GOLD_ON_BLUE = List.of("rhombus/white", "border/yellow");
    private static final List<String> BLUE_ON_WHITE = List.of("rhombus/blue", "border/blue");

    private LumbridgeBridgeServer() {
    }

    /** The usual test world has a wide river: runs on a headless server when pictures are off. */
    static void dock(QaServerContext q) {
        dockChecked(q);
    }

    static LumbridgeBridge dockChecked(QaServerContext q) {
        LumbridgeBridge dock = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
        q.note(dock.plan().toString());
        QaServerContext.check(dock.plan().isDock(), "no dock at a river of 111 blocks");
        int n = dock.plan().near();
        int e = dock.plan().far();
        try (GielinorChunks land = GielinorChunks.finished(q, spot(dock, n), 72)) {
            untilLoaded(q, dock);
            q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                stands(q, level, dock);
                walks(level, dock, Map.of("the shed", at(n + 5, BOARDS, MID - 6), "the quay", at(n + 8, BOARDS, MID + 5), "the jetty", at(n + 14, BOARDS, MID + 8),
                        "the end of the pier", at(e - 1, BOARDS, MID), "the place to fish", at(e - 3, BOARDS, MID - 4)));
                holds(q, level, dock, at(e - 4, BOARDS + 1, MID - 5));
                keepsMonstersAway(level, dock, List.of(at(-29, 1, 2), at(n + 5, BOARDS + 1, MID), at(e - 1, BOARDS + 1, MID + 1)));
                QaServerContext.equal(entities(level, dock), new TreeMap<>(Map.of("minecraft:cod", 1, "minecraft:salmon", 2, "spruce", 2, "oak", 1)), "fish and boats");
            });
        }
        return dock;
    }

    /** The bridge of the open world, after all that can be checked without a look at it. */
    static LumbridgeBridge checked(QaServerContext q, int spans, int around) {
        LumbridgeBridge bridge = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
        LumbridgeBridgePlan plan = bridge.plan();
        q.note(plan.toString());
        QaServerContext.check(!plan.isDock() && plan.count() == spans, "not a bridge of " + spans + " spans");
        try (GielinorChunks land = GielinorChunks.finished(q, spot(bridge, (plan.near() + plan.far()) / 2), around)) {
            untilLoaded(q, bridge);
            q.server(() -> looksRight(q, GielinorMap.level(q), bridge));
        }
        return bridge;
    }

    private static Map<String, Integer> looksRight(QaServerContext q, ServerLevel level, LumbridgeBridge bridge) throws ReflectiveOperationException {
        LumbridgeBridgePlan plan = bridge.plan();
        boolean isLong = plan.count() > 2;
        boolean hasLanding = plan.far() - plan.near() >= 27;
        stands(q, level, bridge);
        isOpenBelow(level, plan);
        int house = plan.near() + (plan.far() - plan.near()) / 2;
        int nook = plan.near() + plan.span() + 1;
        Map<String, BlockPos> places = new LinkedHashMap<>();
        places.put("the bench in the house", at(house, 2, MID + 3));
        places.put("the lookout to the castle", at(house, 2, MID - 4));
        places.put("the other bank", at(plan.far() + 9, 0, MID));
        places.put("the end of the far path", at(plan.far() + 28, plan.goal(), MID + 5));
        if (isLong) {
            places.put("the place to fish", at(nook, 1, MID + 5));
            holds(q, level, bridge, null);
        }
        if (hasLanding) {
            places.put("the landing", at(plan.near() + 1, BOARDS, MID + 12));
        }
        walks(level, bridge, places);
        keepsMonstersAway(level, bridge, List.of(at(-29, 1, 2), at(house, 3, MID), at(plan.far() + 9, 1, MID)));
        Map<String, Integer> found = entities(level, bridge);
        Map<String, Integer> wanted = new TreeMap<>();
        if (isLong) {
            wanted.put("minecraft:cod", 1);
        }
        if (hasLanding) {
            wanted.put("spruce", 1);
            wanted.put("dark_oak", 1);
        }
        QaServerContext.equal(found, wanted, "fish and boats");
        return found;
    }

    // ---- Whether it stands ----

    static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    private static BlockPos in(LumbridgeBridgePlan plan, BlockPos place) {
        return plan.at(place.getX(), place.getY(), place.getZ());
    }

    static GielinorMap.Spot spot(LumbridgeBridge bridge, int x) {
        BlockPos middle = bridge.plan().at(x, 0, MID);
        return new GielinorMap.Spot(middle.getX(), middle.getZ());
    }

    /** Nothing hangs in the air or in the water, no tree and no cave is in the way, and all cloth has its pattern. */
    private static void stands(QaServerContext q, ServerLevel level, LumbridgeBridge bridge) {
        List<String> flaws = new ArrayList<>();
        Set<BlockPos> built = new HashSet<>();
        int cloths = 0;
        for (BoundingBox box : bridge.boxes()) {
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || state.is(Blocks.LILY_PAD) || state.getCollisionShape(level, pos).isEmpty() && !isHung(state)) {
                    continue;
                }
                built.add(pos.immutable());
                if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) && !state.is(Blocks.SPRUCE_LOG) && !state.is(Blocks.STRIPPED_SPRUCE_LOG)
                        && !state.is(Blocks.STRIPPED_DARK_OAK_LOG)) {
                    flaws.add(QaServerContext.id(state) + " at " + pos.toShortString());
                }
                if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
                    cloths++;
                    QaServerContext.equal(QaServerCompat.patterns(banner), state.is(Blocks.WHITE_BANNER) ? BLUE_ON_WHITE : GOLD_ON_BLUE, "the cloth at " + pos.toShortString());
                }
            }
            for (BlockPos column : BlockPos.betweenClosed(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ())) {
                goesDown(level, bridge.plan(), column.getX(), column.getZ(), flaws);
            }
        }
        loose(built, bridge.plan().anchor().getY() - 1).stream().limit(5).forEach(pos -> flaws.add("nothing holds " + QaServerContext.id(level.getBlockState(pos)) + " at "
                + local(bridge.plan(), pos)));
        q.note(built.size() + " blocks and " + cloths + " banners");
        QaServerContext.check(flaws.isEmpty(), flaws.size() + " flaws: " + flaws.stream().limit(8).toList());
        QaServerContext.check(cloths >= 4, "only " + cloths + " banners");
    }

    private static String local(LumbridgeBridgePlan plan, BlockPos pos) {
        BlockPos from = pos.subtract(plan.anchor());
        Direction along = plan.river().getClockWise();
        return at(from.getX() * plan.river().getStepX() + from.getZ() * plan.river().getStepZ(), from.getY(),
                from.getX() * along.getStepX() + from.getZ() * along.getStepZ()).toShortString();
    }

    private static boolean isHung(BlockState state) {
        return state.is(BlockTags.BANNERS);
    }

    /** What piles, piers and walls are made of below the water. No bed of a river is. */
    private static boolean isOfPiers(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE)
                || state.is(Blocks.STONE_BRICKS) || state.is(Blocks.MOSSY_STONE_BRICKS);
    }

    /** What is in the river goes down to its bed, and no cave is below. */
    private static void goesDown(ServerLevel level, LumbridgeBridgePlan plan, int x, int z, List<String> flaws) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, plan.anchor().getY() + WATER, z);
        BlockState top = level.getBlockState(pos);
        BlockState below = top;
        for (int i = 0; i < DEEPEST && isOfPiers(below); i++) {
            below = level.getBlockState(pos.move(Direction.DOWN));
        }
        if (isOfPiers(top) && (isOfPiers(below) || !GroundBlocks.isEarth(below))) {
            flaws.add(QaServerContext.id(top) + " stands on " + QaServerContext.id(below) + " at " + local(plan, pos));
            return;
        }
        for (int y = CAVES; y < plan.anchor().getY() + WATER; y++) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (state.isAir() || state.getFluidState().is(FluidTags.LAVA)) {
                flaws.add("a cave at " + local(plan, pos));
                return;
            }
        }
    }

    /** The blocks that are not joined to the ground by their sides. Only the steps of a roof or a strut may meet at their edges. */
    private static Set<BlockPos> loose(Set<BlockPos> built, int ground) {
        Set<BlockPos> left = new HashSet<>(built);
        Queue<BlockPos> next = new ArrayDeque<>();
        built.stream().filter(pos -> pos.getY() < ground + WATER - 1).forEach(next::add);
        left.removeAll(next);
        for (int i = 0; i < 1_000_000 && !next.isEmpty(); i++) {
            BlockPos from = next.remove();
            for (Direction side : Direction.values()) {
                BlockPos to = from.relative(side);
                if (left.remove(to)) {
                    next.add(to);
                }
            }
        }
        return left;
    }

    // ---- Whether it can be used ----

    /** The river goes on below each span, and a boat fits through. */
    private static void isOpenBelow(ServerLevel level, LumbridgeBridgePlan plan) {
        for (int i = 0; i < plan.count(); i++) {
            int middle = plan.near() + i * (plan.span() + PIER) + plan.span() / 2;
            int bank = 0;
            for (int z = MID - WIDTH; z <= MID + WIDTH; z++) {
                // Where the river runs at a slant, its bank may reach below a corner of the first or the last span.
                if ((i == 0 || i == plan.count() - 1) && GroundBlocks.isEarth(level.getBlockState(plan.at(middle, WATER, z)))) {
                    bank++;
                    continue;
                }
                isFree(level, plan, middle, z);
            }
            QaServerContext.check(bank <= WIDTH, "the span " + i + " is over land");
        }
    }

    private static void isFree(ServerLevel level, LumbridgeBridgePlan plan, int x, int z) {
        QaServerContext.check(level.getFluidState(plan.at(x, WATER, z)).is(FluidTags.WATER), "no water below the bridge at " + x + ", " + z);
        for (int up = 1; up <= CLEARANCE; up++) {
            BlockState state = level.getBlockState(plan.at(x, WATER + up, z));
            QaServerContext.check(state.isAir() || state.is(Blocks.LILY_PAD), QaServerContext.id(state) + " in the way of a boat at " + x + ", " + z);
        }
    }

    /** From the castle's gate one gets there without a jump, and back. */
    private static void walks(ServerLevel level, LumbridgeBridge bridge, Map<String, BlockPos> places) {
        LumbridgeBridgePlan plan = bridge.plan();
        Set<Vec3> seen = new HashSet<>();
        Queue<Vec3> next = new ArrayDeque<>(List.of(new Vec3(-25, 1, 0)));
        for (int i = 0; i < PLACES && !next.isEmpty(); i++) {
            Vec3 from = next.remove();
            for (int[] step : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                BlockPos to = plan.at((int) from.x + step[0], 0, (int) from.z + step[1]);
                if (!bridge.covers(to.getX(), to.getZ())) {
                    continue;
                }
                for (double height : heights(level, to, plan.anchor().getY())) {
                    Vec3 place = new Vec3(from.x + step[0], height, from.z + step[1]);
                    if (Math.abs(height - from.y) <= 0.6 && seen.add(place)) {
                        next.add(place);
                    }
                }
            }
        }
        Set<BlockPos> reached = new HashSet<>();
        seen.forEach(place -> reached.add(at((int) place.x, 0, (int) place.z)));
        places.forEach((name, place) -> QaServerContext.check(reached.contains(at(place.getX(), 0, place.getZ())), "no way from the gate to " + name + " at " + place.toShortString()));
    }

    /** Where one can stand in a column, from the ground of the castle. A stair has two such heights. */
    private static List<Double> heights(ServerLevel level, BlockPos column, int ground) {
        List<Double> heights = new ArrayList<>();
        for (int y = WATER; y <= HIGHEST; y++) {
            BlockPos pos = column.atY(ground + y);
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty() || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    || !level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty()) {
                continue;
            }
            if (state.getBlock() instanceof StairBlock && state.getValue(BlockStateProperties.HALF) == Half.BOTTOM) {
                heights.add(y + 0.5);
            }
            heights.add(y + shape.max(Direction.Axis.Y));
        }
        return heights;
    }

    /** Three rods in the barrel with the catch, and nothing in any other. */
    private static void holds(QaServerContext q, ServerLevel level, LumbridgeBridge bridge, BlockPos known) throws ReflectiveOperationException {
        List<BlockPos> full = new ArrayList<>();
        for (BoundingBox box : bridge.boxes()) {
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel && !QaServerCompat.lootTable(barrel).isEmpty()) {
                    QaServerContext.equal(QaServerCompat.lootTable(barrel), "wildycraft:chests/lumbridge_fishing", "what is in the barrel at " + pos.toShortString());
                    full.add(pos.immutable());
                }
            }
        }
        QaServerContext.equal(full.size(), 1, "barrels with something in them");
        QaServerContext.check(known == null || full.get(0).equals(in(bridge.plan(), known)), "the rods are at " + local(bridge.plan(), full.get(0)));
        QaServerContext.check(!frames(level, new AABB(full.get(0).above())).isEmpty(), "no fish on the barrel with the rods");
        List<String> stacks = new ArrayList<>();
        BarrelBlockEntity barrel = (BarrelBlockEntity) level.getBlockEntity(full.get(0));
        for (int i = 0; i < barrel.getContainerSize(); i++) {
            // Looking into it fills it.
            if (!barrel.getItem(i).isEmpty()) {
                stacks.add(QaServerContext.describe(barrel.getItem(i)));
            }
        }
        q.note("in the barrel: " + stacks);
        QaServerContext.equal(stacks.stream().filter(stack -> stack.startsWith("1x minecraft:fishing_rod")).count(), 3L, "fishing rods");
        QaServerContext.equal(stacks.size(), 3, "things in the barrel");
    }

    /** Boats and frames that were stored come a moment after the blocks of their chunk. */
    static void untilLoaded(QaServerContext q, LumbridgeBridge bridge) {
        q.waitServer("the boats and frames of " + bridge.plan(), 200, () -> {
            ServerLevel level = GielinorMap.level(q);
            return bridge.boxes().stream().flatMap(box -> BlockPos.betweenClosedStream(box.minX() >> 4, 0, box.minZ() >> 4, box.maxX() >> 4, 0, box.maxZ() >> 4))
                    .allMatch(chunk -> level.areEntitiesLoaded(QaServerCompat.chunk(chunk.getX(), chunk.getZ())));
        });
    }

    private static List<ItemFrame> frames(ServerLevel level, AABB box) {
        return level.getEntitiesOfClass(ItemFrame.class, box);
    }

    /** What a skeleton that burned or a chicken leaves behind. A block or a plant that came loose is not. */
    private static boolean isOfMobs(Entity entity) {
        return entity instanceof Projectile || entity instanceof ExperienceOrb || entity instanceof ItemEntity item && !(item.getItem().getItem() instanceof BlockItem);
    }

    static List<Entity> all(ServerLevel level, LumbridgeBridge bridge) {
        Set<Entity> all = new LinkedHashSet<>();
        for (BoundingBox box : bridge.boxes()) {
            all.addAll(level.getEntities((Entity) null, AABB.of(box), entity -> !(entity instanceof Player) && entity.getType().getCategory() == MobCategory.MISC
                    && !isOfMobs(entity)));
        }
        return List.copyOf(all);
    }

    /** All that lies about: fish by their item, and boats by their wood. Nothing else that is neither a block nor alive. */
    static Map<String, Integer> entities(ServerLevel level, LumbridgeBridge bridge) {
        Map<String, Integer> found = new TreeMap<>();
        for (Entity entity : all(level, bridge)) {
            if (entity instanceof ItemFrame frame) {
                QaServerContext.check(frame.getDirection() == Direction.UP && frame.survives(), "a frame at " + frame.blockPosition().toShortString() + " does not lie on anything");
                int turn = Math.floorMod(frame.getRotation() - 2 * LumbridgeCastleStructure.rotation(bridge.plan().river()).ordinal(), 8);
                QaServerContext.check(turn == FISH || turn == 0 && bridge.plan().isDock(), "a fish is turned by " + turn + " eighths at " + frame.blockPosition().toShortString());
                QaServerContext.check(!frame.isSilent(), "a frame at " + frame.blockPosition().toShortString() + " makes no sound");
                found.merge(QaServerContext.id(frame.getItem()), 1, Integer::sum);
            } else {
                String wood = QaServerCompat.boatWood(entity);
                QaServerContext.check(!wood.isEmpty(), "what is " + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()) + " at " + entity.blockPosition().toShortString());
                QaServerContext.check(level.getFluidState(BlockPos.containing(entity.getX(), entity.getY() - 0.1, entity.getZ())).is(FluidTags.WATER)
                        || level.getFluidState(entity.blockPosition()).is(FluidTags.WATER), "a boat at " + entity.position() + " is not in the water");
                found.merge(wood, 1, Integer::sum);
            }
        }
        return found;
    }

    private static void keepsMonstersAway(ServerLevel level, LumbridgeBridge bridge, List<BlockPos> places) {
        for (BlockPos place : places) {
            BlockPos pos = in(bridge.plan(), place);
            QaServerContext.check(level.getChunkSource().getGenerator().getMobsAt(level.getBiome(pos), level.structureManager(), MobCategory.MONSTER, pos).isEmpty(),
                    "monsters may appear at " + place.toShortString());
        }
    }
}
