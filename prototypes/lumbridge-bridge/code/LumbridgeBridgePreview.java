package io.github.ike2117.wildycraft.qa;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.client.CameraType;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * Prototype only, 26.1.2 only: measures the Lum beside the generated castle for generate.py, and photographs the bridges that it wrote.
 * All positions are in the castle's frame, see {@link LumbridgeCastle}: x over the river, z along it.
 */
final class LumbridgeBridgePreview {
    private static final int VIEW = 14;
    private static final int WEST = -60;
    private static final int EAST = 150;
    private static final int SIDE = 70;
    private static final int TALL = 40;
    private static final int LEAFY = 6;
    private static final int MOST = 80_000;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** For the widths of the river. */
    private static final long RANDOM = 20_261_229L;
    private static final int WORLDS = 400;
    private static final int ROW = 26;
    private static final int FAR = 400;
    private static final String PROPS = "execute in wildycraft:gielinor run ";

    /** Something that is no block: a boat, or what lies about. The id and data are as in the summon command. */
    private record Prop(Vec3 at, float yaw, String id, String data) {
    }

    /** An item frame, in the castle's frame. */
    private record Frame(BlockPos at, Direction facing, int turn, String item) {
    }

    private record Shot(String name, Vec3 eye, Vec3 target, int fov) {
    }

    /** What generate.py wrote. */
    private static final class Plan {
        final Map<BlockPos, String> blocks = new LinkedHashMap<>();
        final List<int[]> ground = new ArrayList<>();
        final List<int[]> clear = new ArrayList<>();
        final List<Shot> shots = new ArrayList<>();
        final List<Prop> props = new ArrayList<>();
        final List<Frame> frames = new ArrayList<>();
    }

    private LumbridgeBridgePreview() {
    }

