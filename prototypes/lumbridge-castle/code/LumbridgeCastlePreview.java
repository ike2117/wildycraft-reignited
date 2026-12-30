package io.github.ike2117.wildycraft.qa;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorChart;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;

/** Prototype only, 26.1.2 only: puts a castle written by generate.py on the bank of the Lum and photographs it. */
final class LumbridgeCastlePreview {
    private static final int VIEW = 12;
    private static final int MARGIN = 9;
    private static final int CLEAR = 38;
    private static final int DEEP = 12;
    /** How steeply the bank beside the quay falls. No slope around the build is steeper. */
    private static final int FALL = 2;
    private static final int SLOPES = 12;
    /** How far from the build its slopes are softened, at most as far as trees are taken away. */
    private static final int SOFT = 14;
    private static final int WATER = 62;
    /** How far around the site trees are looked at, and how far from a log its leaves reach. */
    private static final int WOODS = 14;
    private static final int LEAFY = 6;
    private static final int MOST = 80_000;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Shot(String name, double x, double y, double z, float yaw, float pitch, int fov) {
    }

    private record Bank(int x, int z, Direction river, int floor, int range, int wet, double score) {
        @Override
        public String toString() {
            return "(" + x + ", " + z + ") " + river + " floor=" + floor + " range=" + range + " wet=" + wet + "% score=" + Math.round(score);
        }
    }

    /** Where the build stands: its middle, and for each column around it the distance to the nearest one it covers. */
    private record Site(BlockPos origin, int reach, double[][] away) {
        double at(int x, int z) {
            int column = x - origin.getX() + reach;
            int row = z - origin.getZ() + reach;
            return column < 0 || row < 0 || column >= away.length || row >= away.length ? 99 : away[column][row];
        }
    }

