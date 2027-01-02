package io.github.ike2117.wildycraft.qa;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.ike2117.wildycraft.world.GielinorBiome;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.CameraType;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.phys.Vec3;

/** Prototype only, 26.1.2 only: puts the sample written by generate.py in Morytania and photographs it. From DesertVillagePreview. */
final class MorytaniaVillagePreview {
    private static final int VIEW = 10;
    private static final int CLEAR = 44;
    private static final int DEEP = 14;
    private static final int SITES = 3;
    private static final double APART = 90;
    /** How far a scouted place is looked at, which is about as far as the sample's ground reaches. */
    private static final int REACH = 40;
    private static final double TOO_ROUGH = 99;
    private static final double ROUGHEST = 9;
    /** Leaves so close to a felled log, and with no other log as close, were its own. */
    private static final int LEAFY = 6;
    private static final int MOST_LOGS = 80_000;
    private static final double EYE = 1.62;
    private static final String TAG = "wildycraft_morytania_preview";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Shot(String name, Vec3 eye, Vec3 target, int fov, int time) {
    }

    /** Something that lives there only for the pictures, at a height above the floor of the sample. */
    private record Mob(String type, Vec3 place, float yaw, String data) {
    }

    /** The level ground: an ellipse around the site, which goes over into the land within `blend` blocks. */
    private record Area(int wide, int deep, int blend) {
        /** 0 inside, and how many blocks outside otherwise. */
        double away(int x, int z) {
            double part = Math.hypot((double) x / wide, (double) z / deep);
            return part <= 1 ? 0 : (part - 1) * Math.hypot(x, z) / part;
        }

        /** How strongly the ground is pulled to the floor: 1 inside, and 0 where the land stays as it is. */
        double pull(int x, int z) {
            double smooth = Math.max(0, 1 - away(x, z) / (blend + 1));
            return smooth * smooth * (3 - 2 * smooth);
        }
    }

    private static final class Plan {
        private BlockPos site = BlockPos.ZERO;
        private Area area = new Area(1, 1, 1);
        private int floor;
        /** The ground's own blocks and what grows on them, and then what is built. Places are seen from the site, and heights from the floor. */
        private final Map<BlockPos, String> blocks = new LinkedHashMap<>();
        private final List<int[]> views = new ArrayList<>();
        private final List<Shot> shots = new ArrayList<>();
        private final List<Mob> mobs = new ArrayList<>();

        boolean isInWay(BlockPos pos) {
            int x = pos.getX() - site.getX();
            int z = pos.getZ() - site.getZ();
            return area.pull(x, z) > 0 || views.stream().anyMatch(view -> Math.hypot(view[0] - x, view[1] - z) <= view[2]);
        }
    }

    private MorytaniaVillagePreview() {
    }

    // ---- Looking for a place ----