    static void scout(QaContext q) throws IOException {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            LumbridgeCastle castle = arrive(q, visit);
            q.note("bridge scout " + castle.site());
            List<String> lines = q.server(() -> survey(GielinorMap.level(q), castle));
            Files.write(Path.of(System.getenv("LUMBRIDGE_BRIDGE_DIR"), "land.txt"), lines);
        }
    }

    static void a(QaContext q) throws IOException {
        shoot(q, "a");
    }

    static void b(QaContext q) throws IOException {
        shoot(q, "b");
    }

    static void c(QaContext q) throws IOException {
        shoot(q, "c");
    }

    static void d(QaContext q) throws IOException {
        shoot(q, "d");
    }

    static void dock(QaContext q) throws IOException {
        shoot(q, "dock");
    }

    static void rack(QaContext q) throws IOException {
        shoot(q, "rack");
    }

    static void pole(QaContext q) throws IOException {
        shoot(q, "pole");
    }

    static void angler(QaContext q) throws IOException {
        shoot(q, "angler");
    }

    // ---- The river of many worlds ----

    /**
     * How wide the Lum is where a bridge would stand, in many worlds, without any chunks. One line for each: seed, the first and the last x of the
     * water in the bridge's rows, and the last is "none" if there is no bank up to FAR. It asks the terrain itself, as the castle's placement does.
     */
    static void widths(QaContext q) throws IOException {
        List<Long> seeds = LongStream.concat(LongStream.of(1, 2, 3, 4, 5, 42), new Random(RANDOM).longs(WORLDS)).boxed().toList();
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        List<String> lines = new ArrayList<>();
        QaWork.inOrder(q, seeds, seed -> seed + " " + width(level, worlds.apply(seed)), lines::add);
        Files.write(Path.of(System.getenv("LUMBRIDGE_BRIDGE_DIR"), "widths.txt"), lines);
    }

    private static String width(ServerLevel level, RandomState state) {
        LumbridgeSite site = Objects.requireNonNull(LumbridgeSite.of(state.sampler()), "no ground for the castle");
        // As in LumbridgeCastleStructure.shift: how much closer to the river the castle is than the middle of its ground.
        int shift = Mth.clamp(Math.max(shore(level, state, site, -15, 15), shore(level, state, site, -15, -9)) + 1 - 22, 12, 22);
        int first = Integer.MAX_VALUE;
        int last = 0;
        for (int row = ROW - 3; row <= ROW + 3; row++) {
            int x = 16;
            while (x < FAR && !isWet(level, state, site, x + shift, row)) {
                x++;
            }
            first = Math.min(first, x);
            while (x < FAR && isWet(level, state, site, x + shift, row)) {
                x++;
            }
            last = Math.max(last, x - 1);
        }
        return first + " " + (last >= FAR - 1 ? "none" : last);
    }

    private static int shore(ServerLevel level, RandomState state, LumbridgeSite site, int from, int to) {
        int[] shores = new int[(to - from) / 3 + 1];
        for (int i = 0; i < shores.length; i++) {
            int out = LumbridgeSite.HALF;
            while (out < LumbridgeSite.HALF + 24 && !isWet(level, state, site, out, from + i * 3)) {
                out++;
            }
            shores[i] = out;
        }
        Arrays.sort(shores);
        return shores[shores.length / 2];
    }

    private static boolean isWet(ServerLevel level, RandomState state, LumbridgeSite site, int out, int aside) {
        Direction river = site.river();
        Direction along = river.getClockWise();
        return level.getChunkSource().getGenerator().getFirstOccupiedHeight(site.x() + river.getStepX() * out + along.getStepX() * aside,
                site.z() + river.getStepZ() * out + along.getStepZ() * aside, Heightmap.Types.OCEAN_FLOOR_WG, level, state) < 62;
    }

    // ---- The land of one world ----

    private static LumbridgeCastle arrive(QaContext q, GielinorVisit visit) {
        LumbridgeCastle castle = q.server(() -> LumbridgeCastle.find(GielinorMap.level(q)));
        look(visit, castle, new Vec3(45, 60, 20), new Vec3(46, 0, 20));
        return castle;
    }

    /** One line for each column: x, z, the ground's highest block, and then ~ if the river is over it and t if a tree is. */
    private static List<String> survey(ServerLevel level, LumbridgeCastle castle) {
        List<String> lines = new ArrayList<>();
        for (int x = WEST; x <= EAST; x++) {
            for (int z = -SIDE; z <= SIDE; z++) {
                BlockPos at = castle.at(x, 0, z);
                int top = top(level, at.getX(), at.getZ());
                boolean wet = level.getFluidState(new BlockPos(at.getX(), 62, at.getZ())).is(Fluids.WATER);
                boolean tree = level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) - 1 > Math.max(top, 62);
                lines.add(x + " " + z + " " + (top - LumbridgeSite.SURFACE) + " " + (wet ? "~" : ".") + (tree ? "t" : "."));
            }
        }
        return lines;
    }

    private static int top(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        for (int i = 0; i < 2 * TALL && !GroundBlocks.isEarth(level.getBlockState(pos)); i++) {
            pos.move(0, -1, 0);
        }
        return pos.getY();
    }

    // ---- Pictures ----

    private static Plan read(String design) throws IOException {
        Plan plan = new Plan();
        for (String line : Files.readAllLines(Path.of(System.getenv("LUMBRIDGE_BRIDGE_DIR"), design + ".txt"))) {
            String[] part = line.split(" ");
            switch (part[0]) {
                case "b" -> plan.blocks.put(new BlockPos(number(part[1]), number(part[2]), number(part[3])), part[4]);
                case "ground" -> plan.ground.add(new int[]{number(part[1]), number(part[2]), number(part[3])});
                case "clear" -> plan.clear.add(new int[]{number(part[1]), number(part[2]), number(part[3])});
                case "prop" -> plan.props.add(new Prop(point(part, 1), Float.parseFloat(part[4]), part[5], part[6]));
                case "frame" -> plan.frames.add(new Frame(new BlockPos(number(part[1]), number(part[2]), number(part[3])),
                        Objects.requireNonNull(Direction.byName(part[4])), number(part[5]), part[6]));
                case "shot" -> plan.shots.add(new Shot(part[1], point(part, 2), point(part, 5), number(part[8])));
                default -> throw new IllegalStateException("what is " + line);
            }
        }
        return plan;
    }

    private static int number(String text) {
        return Integer.parseInt(text);
    }

    private static Vec3 point(String[] part, int from) {
        return new Vec3(Double.parseDouble(part[from]), Double.parseDouble(part[from + 1]), Double.parseDouble(part[from + 2]));
    }

    private static void shoot(QaContext q, String design) throws IOException {
        Plan plan = read(design);
        int width = q.client(() -> q.mc.getWindow().getScreenWidth());
        int height = q.client(() -> q.mc.getWindow().getScreenHeight());
        int fov = q.client(() -> q.mc.options.fov().get());
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            resize(q, 1920, 1080);
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 4000");
            LumbridgeCastle castle = arrive(q, visit);
            q.server(() -> build(q, GielinorMap.level(q), castle, plan, before));
            for (Prop prop : plan.props) {
                Vec3 at = castle.point(prop.at());
                float yaw = prop.yaw() + 90 * castle.rotation().ordinal();
                q.cmd(String.format(Locale.ROOT, "%ssummon %s %.3f %.3f %.3f {Tags:[\"bridge_prop\"],Rotation:[%.1ff,0f]%s}", PROPS, prop.id(), at.x, at.y, at.z,
                        yaw, prop.data()));
            }
            q.server(() -> hang(q, GielinorMap.level(q), castle, plan.frames));
            for (Shot shot : plan.shots) {
                q.client(() -> q.mc.options.fov().set(shot.fov()));
                look(visit, castle, shot.eye(), shot.target());
                q.ticks(40);
                q.screenshot(shot.name() + ".png");
            }
            if (!plan.props.isEmpty() || !plan.frames.isEmpty()) {
                // Commands only find what is near someone.
                look(visit, castle, new Vec3(40, 20, 26), new Vec3(41, 0, 26));
                q.ticks(20);
                q.server(() -> breakAll(q, GielinorMap.level(q)));
            }
        } finally {
            q.client(() -> q.mc.options.fov().set(fov));
            q.server(() -> before.forEach((pos, state) -> GielinorMap.level(q).setBlock(pos, state, QUIET)));
            resize(q, width, height);
            q.cmd("time set 1000");
        }
    }

    private static void hang(QaContext q, ServerLevel level, LumbridgeCastle castle, List<Frame> frames) {
        for (Frame each : frames) {
            boolean flat = each.facing().getAxis().isVertical();
            ItemFrame frame = new ItemFrame(level, castle.at(each.at()), castle.rotation().rotate(each.facing()));
            frame.setItem(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(each.item()))), false);
            // What lies flat turns with the castle, an eighth being half of a quarter.
            frame.setRotation(Math.floorMod(each.turn() + (flat ? 2 * castle.rotation().ordinal() : 0), 8));
            frame.addTag("bridge_prop");
            if (!frame.survives()) {
                q.note("cannot hang: " + each);
            }
            level.addFreshEntity(frame);
        }
    }

    /** Notes what a player in survival gets from each entity, by hitting it with a bare hand until it is gone. */
    private static void breakAll(QaContext q, ServerLevel level) {
        ServerPlayer player = level.players().getFirst();
        player.setGameMode(GameType.SURVIVAL);
        List<Entity> all = new ArrayList<>();
        level.getAllEntities().forEach(e -> {
            if (e.entityTags().contains("bridge_prop")) {
                all.add(e);
            }
        });
        for (Entity each : all) {
            int hits = 0;
            while (!each.isRemoved() && hits < 60) {
                each.hurtServer(level, level.damageSources().playerAttack(player), 1);
                hits++;
            }
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, each.getBoundingBox().inflate(1.5));
            q.note("broken: " + each.getType() + (each.isRemoved() ? "" : " STILL THERE") + " after " + hits + " hits gives "
                    + drops.stream().map(drop -> drop.getItem().toString()).toList());
            drops.forEach(Entity::discard);
            each.discard();
        }
        player.setGameMode(GameType.SPECTATOR);
    }

    private static void look(GielinorVisit visit, LumbridgeCastle castle, Vec3 eye, Vec3 target) {
        Vec3 from = castle.point(eye);
        Vec3 way = castle.point(target).subtract(from);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        double pitch = -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        visit.go(from.x, from.y - 1.62, from.z, (float) yaw, (float) pitch);
    }

    private static void resize(QaContext q, int width, int height) {
        q.client(() -> q.mc.getWindow().setWindowed(width, height));
        q.waitClient("a window of " + width + "x" + height, 6000,
                () -> q.mc.getMainRenderTarget().width == width && q.mc.getMainRenderTarget().height == height);
        q.ticks(2);
    }

    // ---- Building ----

    private static void build(QaContext q, ServerLevel level, LumbridgeCastle castle, Plan plan, Map<BlockPos, BlockState> before)
            throws CommandSyntaxException {
        clearTrees(level, castle, plan, before);
        for (int[] each : plan.ground) {
            BlockPos at = castle.at(each[0], each[1], each[2]);
            turf(level, at.getX(), at.getZ(), at.getY(), before);
        }
        Map<String, BlockStateParser.BlockResult> parsed = new HashMap<>();
        Map<BlockPos, BlockState> wanted = new LinkedHashMap<>();
        Map<BlockPos, CompoundTag> data = new HashMap<>();
        for (Map.Entry<BlockPos, String> each : plan.blocks.entrySet()) {
            BlockStateParser.BlockResult result = parsed.get(each.getValue());
            if (result == null) {
                result = BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), each.getValue(), true);
                parsed.put(each.getValue(), result);
            }
            BlockPos pos = castle.at(each.getKey());
            wanted.put(pos, soaked(level, pos, result.blockState().rotate(castle.rotation())));
            if (result.nbt() != null) {
                data.put(pos, result.nbt());
            }
        }
        wanted.forEach((pos, state) -> put(level, pos, state, before));
        int gone = 0;
        for (Map.Entry<BlockPos, BlockState> each : wanted.entrySet()) {
            BlockState shaped = Block.updateFromNeighbourShapes(level.getBlockState(each.getKey()), level, each.getKey());
            if (shaped.getBlock() != each.getValue().getBlock()) {
                gone++;
                q.note("cannot stay: " + each.getValue() + " at " + each.getKey().toShortString());
            }
            level.setBlock(each.getKey(), shaped, QUIET);
        }
        data.forEach((pos, tag) -> fill(level, pos, tag));
        q.note("bridge of " + wanted.size() + " blocks, " + gone + " of them cannot stay");
    }

    private static BlockState soaked(ServerLevel level, BlockPos pos, BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED) && level.getFluidState(pos).is(Fluids.WATER)
                ? state.setValue(BlockStateProperties.WATERLOGGED, true) : state;
    }

    /** Gives a block its data, such as the patterns of a banner. */
    private static void fill(ServerLevel level, BlockPos pos, CompoundTag tag) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null) {
            throw new IllegalStateException("nothing takes the data at " + pos.toShortString());
        }
        entity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        entity.setChanged();
        level.sendBlockUpdated(pos, entity.getBlockState(), entity.getBlockState(), QUIET);
    }

    /** Gives a column its new top, with solid ground under it. */
    private static void turf(ServerLevel level, int x, int z, int target, Map<BlockPos, BlockState> before) {
        int top = top(level, x, z);
        for (int y = Math.max(top, target) + 3; y > target; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos).isAir() && level.getFluidState(pos).isEmpty()) {
                put(level, pos, Blocks.AIR.defaultBlockState(), before);
            }
        }
        for (int y = Math.min(top, target); y < target; y++) {
            put(level, new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState(), before);
        }
        put(level, new BlockPos(x, target, z), Blocks.GRASS_BLOCK.defaultBlockState(), before);
        if (Math.floorMod(x * 31 + z * 17 + x * z, 7) < 2) {
            put(level, new BlockPos(x, target + 1, z), Blocks.SHORT_GRASS.defaultBlockState(), before);
        }
    }

    /** Takes away whole trees that reach into the bridge or stand in front of a camera, and leaves the others whole. */
    private static void clearTrees(ServerLevel level, LumbridgeCastle castle, Plan plan, Map<BlockPos, BlockState> before) {
        List<int[]> spots = new ArrayList<>();
        for (int[] each : plan.clear) {
            BlockPos at = castle.at(each[0], 0, each[1]);
            spots.add(new int[]{at.getX(), at.getZ(), each[2]});
        }
        List<BlockPos> logs = new ArrayList<>();
        List<BlockPos> leaves = new ArrayList<>();
        List<BlockPos> vines = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(castle.at(WEST, -7, -SIDE), castle.at(EAST, TALL, SIDE))) {
            BlockState state = level.getBlockState(pos);
            // The castle's own wood is no tree.
            if (state.isAir() || castle.box().isInside(pos)) {
                continue;
            }
            if (state.is(BlockTags.LOGS)) {
                logs.add(pos.immutable());
            } else if (state.is(BlockTags.LEAVES)) {
                leaves.add(pos.immutable());
            } else if (state.is(Blocks.VINE) || state.is(Blocks.BEE_NEST)) {
                vines.add(pos.immutable());
            }
        }
        Set<BlockPos> standing = new HashSet<>(logs);
        Set<BlockPos> felled = new HashSet<>();
        List<BlockPos> todo = new ArrayList<>(logs.stream().filter(pos -> isInWay(spots, pos, 3)).toList());
        for (int i = 0; i < todo.size() && i < MOST; i++) {
            BlockPos at = todo.get(i);
            if (!standing.remove(at)) {
                continue;
            }
            felled.add(at);
            for (BlockPos beside : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (standing.contains(beside)) {
                    todo.add(beside.immutable());
                }
            }
        }
        for (BlockPos leaf : leaves) {
            boolean orphan = felled.stream().anyMatch(log -> log.distManhattan(leaf) <= LEAFY + 3)
                    && standing.stream().noneMatch(log -> log.distManhattan(leaf) <= LEAFY - 1);
            if (orphan || isInWay(spots, leaf, 0)) {
                put(level, leaf, Blocks.AIR.defaultBlockState(), before);
            }
        }
        felled.forEach(pos -> put(level, pos, filling(level, pos), before));
        vines.stream().filter(pos -> isInWay(spots, pos, LEAFY)).forEach(pos -> put(level, pos, Blocks.AIR.defaultBlockState(), before));
    }

    /** What takes the place of a trunk: water in the river, ground for roots, or nothing. */
    private static BlockState filling(ServerLevel level, BlockPos pos) {
        if (level.getFluidState(pos.above()).is(Fluids.WATER) || level.getFluidState(pos).is(Fluids.WATER)) {
            return Blocks.WATER.defaultBlockState();
        }
        int earth = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            earth += GroundBlocks.isEarth(level.getBlockState(pos.relative(side))) ? 1 : 0;
        }
        return earth > 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    private static boolean isInWay(List<int[]> spots, BlockPos pos, int more) {
        return spots.stream().anyMatch(spot -> Math.hypot(spot[0] - pos.getX(), spot[1] - pos.getZ()) <= spot[2] + more);
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state, Map<BlockPos, BlockState> before) {
        before.putIfAbsent(pos.immutable(), level.getBlockState(pos));
        level.setBlock(pos, state, QUIET);
    }
}
