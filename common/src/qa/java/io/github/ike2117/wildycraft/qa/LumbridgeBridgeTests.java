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
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.GameType;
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

/** The bridge and the dock beside Lumbridge Castle in finished chunks: that they stand, can be walked, hold what they should and look right. */
final class LumbridgeBridgeTests {
    private static final int VIEW = 10;
    private static final int MID = LumbridgeBridge.MID;
    private static final int WATER = LumbridgeBridge.WATER;
    private static final int BOARDS = LumbridgeBridge.BOARDS;
    /** Rivers of 56 to 59 blocks to the north, of 21 to the south, of 28 to the east, and one to the west that is too wide. */
    private static final long USUAL = 2;
    private static final long NARROW = 4;
    private static final long SHORT = 5;
    private static final long WIDE = 3;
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
    private static final int HITS = 60;
    private static final List<String> GOLD_ON_BLUE = List.of("rhombus/white", "border/yellow");
    private static final List<String> BLUE_ON_WHITE = List.of("rhombus/blue", "border/blue");

    private LumbridgeBridgeTests() {
    }

    // ---- The tests ----

    /** The usual test world has a wide river. */
    static void dock(QaContext q) {
        LumbridgeBridge dock = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
        q.note(dock.plan().toString());
        QaContext.check(dock.plan().isDock(), "no dock at a river of 111 blocks");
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
                QaContext.equal(entities(level, dock), new TreeMap<>(Map.of("minecraft:cod", 1, "minecraft:salmon", 2, "spruce", 2, "oak", 1)), "fish and boats");
            });
        }
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            prepare(q);
            dockPictures(q, visit, dock, "lumbridge_dock-", q.pictures());
        }
    }

    /** Another world has a river that a whole bridge fits over. */
    static void bridge(QaContext q) throws Exception {
        QaSuite.inOtherWorld(q, USUAL, () -> {
            LumbridgeBridge bridge = checked(q, 4, 88);
            try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
                prepare(q);
                bridgePictures(q, visit, bridge, "lumbridge_bridge-");
            }
        });
    }

    /** Only for the pictures: the same bridge from everywhere else. */
    static void lookAtBridge(QaContext q) throws Exception {
        QaSuite.inOtherWorld(q, USUAL, () -> {
            LumbridgeBridge bridge = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
            try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
                prepare(q);
                morePictures(q, visit, bridge, "look-lumbridge_bridge_");
            }
        });
    }

    /** The same bridge is still there after its world was closed, nothing is there twice, and all that lies about can be taken. */
    static void stays(QaContext q) throws Exception {
        QaSuite.inOtherWorld(q, USUAL, () -> {
            LumbridgeBridge bridge = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
            int middle = (bridge.plan().near() + bridge.plan().far()) / 2;
            Map<String, Integer> before;
            try (GielinorChunks land = GielinorChunks.finished(q, spot(bridge, middle), 88)) {
                untilLoaded(q, bridge);
                before = q.server(() -> entities(GielinorMap.level(q), bridge));
            }
            QaSuite.reopenWorld(q);
            LumbridgeBridge again = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
            QaContext.equal(again.plan(), bridge.plan(), "the bridge after the world was opened again");
            try (GielinorVisit visit = new GielinorVisit(q, 6)) {
                q.gameMode(GameType.SPECTATOR);
                look(visit, again, new Vec3(again.plan().near() + 18, 20, MID), new Vec3(again.plan().near() + 19, 0, MID));
                untilLoaded(q, again);
                QaContext.equal(q.server(() -> entities(GielinorMap.level(q), again)), before, "fish and boats after the world was opened again");
                q.server(() -> canBeTaken(q, GielinorMap.level(q), again));
            }
        });
    }

    /** One of the shortest, in a world with the river to the south. */
    static void shortBridge(QaContext q) throws Exception {
        shortBridge(q, NARROW, Direction.SOUTH);
    }

    /** A little longer, so that it has a landing, and with the river to the east. */
    static void eastBridge(QaContext q) throws Exception {
        shortBridge(q, SHORT, Direction.EAST);
    }

    private static void shortBridge(QaContext q, long seed, Direction river) throws Exception {
        QaSuite.inOtherWorld(q, seed, () -> {
            LumbridgeBridge bridge = checked(q, 2, 72);
            LumbridgeBridgePlan plan = bridge.plan();
            QaContext.equal(plan.river(), river, "where the river is");
            if (!q.pictures()) {
                return;
            }
            String name = "lumbridge_bridge_" + river.getName() + "-";
            try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
                prepare(q);
                shot(q, visit, bridge, name + "river", new Vec3(plan.near() + 16, 6.5, MID + 28), new Vec3(plan.near() + 8, 1, MID));
                shot(q, visit, bridge, name + "waterline", new Vec3(plan.near() + 15, WATER + 2.2, MID + 13), new Vec3(plan.near() + 7, 0, MID));
                shot(q, visit, bridge, name + "far_bank", new Vec3(plan.far() + 28, 9, MID + 16), new Vec3(plan.near() + 8, 0, MID - 4));
            }
        });
    }

    /** The bridge of the open world, after all that can be checked without a look at it. */
    private static LumbridgeBridge checked(QaContext q, int spans, int around) {
        LumbridgeBridge bridge = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
        LumbridgeBridgePlan plan = bridge.plan();
        q.note(plan.toString());
        QaContext.check(!plan.isDock() && plan.count() == spans, "not a bridge of " + spans + " spans");
        try (GielinorChunks land = GielinorChunks.finished(q, spot(bridge, (plan.near() + plan.far()) / 2), around)) {
            untilLoaded(q, bridge);
            q.server(() -> looksRight(q, GielinorMap.level(q), bridge));
        }
        return bridge;
    }

    /** Only for the pictures: a dock with the river to the west. */
    static void otherDock(QaContext q) throws Exception {
        QaSuite.inOtherWorld(q, WIDE, () -> {
            LumbridgeBridge dock = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
            q.note(dock.plan().toString());
            try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
                prepare(q);
                dockPictures(q, visit, dock, "look-lumbridge_dock_west_", true);
            }
        });
    }

    private static Map<String, Integer> looksRight(QaContext q, ServerLevel level, LumbridgeBridge bridge) throws ReflectiveOperationException {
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
        QaContext.equal(found, wanted, "fish and boats");
        return found;
    }

    // ---- Whether it stands ----

    private static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    private static BlockPos in(LumbridgeBridgePlan plan, BlockPos place) {
        return plan.at(place.getX(), place.getY(), place.getZ());
    }

    private static GielinorMap.Spot spot(LumbridgeBridge bridge, int x) {
        BlockPos middle = bridge.plan().at(x, 0, MID);
        return new GielinorMap.Spot(middle.getX(), middle.getZ());
    }

    /** Nothing hangs in the air or in the water, no tree and no cave is in the way, and all cloth has its pattern. */
    private static void stands(QaContext q, ServerLevel level, LumbridgeBridge bridge) {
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
                    flaws.add(QaContext.id(state) + " at " + pos.toShortString());
                }
                if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
                    cloths++;
                    QaContext.equal(QaCompat.patterns(banner), state.is(Blocks.WHITE_BANNER) ? BLUE_ON_WHITE : GOLD_ON_BLUE, "the cloth at " + pos.toShortString());
                }
            }
            for (BlockPos column : BlockPos.betweenClosed(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ())) {
                goesDown(level, bridge.plan(), column.getX(), column.getZ(), flaws);
            }
        }
        loose(built, bridge.plan().anchor().getY() - 1).stream().limit(5).forEach(pos -> flaws.add("nothing holds " + QaContext.id(level.getBlockState(pos)) + " at "
                + local(bridge.plan(), pos)));
        q.note(built.size() + " blocks and " + cloths + " banners");
        QaContext.check(flaws.isEmpty(), flaws.size() + " flaws: " + flaws.stream().limit(8).toList());
        QaContext.check(cloths >= 4, "only " + cloths + " banners");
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
        return state.is(BlockTags.LOGS) || state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE) || state.is(Blocks.MOSSY_STONE_BRICKS);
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
            flaws.add(QaContext.id(top) + " stands on " + QaContext.id(below) + " at " + local(plan, pos));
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
            QaContext.check(bank <= WIDTH, "the span " + i + " is over land");
        }
    }

    private static void isFree(ServerLevel level, LumbridgeBridgePlan plan, int x, int z) {
        QaContext.check(level.getFluidState(plan.at(x, WATER, z)).is(FluidTags.WATER), "no water below the bridge at " + x + ", " + z);
        for (int up = 1; up <= CLEARANCE; up++) {
            BlockState state = level.getBlockState(plan.at(x, WATER + up, z));
            QaContext.check(state.isAir() || state.is(Blocks.LILY_PAD), QaContext.id(state) + " in the way of a boat at " + x + ", " + z);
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
        places.forEach((name, place) -> QaContext.check(reached.contains(at(place.getX(), 0, place.getZ())), "no way from the gate to " + name + " at " + place.toShortString()));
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
    private static void holds(QaContext q, ServerLevel level, LumbridgeBridge bridge, BlockPos known) throws ReflectiveOperationException {
        List<BlockPos> full = new ArrayList<>();
        for (BoundingBox box : bridge.boxes()) {
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel && !QaCompat.lootTable(barrel).isEmpty()) {
                    QaContext.equal(QaCompat.lootTable(barrel), "wildycraft:chests/lumbridge_fishing", "what is in the barrel at " + pos.toShortString());
                    full.add(pos.immutable());
                }
            }
        }
        QaContext.equal(full.size(), 1, "barrels with something in them");
        QaContext.check(known == null || full.get(0).equals(in(bridge.plan(), known)), "the rods are at " + local(bridge.plan(), full.get(0)));
        QaContext.check(!frames(level, new AABB(full.get(0).above())).isEmpty(), "no fish on the barrel with the rods");
        List<String> stacks = new ArrayList<>();
        BarrelBlockEntity barrel = (BarrelBlockEntity) level.getBlockEntity(full.get(0));
        for (int i = 0; i < barrel.getContainerSize(); i++) {
            // Looking into it fills it.
            if (!barrel.getItem(i).isEmpty()) {
                stacks.add(QaContext.describe(barrel.getItem(i)));
            }
        }
        q.note("in the barrel: " + stacks);
        QaContext.equal(stacks.stream().filter(stack -> stack.startsWith("1x minecraft:fishing_rod")).count(), 3L, "fishing rods");
        QaContext.equal(stacks.size(), 3, "things in the barrel");
    }

    /** Boats and frames that were stored come a moment after the blocks of their chunk. */
    private static void untilLoaded(QaContext q, LumbridgeBridge bridge) {
        q.waitServer("the boats and frames of " + bridge.plan(), 200, () -> {
            ServerLevel level = GielinorMap.level(q);
            return bridge.boxes().stream().flatMap(box -> BlockPos.betweenClosedStream(box.minX() >> 4, 0, box.minZ() >> 4, box.maxX() >> 4, 0, box.maxZ() >> 4))
                    .allMatch(chunk -> level.areEntitiesLoaded(QaCompat.chunk(chunk.getX(), chunk.getZ())));
        });
    }

    private static List<ItemFrame> frames(ServerLevel level, AABB box) {
        return level.getEntitiesOfClass(ItemFrame.class, box);
    }

    /** What a skeleton that burned or a chicken leaves behind. A block or a plant that came loose is not. */
    private static boolean isOfMobs(Entity entity) {
        return entity instanceof Projectile || entity instanceof ExperienceOrb || entity instanceof ItemEntity item && !(item.getItem().getItem() instanceof BlockItem);
    }

    private static List<Entity> all(ServerLevel level, LumbridgeBridge bridge) {
        Set<Entity> all = new LinkedHashSet<>();
        for (BoundingBox box : bridge.boxes()) {
            all.addAll(level.getEntities((Entity) null, AABB.of(box), entity -> !(entity instanceof Player) && entity.getType().getCategory() == MobCategory.MISC
                    && !isOfMobs(entity)));
        }
        return List.copyOf(all);
    }

    /** All that lies about: fish by their item, and boats by their wood. Nothing else that is neither a block nor alive. */
    private static Map<String, Integer> entities(ServerLevel level, LumbridgeBridge bridge) {
        Map<String, Integer> found = new TreeMap<>();
        for (Entity entity : all(level, bridge)) {
            if (entity instanceof ItemFrame frame) {
                QaContext.check(frame.getDirection() == Direction.UP && frame.survives(), "a frame at " + frame.blockPosition().toShortString() + " does not lie on anything");
                int turn = Math.floorMod(frame.getRotation() - 2 * LumbridgeCastleStructure.rotation(bridge.plan().river()).ordinal(), 8);
                QaContext.check(turn == FISH || turn == 0 && bridge.plan().isDock(), "a fish is turned by " + turn + " eighths at " + frame.blockPosition().toShortString());
                QaContext.check(!frame.isSilent(), "a frame at " + frame.blockPosition().toShortString() + " makes no sound");
                found.merge(QaContext.id(frame.getItem()), 1, Integer::sum);
            } else {
                String wood = QaCompat.boatWood(entity);
                QaContext.check(!wood.isEmpty(), "what is " + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()) + " at " + entity.blockPosition().toShortString());
                QaContext.check(level.getFluidState(BlockPos.containing(entity.getX(), entity.getY() - 0.1, entity.getZ())).is(FluidTags.WATER)
                        || level.getFluidState(entity.blockPosition()).is(FluidTags.WATER), "a boat at " + entity.position() + " is not in the water");
                found.merge(wood, 1, Integer::sum);
            }
        }
        return found;
    }

    /** With bare hands: each gives itself, and the fish as well. */
    private static void canBeTaken(QaContext q, ServerLevel level, LumbridgeBridge bridge) {
        ServerPlayer player = q.player();
        player.setGameMode(GameType.SURVIVAL);
        List<String> drops = new ArrayList<>();
        for (Entity each : all(level, bridge)) {
            AABB around = each.getBoundingBox().inflate(2);
            for (int i = 0; i < HITS && !each.isRemoved(); i++) {
                player.attack(each);
            }
            QaContext.check(each.isRemoved(), each + " is still there");
            for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, around)) {
                drops.add(QaContext.id(drop.getItem()));
                drop.discard();
            }
        }
        player.setGameMode(GameType.SPECTATOR);
        QaContext.equal(drops.stream().sorted().toList(), List.of("minecraft:cod", "minecraft:dark_oak_boat", "minecraft:item_frame", "minecraft:spruce_boat"), "what they give");
    }

    private static void keepsMonstersAway(ServerLevel level, LumbridgeBridge bridge, List<BlockPos> places) {
        for (BlockPos place : places) {
            BlockPos pos = in(bridge.plan(), place);
            QaContext.check(level.getChunkSource().getGenerator().getMobsAt(level.getBiome(pos), level.structureManager(), MobCategory.MONSTER, pos).isEmpty(),
                    "monsters may appear at " + place.toShortString());
        }
    }

    // ---- Pictures ----

    private static void prepare(QaContext q) {
        q.gameMode(GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        q.cmd("time set 4000");
    }

    private static void bridgePictures(QaContext q, GielinorVisit visit, LumbridgeBridge bridge, String name) {
        LumbridgeBridgePlan plan = bridge.plan();
        int n = plan.near();
        int f = plan.far();
        int c = n + (f - n) / 2;
        shot(q, visit, bridge, name + "river", new Vec3(n + 0.62 * (f - n), 8.5, MID + 34), new Vec3(n + 0.36 * (f - n), 1.5, 18));
        shot(q, visit, bridge, name + "house", new Vec3(c - 8.5, 6.6, MID + 10.5), new Vec3(c + 0.5, 4.9, MID + 0.5));
    }

    private static void morePictures(QaContext q, GielinorVisit visit, LumbridgeBridge bridge, String name) {
        LumbridgeBridgePlan plan = bridge.plan();
        int n = plan.near();
        int f = plan.far();
        int c = n + (f - n) / 2;
        int p = n + plan.span() + 1;
        shot(q, visit, bridge, name + "approach", new Vec3(n - 17, 3.4, MID + 3.4), new Vec3(n + 12, 1.9, MID - 0.6));
        shot(q, visit, bridge, name + "gate", new Vec3(-36, 9, 31), new Vec3(4, 1, 21));
        shot(q, visit, bridge, name + "across", new Vec3(n + 7.5, 3.12, MID - 1.3), new Vec3(n + 17.5, 2.8, MID + 1.7));
        shot(q, visit, bridge, name + "inside", new Vec3(c + 3.2, 4.75, MID + 2.2), new Vec3(c - 3.2, 4.5, MID - 4.5));
        shot(q, visit, bridge, name + "fishing", new Vec3(p + 2.6, 4.2, MID + 1.2), new Vec3(p + 0.6, 2.2, MID + 6.4));
        shot(q, visit, bridge, name + "fishing_side", new Vec3(p - 7.6, 0.4, MID + 12.2), new Vec3(p + 0.4, 0.3, MID + 6));
        shot(q, visit, bridge, name + "landing", new Vec3(n + 11, 0.5, MID + 22), new Vec3(n - 1, -3.4, MID + 7));
        shot(q, visit, bridge, name + "waterline", new Vec3(c + 17, WATER + 2.2, MID + 17), new Vec3(c - 4, 1.2, MID));
        shot(q, visit, bridge, name + "castle_side", new Vec3(c + 12, WATER + 5, MID - 20), new Vec3(c - 2, 1.5, MID));
        shot(q, visit, bridge, name + "far_bank", new Vec3(f + 30, 11, MID + 18), new Vec3(f - 4, 0, MID - 1));
        shot(q, visit, bridge, name + "above", new Vec3(c + 6, 62, MID + 0.5), new Vec3(c + 6.5, 0, MID));
    }

    private static void dockPictures(QaContext q, GielinorVisit visit, LumbridgeBridge dock, String name, boolean isAll) {
        int n = dock.plan().near();
        int e = dock.plan().far();
        double y = BOARDS + 1;
        shot(q, visit, dock, name + "river", new Vec3(n + 38, 5.5, MID + 27), new Vec3(n + 9, 0.5, MID - 5));
        if (!isAll) {
            return;
        }
        shot(q, visit, dock, name + "approach", new Vec3(n - 6.2, 2.62, MID + 0.9), new Vec3(n + 12, -5.2, MID + 0.7));
        shot(q, visit, dock, name + "quay", new Vec3(n + 17, 0.8, MID + 14), new Vec3(n + 2, -3.6, MID - 1));
        shot(q, visit, dock, name + "stall", new Vec3(n + 3.7, y + 2.6, MID + 2.4), new Vec3(n + 3.5, y + 1.6, MID + 5.5));
        shot(q, visit, dock, name + "fishing", new Vec3(e - 0.6, y + 2.6, MID - 1.6), new Vec3(e - 3.4, y + 0.6, MID - 4.6));
        shot(q, visit, dock, name + "end", new Vec3(e + 10, WATER + 2.2, MID - 9), new Vec3(e - 3, y + 1.5, MID));
        shot(q, visit, dock, name + "waterline", new Vec3(n + 21.5, WATER + 1.8, MID + 17), new Vec3(n + 9, y, MID + 3));
        shot(q, visit, dock, name + "castle_side", new Vec3(n + 22, -1, MID - 18), new Vec3(n + 6, y + 1, MID - 4));
        shot(q, visit, dock, name + "above", new Vec3(n + 8, 46, MID + 0.5), new Vec3(n + 8.5, 0, MID));
    }

    private static void shot(QaContext q, GielinorVisit visit, LumbridgeBridge bridge, String name, Vec3 eye, Vec3 target) {
        look(visit, bridge, eye, target);
        q.ticks(20);
        q.screenshot(name + ".png");
    }

    /** Looks from the eyes of someone at one point to another. */
    private static void look(GielinorVisit visit, LumbridgeBridge bridge, Vec3 eye, Vec3 target) {
        Vec3 from = bridge.point(eye);
        Vec3 way = bridge.point(target).subtract(from);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        double pitch = -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        visit.go(from.x, from.y - 1.62, from.z, (float) yaw, (float) pitch);
    }
}