    /** Photographs the most level places of the forest and of the swamp, and notes the heights around each. */
    static void scout(QaContext q) {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            resize(q, 1920, 1080);
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 4000");
            int number = 1;
            for (GielinorBiome biome : List.of(GielinorBiome.MORYTANIA_FOREST, GielinorBiome.MORYTANIA_SWAMP)) {
                for (int[] each : likely(q, biome)) {
                    visit.go(each[0] + 18.5, each[2] + 20, each[1] + 28.5, 147, 24);
                    q.screenshot("scout_" + number + ".png");
                    String found = number++ + " " + biome.path() + ": ";
                    q.note("scout " + found + q.server(() -> survey(GielinorMap.level(q), each)));
                }
            }
            resize(q, 1280, 720);
        }
    }

    private static List<int[]> likely(QaContext q, GielinorBiome biome) {
        List<GielinorMap.Spot> spots = GielinorMap.known(q).all(biome);
        Map<int[], Double> found = q.server(() -> {
            Climate.Sampler sampler = GielinorMap.level(q).getChunkSource().randomState().sampler();
            Map<int[], Double> good = new HashMap<>();
            for (GielinorMap.Spot spot : spots) {
                double rough = roughness(sampler, spot.x(), spot.z(), biome);
                if (rough < TOO_ROUGH) {
                    good.put(new int[]{spot.x(), spot.z(), (int) GielinorMap.height(spot.x(), spot.z(), sampler)}, rough);
                }
            }
            return good;
        });
        q.note("scout: " + spots.size() + " places in " + biome.path() + ", " + found.size() + " of them will do");
        List<int[]> apart = new ArrayList<>();
        found.entrySet().stream().sorted(Map.Entry.comparingByValue()).map(Map.Entry::getKey).forEach(each -> {
            if (apart.size() < SITES && apart.stream().allMatch(other -> Math.hypot(other[0] - each[0], other[1] - each[1]) > APART)) {
                apart.add(each);
            }
        });
        return apart;
    }

    private static double roughness(Climate.Sampler sampler, int x, int z, GielinorBiome biome) {
        double low = Double.MAX_VALUE;
        double high = 0;
        for (int dx = -REACH; dx <= REACH; dx += 10) {
            for (int dz = -REACH; dz <= REACH; dz += 10) {
                double height = GielinorMap.height(x + dx, z + dz, sampler);
                low = Math.min(low, height);
                high = Math.max(high, height);
                if (height < 62 || GielinorMap.biome(x + dx, z + dz, sampler) != biome) {
                    return TOO_ROUGH;
                }
            }
        }
        return high - low > ROUGHEST ? TOO_ROUGH : high - low;
    }

    private static String survey(ServerLevel level, int[] middle) {
        StringBuilder text = new StringBuilder("(" + middle[0] + ", " + middle[1] + ")");
        for (int z = -48; z <= 48; z += 8) {
            text.append(" |");
            for (int x = -48; x <= 48; x += 8) {
                text.append(' ').append(top(level, middle[0] + x, middle[1] + z));
            }
        }
        return text.toString();
    }

    // ---- Pictures ----

    static void shoot(QaContext q, String design) throws IOException {
        Plan plan = read(Files.readAllLines(Path.of(System.getenv("MORYTANIA_VILLAGE_DIR"), design + ".txt")));
        int width = q.client(() -> q.mc.getWindow().getScreenWidth());
        int height = q.client(() -> q.mc.getWindow().getScreenHeight());
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            resize(q, 1920, 1080);
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 4000");
            q.cmd("weather clear");
            visit.go(plan.site.getX() + 0.5, 140, plan.site.getZ() + 0.5, 180, 30);
            q.server(() -> build(q, GielinorMap.level(q), plan, before));
            plan.mobs.forEach(mob -> summon(q, plan, mob));
            int fov = q.client(() -> q.mc.options.fov().get());
            double gamma = q.client(() -> q.mc.options.gamma().get());
            // The player's own brightness setting at "Bright", as Morytania is dim even at noon.
            q.client(() -> q.mc.options.gamma().set(1.0));
            for (Shot shot : plan.shots) {
                aim(q, visit, plan, shot);
                q.screenshot(shot.name() + ".png");
            }
            q.client(() -> {
                q.mc.options.fov().set(fov);
                q.mc.options.gamma().set(gamma);
            });
            // While the player is still there, as entities are not loaded afterwards.
            q.server(() -> discard(GielinorMap.level(q)));
        } finally {
            q.server(() -> {
                discard(GielinorMap.level(q));
                before.forEach((pos, state) -> GielinorMap.level(q).setBlock(pos, state, QUIET));
            });
            resize(q, width, height);
            q.cmd("time set 1000");
        }
    }

    private static Plan read(List<String> lines) {
        Plan plan = new Plan();
        for (String line : lines) {
            String[] part = line.split(" ");
            switch (part[0]) {
                case "site" -> plan.site = new BlockPos(number(part, 1), 0, number(part, 2));
                case "area" -> plan.area = new Area(number(part, 1), number(part, 2), number(part, 3));
                case "b" -> plan.blocks.put(new BlockPos(number(part, 1), number(part, 2), number(part, 3)), part[4]);
                case "clear" -> plan.views.add(new int[]{number(part, 1), number(part, 2), number(part, 3)});
                case "shot" -> plan.shots.add(new Shot(part[1], point(part, 2), point(part, 5), number(part, 8), number(part, 9)));
                case "mob" -> plan.mobs.add(new Mob(part[1], point(part, 2), Float.parseFloat(part[5]), part.length > 6 ? part[6] : ""));
                default -> throw new IllegalStateException("what is " + line);
            }
        }
        return plan;
    }

    private static int number(String[] part, int at) {
        return Integer.parseInt(part[at]);
    }

    private static Vec3 point(String[] part, int first) {
        return new Vec3(Double.parseDouble(part[first]), Double.parseDouble(part[first + 1]), Double.parseDouble(part[first + 2]));
    }

    private static void aim(QaContext q, GielinorVisit visit, Plan plan, Shot shot) {
        q.client(() -> q.mc.options.fov().set(shot.fov()));
        q.cmd("time set " + shot.time());
        Vec3 eye = new Vec3(plan.site.getX(), plan.floor, plan.site.getZ()).add(shot.eye());
        Vec3 look = shot.target().subtract(shot.eye());
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
        visit.go(eye.x, eye.y - EYE, eye.z, yaw, pitch);
        q.ticks(40);
    }

    private static void summon(QaContext q, Plan plan, Mob mob) {
        Vec3 at = mob.place().add(plan.site.getX(), plan.floor, plan.site.getZ());
        q.cmd(String.format(Locale.ROOT, "execute in wildycraft:gielinor run summon %s %.2f %.2f %.2f {NoAI:1b,Silent:1b,Invulnerable:1b,Rotation:[%.1ff,0f],"
                + "Tags:[%s]%s}", mob.type(), at.x, at.y, at.z, mob.yaw(), TAG, mob.data().isEmpty() ? "" : "," + mob.data()));
    }

    private static void discard(ServerLevel level) {
        List<Entity> found = new ArrayList<>();
        level.getAllEntities().forEach(entity -> {
            if (entity.entityTags().contains(TAG)) {
                found.add(entity);
            }
        });
        found.forEach(Entity::discard);
    }

    private static void resize(QaContext q, int width, int height) {
        q.client(() -> q.mc.getWindow().setWindowed(width, height));
        q.waitClient("a window of " + width + "x" + height, 6000,
                () -> q.mc.getMainRenderTarget().width == width && q.mc.getMainRenderTarget().height == height);
        q.ticks(2);
    }

    // ---- Building ----

    private static void build(QaContext q, ServerLevel level, Plan plan, Map<BlockPos, BlockState> before) throws CommandSyntaxException {
        clearTrees(level, plan, before);
        List<Integer> heights = new ArrayList<>();
        for (int x = -plan.area.wide(); x <= plan.area.wide(); x++) {
            for (int z = -plan.area.deep(); z <= plan.area.deep(); z++) {
                if (plan.area.away(x, z) == 0) {
                    heights.add(top(level, plan.site.getX() + x, plan.site.getZ() + z));
                }
            }
        }
        heights.sort(Comparator.naturalOrder());
        plan.floor = heights.get(heights.size() / 2);
        q.note("floor at " + plan.floor + ", ground " + heights.get(0) + " to " + heights.get(heights.size() - 1));
        level(level, plan, before);
        raise(q, level, plan, before);
    }

    private static void raise(QaContext q, ServerLevel level, Plan plan, Map<BlockPos, BlockState> before) throws CommandSyntaxException {
        BlockPos origin = plan.site.above(plan.floor);
        Map<BlockPos, BlockState> wanted = new LinkedHashMap<>();
        Map<BlockPos, CompoundTag> data = new HashMap<>();
        for (Map.Entry<BlockPos, String> each : plan.blocks.entrySet()) {
            BlockPos pos = origin.offset(each.getKey());
            BlockStateParser.BlockResult result = BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), each.getValue(), true);
            wanted.put(pos, result.blockState());
            if (result.nbt() != null) {
                data.put(pos, result.nbt());
            }
        }
        wanted.forEach((pos, state) -> put(level, pos, state, before));
        int gone = 0;
        // Twice, as the corner of one stair decides on that of the next.
        for (int pass = 0; pass < 2; pass++) {
            for (Map.Entry<BlockPos, BlockState> each : wanted.entrySet()) {
                BlockState shaped = Block.updateFromNeighbourShapes(level.getBlockState(each.getKey()), level, each.getKey());
                boolean stays = shaped.getBlock() == each.getValue().getBlock() && shaped.canSurvive(level, each.getKey());
                if (pass == 0 && !stays) {
                    gone++;
                    q.note("cannot stay: " + each.getValue() + " at " + each.getKey().subtract(origin).toShortString());
                }
                level.setBlock(each.getKey(), shaped, QUIET);
            }
        }
        data.forEach((pos, tag) -> fill(level, pos, tag));
        q.note(wanted.size() + " blocks, " + gone + " of them cannot stay");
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

    // ---- The ground ----

    private static void level(ServerLevel level, Plan plan, Map<BlockPos, BlockState> before) {
        int wide = plan.area.wide() + plan.area.blend();
        int deep = plan.area.deep() + plan.area.blend();
        for (int x = -wide; x <= wide; x++) {
            for (int z = -deep; z <= deep; z++) {
                double pull = plan.area.pull(x, z);
                if (pull > 0) {
                    int column = plan.site.getX() + x;
                    int row = plan.site.getZ() + z;
                    int top = top(level, column, row);
                    turf(level, new BlockPos(column, (int) Math.round(top + (plan.floor - top) * pull), row), top, before);
                }
            }
        }
    }

    /** Gives a column its new height, with nothing but air above. */
    private static void turf(ServerLevel level, BlockPos target, int top, Map<BlockPos, BlockState> before) {
        for (int y = Math.max(top, target.getY()) + CLEAR; y > target.getY(); y--) {
            BlockPos pos = target.atY(y);
            if (!level.getBlockState(pos).isAir()) {
                put(level, pos, Blocks.AIR.defaultBlockState(), before);
            }
        }
        for (int y = target.getY() - 1; y > target.getY() - DEEP && (y >= top || !isEarth(level.getBlockState(target.atY(y)))); y--) {
            put(level, target.atY(y), Blocks.DIRT.defaultBlockState(), before);
        }
        put(level, target, Blocks.GRASS_BLOCK.defaultBlockState(), before);
    }

    /** Takes away whole trees that reach into the sample or stand in front of a camera, and leaves the others whole. */
    private static void clearTrees(ServerLevel level, Plan plan, Map<BlockPos, BlockState> before) {
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, plan.site.getX(), plan.site.getZ());
        int wide = Math.max(plan.area.wide(), plan.area.deep()) + plan.area.blend() + 2 * LEAFY;
        BlockPos middle = plan.site.atY(ground);
        List<BlockPos> leaves = new ArrayList<>();
        Set<BlockPos> standing = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, -20, -wide), middle.offset(wide, CLEAR, wide))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LOGS)) {
                standing.add(pos.immutable());
            } else if (state.is(BlockTags.LEAVES) || state.is(Blocks.COBWEB) || state.is(Blocks.VINE)) {
                leaves.add(pos.immutable());
            }
        }
        Set<BlockPos> felled = fell(plan, standing);
        for (BlockPos leaf : leaves) {
            boolean orphan = isNear(felled, leaf, LEAFY) && !isNear(standing, leaf, LEAFY - 2);
            if (orphan || plan.isInWay(leaf)) {
                put(level, leaf, Blocks.AIR.defaultBlockState(), before);
            }
        }
        felled.forEach(pos -> put(level, pos, Blocks.AIR.defaultBlockState(), before));
    }

    /** Moves each tree with a log in the way from `standing` to what this gives back. */
    private static Set<BlockPos> fell(Plan plan, Set<BlockPos> standing) {
        List<BlockPos> todo = new ArrayList<>(standing.stream().filter(plan::isInWay).toList());
        Set<BlockPos> felled = new HashSet<>();
        for (int i = 0; i < todo.size() && i < MOST_LOGS; i++) {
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
        return felled;
    }

    private static boolean isNear(Set<BlockPos> logs, BlockPos leaf, int reach) {
        for (BlockPos pos : BlockPos.betweenClosed(leaf.offset(-reach, -reach, -reach), leaf.offset(reach, reach, reach))) {
            if (pos.distManhattan(leaf) <= reach && logs.contains(pos)) {
                return true;
            }
        }
        return false;
    }

    private static int top(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        for (int i = 0; i < CLEAR && !isEarth(level.getBlockState(pos)); i++) {
            pos.move(0, -1, 0);
        }
        return pos.getY();
    }

    private static boolean isEarth(BlockState state) {
        return GroundBlocks.isEarth(state) && !state.is(BlockTags.WALLS) && !state.is(BlockTags.FENCES);
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state, Map<BlockPos, BlockState> before) {
        before.putIfAbsent(pos.immutable(), level.getBlockState(pos));
        level.setBlock(pos, state.hasProperty(BlockStateProperties.WATERLOGGED) && level.getFluidState(pos).is(Fluids.WATER)
                ? state.setValue(BlockStateProperties.WATERLOGGED, true) : state, QUIET);
    }
}