    private LumbridgeCastlePreview() {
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

    /** D with a slate roof on its chapel. */
    static void ds(QaContext q) throws IOException {
        shoot(q, "ds");
    }

    // ---- Looking for a place ----

    /** Lists level banks of the Lum in the plains, from the map first and then from the real blocks. */
    static void scout(QaContext q) {
        try (GielinorVisit visit = new GielinorVisit(q, 6)) {
            q.gameMode(GameType.SPECTATOR);
            visit.go(0.5, 140, 0.5, 180, 30);
            List<int[]> likely = q.server(() -> likely(GielinorMap.level(q)));
            for (int[] each : likely) {
                visit.go(each[0] + 0.5, 140, each[1] + 0.5, 180, 30);
                q.note("near " + each[0] + "," + each[1] + ": " + q.server(() -> banks(GielinorMap.level(q), each)));
            }
        }
    }

    private static List<int[]> likely(ServerLevel level) {
        Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
        GielinorChart chart = GielinorChart.of(sampler);
        List<int[]> found = new ArrayList<>();
        for (int x = -640; x <= 640; x += 16) {
            for (int z = -640; z <= 640; z += 16) {
                double lum = chart.lum(x, z);
                double height = GielinorMap.height(x, z, sampler);
                if (lum > 30 && lum < 62 && height > 64 && height < 71 && Math.hypot(x, z) > 100
                        && GielinorMap.biome(x, z, sampler) == GielinorBiome.MISTHALIN_PLAINS) {
                    found.add(new int[]{x, z});
                }
            }
        }
        found.sort(Comparator.comparingDouble(at -> Math.hypot(at[0], at[1])));
        List<int[]> apart = new ArrayList<>();
        for (int[] each : found) {
            if (apart.size() < 6 && apart.stream().allMatch(other -> Math.hypot(other[0] - each[0], other[1] - each[1]) > 70)) {
                apart.add(each);
            }
        }
        return apart;
    }

    private static String banks(ServerLevel level, int[] middle) {
        int far = 72;
        int[][] tops = new int[2 * far + 1][2 * far + 1];
        for (int x = -far; x <= far; x++) {
            for (int z = -far; z <= far; z++) {
                int top = top(level, middle[0] + x, middle[1] + z);
                tops[x + far][z + far] = isWet(level, middle[0] + x, middle[1] + z) ? -1 : top;
            }
        }
        List<Bank> banks = new ArrayList<>();
        for (int x = -32; x <= 32; x += 2) {
            for (int z = -32; z <= 32; z += 2) {
                for (Direction river : Direction.Plane.HORIZONTAL) {
                    banks.add(bank(tops, far, x, z, river, middle));
                }
            }
        }
        banks.sort(Comparator.comparingDouble(Bank::score));
        return banks.subList(0, 4).toString();
    }

    private static Bank bank(int[][] tops, int far, int x, int z, Direction river, int[] middle) {
        Direction along = river.getClockWise();
        List<Integer> dry = new ArrayList<>();
        int bad = 0;
        int wet = 0;
        int asked = 0;
        for (int u = -30; u <= 38; u += 2) {
            for (int v = -20; v <= 20; v += 2) {
                int top = tops[x + river.getStepX() * u + along.getStepX() * v + far][z + river.getStepZ() * u + along.getStepZ() * v + far];
                if (u <= 18) {
                    dry.add(top < 0 ? WATER : top);
                    bad += top < 0 ? 1 : 0;
                } else if (u >= 25) {
                    asked++;
                    wet += top < 0 ? 1 : 0;
                }
            }
        }
        dry.sort(Comparator.naturalOrder());
        int floor = dry.get(dry.size() / 2);
        int range = dry.get(dry.size() * 95 / 100) - dry.get(dry.size() * 5 / 100);
        double off = dry.stream().mapToInt(top -> Math.abs(top - floor)).sum() / (double) dry.size();
        double score = off * 40 + bad * 4 + (100 - 100.0 * wet / asked) + Math.abs(floor - 66) * 8;
        return new Bank(middle[0] + x, middle[1] + z, river, floor, range, 100 * wet / asked, score);
    }

    private static boolean isWet(ServerLevel level, int x, int z) {
        return level.getFluidState(new BlockPos(x, WATER, z)).is(Fluids.WATER);
    }

    // ---- Pictures ----

    private static void shoot(QaContext q, String design) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(System.getenv("LUMBRIDGE_CASTLE_DIR"), design + ".txt"));
        Map<BlockPos, String> blocks = new LinkedHashMap<>();
        Map<BlockPos, String> trail = new LinkedHashMap<>();
        List<Shot> shots = new ArrayList<>();
        List<int[]> views = new ArrayList<>();
        BlockPos origin = BlockPos.ZERO;
        int[] shore = {0, 0};
        boolean gentle = false;
        for (String line : lines) {
            String[] part = line.split(" ");
            switch (part[0]) {
                case "site" -> origin = new BlockPos(Integer.parseInt(part[1]), Integer.parseInt(part[2]), Integer.parseInt(part[3]));
                case "river" -> shore = new int[]{Integer.parseInt(part[2]), Integer.parseInt(part[3])};
                case "gentle" -> gentle = true;
                case "b" -> blocks.put(new BlockPos(Integer.parseInt(part[1]), Integer.parseInt(part[2]), Integer.parseInt(part[3])), part[4]);
                case "trail" -> trail.put(new BlockPos(Integer.parseInt(part[1]), 0, Integer.parseInt(part[2])), part[3]);
                case "clear" -> views.add(new int[]{Integer.parseInt(part[1]), Integer.parseInt(part[2]), Integer.parseInt(part[3])});
                case "shot" -> shots.add(new Shot(part[1], Double.parseDouble(part[2]), Double.parseDouble(part[3]), Double.parseDouble(part[4]),
                        Float.parseFloat(part[5]), Float.parseFloat(part[6]), Integer.parseInt(part[7])));
                default -> throw new IllegalStateException("what is " + line);
            }
        }
        BlockPos middle = origin;
        int bank = origin.getZ() - shore[0];
        int flank = shore[1];
        boolean walkable = gentle;
        int width = q.client(() -> q.mc.getWindow().getScreenWidth());
        int height = q.client(() -> q.mc.getWindow().getScreenHeight());
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            resize(q, 1920, 1080);
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 4000");
            visit.go(middle.getX() + 0.5, 140, middle.getZ() + 0.5, 180, 30);
            q.server(() -> build(q, GielinorMap.level(q), middle, bank, flank, walkable, blocks, views, before));
            q.server(() -> pave(GielinorMap.level(q), middle, trail, before));
            int fov = q.client(() -> q.mc.options.fov().get());
            for (Shot shot : shots) {
                q.client(() -> q.mc.options.fov().set(shot.fov()));
                visit.go(middle.getX() + shot.x(), middle.getY() + shot.y(), middle.getZ() + shot.z(), shot.yaw(), shot.pitch());
                q.ticks(40);
                q.screenshot(shot.name() + ".png");
            }
            q.client(() -> q.mc.options.fov().set(fov));
        } finally {
            q.server(() -> before.forEach((pos, state) -> GielinorMap.level(q).setBlock(pos, state, QUIET)));
            resize(q, width, height);
            q.cmd("time set 1000");
        }
    }

    private static void resize(QaContext q, int width, int height) {
        q.client(() -> q.mc.getWindow().setWindowed(width, height));
        q.waitClient("a window of " + width + "x" + height, 6000,
                () -> q.mc.getMainRenderTarget().width == width && q.mc.getMainRenderTarget().height == height);
        q.ticks(2);
    }

    // ---- Building ----

    private static void build(QaContext q, ServerLevel level, BlockPos origin, int bank, int flank, boolean gentle, Map<BlockPos, String> blocks,
                              List<int[]> views, Map<BlockPos, BlockState> before) throws CommandSyntaxException {
        Site site = site(origin, blocks.keySet());
        List<Integer> heights = new ArrayList<>();
        blocks.keySet().stream().filter(pos -> pos.getY() == 0).forEach(pos -> heights.add(top(level, origin.getX() + pos.getX(), origin.getZ() + pos.getZ())));
        heights.sort(Comparator.naturalOrder());
        q.note("floor at " + origin.toShortString() + ", ground " + heights.get(0) + " to " + heights.get(heights.size() - 1) + ", median "
                + heights.get(heights.size() / 2));
        q.note("floor at " + origin.toShortString() + ", north to the river: " + profile(level, origin));
        clearTrees(level, site, views, before);
        for (int x = -site.reach(); x <= site.reach(); x++) {
            for (int z = -site.reach(); z <= site.reach(); z++) {
                double away = site.at(origin.getX() + x, origin.getZ() + z);
                // The bank in front of the quay keeps its shape. Beside it, the ground falls away to the river.
                int past = Math.max(0, bank - origin.getZ() - z);
                if (away <= MARGIN && (away == 0 || past == 0 || Math.abs(x) >= flank)) {
                    level(level, origin.getX() + x, origin.getZ() + z, origin.getY(), away / MARGIN, away == 0 ? 0 : past, before);
                }
            }
        }
        ease(level, site, bank, flank, before);
        if (gentle) {
            soften(level, site, bank, flank, before);
        }
        Map<String, BlockStateParser.BlockResult> parsed = new HashMap<>();
        Map<BlockPos, BlockState> wanted = new LinkedHashMap<>();
        Map<BlockPos, CompoundTag> data = new HashMap<>();
        for (Map.Entry<BlockPos, String> each : blocks.entrySet()) {
            BlockStateParser.BlockResult result = parsed.get(each.getValue());
            if (result == null) {
                result = BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), each.getValue(), true);
                parsed.put(each.getValue(), result);
            }
            BlockPos pos = origin.offset(each.getKey());
            wanted.put(pos, soaked(level, pos, result.blockState()));
            if (result.nbt() != null) {
                data.put(pos, result.nbt());
            }
        }
        support(level, wanted, before);
        wanted.forEach((pos, state) -> put(level, pos, state, before));
        int gone = 0;
        for (Map.Entry<BlockPos, BlockState> each : wanted.entrySet()) {
            BlockState shaped = Block.updateFromNeighbourShapes(level.getBlockState(each.getKey()), level, each.getKey());
            if (shaped.getBlock() != each.getValue().getBlock()) {
                gone++;
                q.note("cannot stay: " + each.getValue() + " at " + each.getKey().subtract(origin).toShortString());
            }
            level.setBlock(each.getKey(), shaped, QUIET);
        }
        data.forEach((pos, tag) -> fill(level, pos, tag));
        q.note(wanted.size() + " blocks, " + gone + " of them cannot stay");
    }

    /** The height of the ground on five lines to the north, every other block from 10 to 40, with ~ for water. */
    private static String profile(ServerLevel level, BlockPos origin) {
        StringBuilder text = new StringBuilder();
        for (int across = -20; across <= 20; across += 10) {
            text.append(" [").append(across).append(":");
            for (int out = 10; out <= 40; out += 2) {
                int x = origin.getX() + across;
                int z = origin.getZ() - out;
                text.append(' ').append(top(level, x, z)).append(isWet(level, x, z) ? "~" : "");
            }
            text.append(']');
        }
        return text.toString();
    }

    /** Lays a road on the ground as it is. */
    private static void pave(ServerLevel level, BlockPos origin, Map<BlockPos, String> trail, Map<BlockPos, BlockState> before) throws CommandSyntaxException {
        for (Map.Entry<BlockPos, String> each : trail.entrySet()) {
            int x = origin.getX() + each.getKey().getX();
            int z = origin.getZ() + each.getKey().getZ();
            BlockPos ground = new BlockPos(x, top(level, x, z), z);
            BlockState state = BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), each.getValue(), false).blockState();
            for (int up = 2; up > 0; up--) {
                put(level, ground.above(up), Blocks.AIR.defaultBlockState(), before);
            }
            put(level, ground, state, before);
        }
    }

    private static Site site(BlockPos origin, Set<BlockPos> blocks) {
        int reach = blocks.stream().mapToInt(pos -> Math.max(Math.abs(pos.getX()), Math.abs(pos.getZ()))).max().orElse(0) + MARGIN + WOODS;
        int size = 2 * reach + 1;
        double[][] away = new double[size][size];
        for (double[] row : away) {
            java.util.Arrays.fill(row, 99);
        }
        int far = MARGIN + 5;
        for (BlockPos foot : blocks) {
            if (foot.getY() != 0) {
                continue;
            }
            for (int dx = -far; dx <= far; dx++) {
                for (int dz = -far; dz <= far; dz++) {
                    int column = foot.getX() + dx + reach;
                    int row = foot.getZ() + dz + reach;
                    away[column][row] = Math.min(away[column][row], Math.hypot(dx, dz));
                }
            }
        }
        return new Site(origin, reach, away);
    }

    private static BlockState soaked(ServerLevel level, BlockPos pos, BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED) && level.getFluidState(pos).is(Fluids.WATER)
                ? state.setValue(BlockStateProperties.WATERLOGGED, true) : state;
    }

    /** Takes the lowest walls and posts down to the bed of the river. */
    private static void support(ServerLevel level, Map<BlockPos, BlockState> wanted, Map<BlockPos, BlockState> before) {
        for (BlockPos pos : List.copyOf(wanted.keySet())) {
            BlockState state = wanted.get(pos);
            if (wanted.containsKey(pos.below()) || !state.isSolidRender()) {
                continue;
            }
            BlockState foot = state.is(BlockTags.LOGS) ? state : state.is(BlockTags.PLANKS) ? null : Blocks.COBBLESTONE.defaultBlockState();
            for (int down = 1; foot != null && down <= DEEP && !GroundBlocks.isEarth(level.getBlockState(pos.below(down))); down++) {
                if (wanted.containsKey(pos.below(down)) || pos.below(down).getY() > WATER + 8) {
                    break;
                }
                put(level, pos.below(down), foot, before);
            }
        }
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

    /** Takes away whole trees that reach into the site or stand in front of a camera, and leaves the others whole. */
    private static void clearTrees(ServerLevel level, Site site, List<int[]> views, Map<BlockPos, BlockState> before) {
        int reach = site.reach();
        BlockPos middle = site.origin();
        int wide = reach;
        for (int[] view : views) {
            wide = Math.max(wide, Math.max(Math.abs(view[0]), Math.abs(view[1])) + view[2] + WOODS);
        }
        List<BlockPos> logs = new ArrayList<>();
        List<BlockPos> leaves = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, -9, -wide), middle.offset(wide, CLEAR, wide))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LOGS)) {
                logs.add(pos.immutable());
            } else if (state.is(BlockTags.LEAVES)) {
                leaves.add(pos.immutable());
            }
        }
        Set<BlockPos> felled = new HashSet<>();
        List<BlockPos> todo = new ArrayList<>(logs.stream().filter(pos -> isInWay(site, views, pos, 5)).toList());
        Set<BlockPos> standing = new HashSet<>(logs);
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
            if (orphan || isInWay(site, views, leaf, 0)) {
                put(level, leaf, filling(level, leaf), before);
            }
        }
        felled.forEach(pos -> put(level, pos, filling(level, pos), before));
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, -9, -wide), middle.offset(wide, CLEAR, wide))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.VINE) || state.is(Blocks.BEE_NEST)) {
                put(level, pos, Blocks.AIR.defaultBlockState(), before);
            }
        }
    }

    /** Fills up the foot of every cliff around the build, so that its levelled ground does not end in one. */
    private static void ease(ServerLevel level, Site site, int bank, int flank, Map<BlockPos, BlockState> before) {
        BlockPos middle = site.origin();
        int reach = site.reach();
        int size = 2 * reach + 1;
        int[][] tops = new int[size][size];
        int[][] eased = new int[size][size];
        for (int column = 0; column < size; column++) {
            for (int row = 0; row < size; row++) {
                int x = middle.getX() + column - reach;
                int z = middle.getZ() + row - reach;
                boolean front = z < bank && Math.abs(column - reach) < flank;
                tops[column][row] = front || isWet(level, x, z) ? Integer.MIN_VALUE : top(level, x, z);
                eased[column][row] = tops[column][row];
            }
        }
        for (int i = 0; i < SLOPES; i++) {
            for (int column = 1; column < size - 1; column++) {
                for (int row = 1; row < size - 1; row++) {
                    int around = Math.max(Math.max(eased[column - 1][row], eased[column + 1][row]), Math.max(eased[column][row - 1], eased[column][row + 1]));
                    if (eased[column][row] != Integer.MIN_VALUE && around != Integer.MIN_VALUE) {
                        eased[column][row] = Math.max(eased[column][row], around - FALL);
                    }
                }
            }
        }
        for (int column = 0; column < size; column++) {
            for (int row = 0; row < size; row++) {
                int x = middle.getX() + column - reach;
                int z = middle.getZ() + row - reach;
                if (eased[column][row] > tops[column][row] && site.away()[column][row] > 0) {
                    for (int y = tops[column][row]; y < eased[column][row]; y++) {
                        put(level, new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState(), before);
                    }
                    put(level, new BlockPos(x, eased[column][row], z), Blocks.GRASS_BLOCK.defaultBlockState(), before);
                }
            }
        }
    }

    /** Turns the ground beside the build into slopes of one block a step, down to the river, and closes holes in it. */
    private static void soften(ServerLevel level, Site site, int bank, int flank, Map<BlockPos, BlockState> before) {
        int reach = site.reach();
        int size = 2 * reach + 1;
        int west = site.origin().getX() - reach;
        int north = site.origin().getZ() - reach;
        int[][] tops = new int[size][size];
        int[][] most = new int[size][size];
        boolean[][] free = new boolean[size][size];
        for (int column = 0; column < size; column++) {
            for (int row = 0; row < size; row++) {
                boolean wet = isWet(level, west + column, north + row);
                double away = site.away()[column][row];
                boolean front = north + row < bank && Math.abs(column - reach) < flank;
                boolean edge = column == 0 || row == 0 || column == size - 1 || row == size - 1;
                tops[column][row] = wet ? WATER : top(level, west + column, north + row);
                free[column][row] = !wet && !front && !edge && away > 0 && away < SOFT;
                // The build itself sets no limit.
                most[column][row] = free[column][row] || away == 0 && !wet ? 999 : tops[column][row];
            }
        }
        int[][] soft = new int[size][size];
        for (int i = 0; i < 2 * SOFT; i++) {
            spread(free, most, null, -1);
        }
        for (int column = 0; column < size; column++) {
            for (int row = 0; row < size; row++) {
                soft[column][row] = free[column][row] ? Math.min(tops[column][row], most[column][row]) : tops[column][row];
            }
        }
        for (int i = 0; i < 2 * SOFT; i++) {
            spread(free, soft, most, 1);
        }
        for (int column = 0; column < size; column++) {
            for (int row = 0; row < size; row++) {
                if (free[column][row]) {
                    turf(level, west + column, north + row, tops[column][row], soft[column][row], before);
                }
            }
        }
    }

    /** One pass that raises (1) or lowers (-1) every free column to within one block of those beside it, but not above its limit. */
    private static void spread(boolean[][] free, int[][] heights, int[][] limit, int sign) {
        for (int column = 1; column < free.length - 1; column++) {
            for (int row = 1; row < free.length - 1; row++) {
                if (!free[column][row]) {
                    continue;
                }
                int height = sign * heights[column][row];
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    height = Math.max(height, sign * heights[column + side.getStepX()][row + side.getStepZ()] - 1);
                }
                heights[column][row] = limit == null ? sign * height : Math.min(limit[column][row], sign * height);
            }
        }
    }

    /** Gives a column its new top, with solid ground under it. */
    private static void turf(ServerLevel level, int x, int z, int top, int target, Map<BlockPos, BlockState> before) {
        for (int y = target - 1; y > target - DEEP; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (y >= top || !level.getBlockState(pos).isSolidRender()) {
                put(level, pos, Blocks.DIRT.defaultBlockState(), before);
            }
        }
        if (target == top) {
            return;
        }
        for (int y = Math.max(top, target) + 3; y > target; y--) {
            put(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), before);
        }
        put(level, new BlockPos(x, target, z), Blocks.GRASS_BLOCK.defaultBlockState(), before);
        if (Math.floorMod(x * 31 + z * 17 + x * z, 7) < 2) {
            put(level, new BlockPos(x, target + 1, z), Blocks.SHORT_GRASS.defaultBlockState(), before);
        }
    }

    /** What takes the place of a piece of a tree: water in the river, ground for roots, or nothing. */
    private static BlockState filling(ServerLevel level, BlockPos pos) {
        int earth = 0;
        int water = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = pos.relative(side);
            earth += GroundBlocks.isEarth(level.getBlockState(beside)) ? 1 : 0;
            water += level.getFluidState(beside).is(Fluids.WATER) ? 1 : 0;
        }
        if (pos.getY() <= WATER && (water > 0 || earth < 2)) {
            return Blocks.WATER.defaultBlockState();
        }
        return earth > 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    private static boolean isInWay(Site site, List<int[]> views, BlockPos pos, int more) {
        if (site.at(pos.getX(), pos.getZ()) <= MARGIN + Math.min(more, 4)) {
            return true;
        }
        int x = pos.getX() - site.origin().getX();
        int z = pos.getZ() - site.origin().getZ();
        return views.stream().anyMatch(view -> Math.hypot(view[0] - x, view[1] - z) <= view[2] + more);
    }

    private static int top(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        for (int i = 0; i < CLEAR && !GroundBlocks.isEarth(level.getBlockState(pos)); i++) {
            pos.move(0, -1, 0);
        }
        return pos.getY();
    }

    private static void level(ServerLevel level, int x, int z, int floor, double away, int past, Map<BlockPos, BlockState> before) {
        if (isWet(level, x, z)) {
            return;
        }
        int top = top(level, x, z);
        double smooth = away * away * (3 - 2 * away);
        int target = (int) Math.round(floor + (top - floor) * smooth);
        target = past == 0 ? target : Math.max(top, (int) Math.round(target - FALL * past));
        if (target == top && away > 0) {
            return;
        }
        for (int y = Math.max(top, target) + CLEAR; y > target; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos).isAir()) {
                put(level, pos, Blocks.AIR.defaultBlockState(), before);
            }
        }
        for (int y = target - 1; y > target - DEEP && (y >= top || !GroundBlocks.isEarth(level.getBlockState(new BlockPos(x, y, z)))); y--) {
            put(level, new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState(), before);
        }
        put(level, new BlockPos(x, target, z), Blocks.GRASS_BLOCK.defaultBlockState(), before);
        if (away > 0 && Math.floorMod(x * 31 + z * 17 + x * z, 7) < 2) {
            put(level, new BlockPos(x, target + 1, z), Blocks.SHORT_GRASS.defaultBlockState(), before);
        }
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state, Map<BlockPos, BlockState> before) {
        before.putIfAbsent(pos.immutable(), level.getBlockState(pos));
        level.setBlock(pos, state, QUIET);
    }
}
