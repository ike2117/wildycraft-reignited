package io.github.ike2117.wildycraft.qa;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.TagValueInput;

/** Prototype only, 26.1.2 only: puts a build written by generate.py on the ground of the Wilderness and photographs it. */
final class ChaosTemplePreview {
    private static final int VIEW = 10;
    private static final int MARGIN = 7;
    private static final int CLEAR = 26;
    private static final int DEEP = 12;
    private static final int MOST = 20_000;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Cell(int x, int z) {
    }

    private record Shot(String name, double x, double y, double z, float yaw, float pitch, int fov) {
    }

    private ChaosTemplePreview() {
    }

    static void ashenNave(QaContext q) throws IOException {
        shoot(q, "a");
    }

    static void ashenNaveVigil(QaContext q) throws IOException {
        shoot(q, "a1");
    }

    static void ashenNaveRite(QaContext q) throws IOException {
        shoot(q, "a2");
    }

    static void sunkenSanctum(QaContext q) throws IOException {
        shoot(q, "b");
    }

    static void cinderBastion(QaContext q) throws IOException {
        shoot(q, "c");
    }

    /** Lists the calmest places near the usual pictures of the Wilderness: even ground without trees, craters or lava. */
    static void scout(QaContext q) {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            for (int[] middle : new int[][]{{-1088, -982}, {-960, -1040}, {-1088, -1150}}) {
                visit.go(middle[0] + 0.5, 150, middle[1] + 0.5, 180, 30);
                q.note(q.server(() -> calmest(GielinorMap.level(q), middle)));
            }
        }
    }

    private static String calmest(ServerLevel level, int[] middle) {
        Map<Cell, Integer> heights = new HashMap<>();
        for (int x = middle[0] - 110; x <= middle[0] + 110; x += 2) {
            for (int z = middle[1] - 110; z <= middle[1] + 110; z += 2) {
                int top = top(level, x, z);
                boolean plain = QaContext.id(level.getBlockState(new BlockPos(x, top, z))).equals("wildycraft:forinthry_cinder")
                        && level.getBlockState(new BlockPos(x, top + 1, z)).isAir();
                heights.put(new Cell(x, z), plain ? top : -1);
            }
        }
        Map<Cell, Integer> rough = new HashMap<>();
        heights.forEach((at, height) -> {
            int sum = height < 0 ? 9999 : 0;
            for (int dx = -26; dx <= 26; dx += 2) {
                for (int dz = -26; dz <= 26; dz += 2) {
                    int other = heights.getOrDefault(new Cell(at.x() + dx, at.z() + dz), -1);
                    sum += other < 0 ? 5 : Math.abs(other - height);
                }
            }
            rough.put(at, sum);
        });
        return rough.entrySet().stream().sorted(Map.Entry.comparingByValue(Comparator.naturalOrder())).limit(6)
                .map(each -> each.getKey().x() + "," + each.getKey().z() + " y" + heights.get(each.getKey()) + " r" + each.getValue()).toList()
                .toString();
    }

    private static void shoot(QaContext q, String design) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(System.getenv("CHAOS_TEMPLE_DIR"), design + ".txt"));
        int[] site = lines.stream().filter(line -> line.startsWith("site ")).map(line -> line.split(" "))
                .map(part -> new int[]{Integer.parseInt(part[1]), Integer.parseInt(part[2])}).findFirst().orElseThrow();
        Map<BlockPos, String> blocks = new LinkedHashMap<>();
        List<Shot> shots = new ArrayList<>();
        for (String line : lines) {
            String[] part = line.split(" ");
            if (part[0].equals("b")) {
                blocks.put(new BlockPos(Integer.parseInt(part[1]), Integer.parseInt(part[2]), Integer.parseInt(part[3])), part[4]);
            } else if (part[0].equals("shot")) {
                shots.add(new Shot(part[1], Double.parseDouble(part[2]), Double.parseDouble(part[3]), Double.parseDouble(part[4]),
                        Float.parseFloat(part[5]), Float.parseFloat(part[6]), Integer.parseInt(part[7])));
            }
        }
        int width = q.client(() -> q.mc.getWindow().getScreenWidth());
        int height = q.client(() -> q.mc.getWindow().getScreenHeight());
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            resize(q, 1920, 1080);
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 5000");
            visit.go(site[0] + 0.5, 140, site[1] + 0.5, 180, 30);
            int floor = q.server(() -> build(q, GielinorMap.level(q), site, blocks, before));
            int fov = q.client(() -> q.mc.options.fov().get());
            for (Shot shot : shots) {
                q.client(() -> q.mc.options.fov().set(shot.fov()));
                visit.go(site[0] + shot.x(), floor + shot.y(), site[1] + shot.z(), shot.yaw(), shot.pitch());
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

    /** Levels the ground a little, as beard_thin would, and puts the build on it. Returns the height of its floor. */
    private static int build(QaContext q, ServerLevel level, int[] site, Map<BlockPos, String> blocks, Map<BlockPos, BlockState> before)
            throws CommandSyntaxException {
        List<Cell> feet = blocks.keySet().stream().filter(pos -> pos.getY() == 0).map(pos -> new Cell(pos.getX(), pos.getZ())).distinct().toList();
        List<Integer> heights = feet.stream().map(cell -> top(level, site[0] + cell.x(), site[1] + cell.z())).sorted().toList();
        int floor = heights.get(heights.size() / 2);
        q.note("floor at " + site[0] + " " + floor + " " + site[1] + ", ground " + heights.get(0) + " to " + heights.get(heights.size() - 1));
        int reach = blocks.keySet().stream().mapToInt(pos -> Math.max(Math.abs(pos.getX()), Math.abs(pos.getZ()))).max().orElse(0) + MARGIN;
        clearWhole(level, new BlockPos(site[0], floor, site[1]), reach, before);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                Cell cell = new Cell(x, z);
                double away = feet.stream().mapToDouble(foot -> Math.hypot(foot.x() - cell.x(), foot.z() - cell.z())).min().orElse(99);
                if (away <= MARGIN) {
                    level(level, site[0] + x, site[1] + z, floor, away / MARGIN, before);
                }
            }
        }
        BlockPos origin = new BlockPos(site[0], floor, site[1]);
        Map<BlockPos, BlockState> wanted = new LinkedHashMap<>();
        Map<BlockPos, CompoundTag> data = new HashMap<>();
        for (Map.Entry<BlockPos, String> each : blocks.entrySet()) {
            BlockStateParser.BlockResult parsed = BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK),
                    each.getValue(), true);
            wanted.put(origin.offset(each.getKey()), parsed.blockState());
            if (parsed.nbt() != null) {
                data.put(origin.offset(each.getKey()), parsed.nbt());
            }
        }
        wanted.forEach((pos, state) -> put(level, pos, state, before));
        int gone = 0;
        for (Map.Entry<BlockPos, BlockState> each : wanted.entrySet()) {
            BlockState shaped = Block.updateFromNeighbourShapes(each.getValue(), level, each.getKey());
            if (shaped.getBlock() != each.getValue().getBlock()) {
                gone++;
                q.note("cannot stay: " + each.getValue() + " at " + each.getKey().subtract(origin).toShortString());
            }
            level.setBlock(each.getKey(), shaped, QUIET);
        }
        data.forEach((pos, tag) -> fill(level, pos, tag));
        q.note(wanted.size() + " blocks, " + gone + " of them cannot stay");
        return floor;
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

    /** Takes away every tree and skeleton of the terrain that reaches into the site, all of it, as half of one would hang in the air. */
    private static void clearWhole(ServerLevel level, BlockPos middle, int reach, Map<BlockPos, BlockState> before) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -3, -reach), middle.offset(reach, CLEAR, reach))) {
            if (grown(level.getBlockState(pos))) {
                found.add(pos.immutable());
            }
        }
        for (int i = 0; i < found.size() && i < MOST; i++) {
            BlockPos at = found.get(i);
            BlockState state = at.getY() > middle.getY() ? Blocks.AIR.defaultBlockState() : GielinorBlocks.FORINTHRY_CINDER.get().defaultBlockState();
            if (!grown(level.getBlockState(at))) {
                continue;
            }
            put(level, at, state, before);
            for (BlockPos beside : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (grown(level.getBlockState(beside))) {
                    found.add(beside.immutable());
                }
            }
        }
    }

    private static boolean grown(BlockState state) {
        return state.is(Blocks.BONE_BLOCK) || QaContext.id(state).endsWith("_log");
    }

    private static int top(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        for (int i = 0; i < CLEAR && !ground(level.getBlockState(pos)); i++) {
            pos.move(0, -1, 0);
        }
        return pos.getY();
    }

    private static boolean ground(BlockState state) {
        return state.isSolidRender() && !grown(state);
    }

    private static void level(ServerLevel level, int x, int z, int floor, double away, Map<BlockPos, BlockState> before) {
        int top = top(level, x, z);
        BlockState surface = GielinorBlocks.FORINTHRY_CINDER.get().defaultBlockState();
        int target = (int) Math.round(floor + (top - floor) * away * away);
        for (int y = Math.max(top, target) + CLEAR; y > target; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (away == 0 || y <= top || !level.getBlockState(pos).isAir()) {
                put(level, pos, Blocks.AIR.defaultBlockState(), before);
            }
        }
        for (int y = target; y > target - DEEP && (y > top || !ground(level.getBlockState(new BlockPos(x, y, z)))); y--) {
            put(level, new BlockPos(x, y, z), surface, before);
        }
        if (target != top) {
            put(level, new BlockPos(x, target, z), surface, before);
        }
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state, Map<BlockPos, BlockState> before) {
        before.putIfAbsent(pos.immutable(), level.getBlockState(pos));
        level.setBlock(pos, state, QUIET);
    }
}
