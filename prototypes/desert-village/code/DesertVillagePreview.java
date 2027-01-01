package io.github.ike2117.wildycraft.qa;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import io.github.ike2117.wildycraft.prayer.PrayerProgression;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** Prototype only, 26.1.2 only: puts a village written by generate.py in the Kharidian desert and photographs it. */
final class DesertVillagePreview {
    private static final int VIEW = 12;
    private static final int CLEAR = 40;
    private static final int DEEP = 12;
    /** Within how many blocks of a building the ground goes over into the land, as with beard_thin. */
    private static final int BLEND = 6;
    private static final int WATER = 62;
    private static final int SITES = 5;
    /** A lane has at most one step within so many blocks. */
    private static final int STRIDE = 3;
    /** How far along a lane its height is evened out. */
    private static final int EVEN = 6;
    /** Palms hang their fronds further out than that, but stand alone. */
    private static final int LEAFY = 6;
    private static final int WOODS = 12;
    private static final int MOST = 80_000;
    private static final double EYE = 1.62;
    private static final String TAG = "wildycraft_desert_preview";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Level ground for one building, and what stands on it. Places are seen from the middle of the village, and heights from its floor. */
    private record Pad(String name, int x0, int z0, int x1, int z1, Map<BlockPos, String> blocks) {
        double away(int x, int z) {
            return Math.hypot(Math.max(0, Math.max(x0 - x, x - x1)), Math.max(0, Math.max(z0 - z, z - z1)));
        }
    }

    private record Shot(String name, String pad, Vec3 eye, Vec3 target, int fov, int time) {
    }

    /** Something that lives there only for the pictures. Its height is that of the ground, or of the floor of a pad. */
    private record Mob(String type, double x, double z, int up, String pad, float yaw, String data) {
    }

    /** One cell of a lane. All cells of a lane with the same place along it, counted on its axis, get one height. */
    private record Tread(String block, String lane, Direction.Axis axis, int along) {
    }

    /** Small things that stand on the ground as it is. */
    private record Prop(int x, int z, Map<BlockPos, String> blocks) {
    }

    /** What the land around the village is made of: its top, what lies below that, what walls stand on, and the steps of lanes. */
    private record Ground(BlockState top, BlockState below, BlockState foundation, BlockState step, BlockState stairs) {
    }

    private static final class Plan {
        private String[] groundNames = {};
        private Ground ground;
        private BlockPos site = BlockPos.ZERO;
        private final List<Pad> pads = new ArrayList<>();
        private final List<Prop> props = new ArrayList<>();
        private final Map<BlockPos, Tread> trail = new LinkedHashMap<>();
        private final List<int[]> views = new ArrayList<>();
        private final List<Shot> shots = new ArrayList<>();
        private final List<Mob> mobs = new ArrayList<>();
        private final Map<String, Integer> floors = new HashMap<>();

        Pad nearest(int x, int z) {
            return pads.stream().min(Comparator.comparingDouble(pad -> pad.away(x, z))).orElseThrow();
        }
    }

    private DesertVillagePreview() {
    }

    // ---- Looking for a place ----

    /** Photographs dry and gently rolling sand with cliffs to the north of it, and notes the heights around each such place. */
    static void scout(QaContext q) {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            resize(q, 1920, 1080);
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 4000");
            int number = 1;
            for (int[] each : likely(q)) {
                visit.go(each[0] + 36.5, each[2] + 30, each[1] + 44.5, 141, 24);
                q.screenshot("scout_" + number + ".png");
                String found = number++ + ": ";
                q.note("scout " + found + q.server(() -> survey(GielinorMap.level(q), each)));
            }
            resize(q, 1280, 720);
        }
    }

    private static List<int[]> likely(QaContext q) {
        List<GielinorMap.Spot> spots = GielinorMap.known(q).all(GielinorBiome.KHARIDIAN_DESERT);
        Map<int[], Double> found = q.server(() -> {
            Climate.Sampler sampler = GielinorMap.level(q).getChunkSource().randomState().sampler();
            Map<int[], Double> good = new HashMap<>();
            for (GielinorMap.Spot spot : spots) {
                double rough = roughness(sampler, spot.x(), spot.z());
                if (rough < 99) {
                    good.put(new int[]{spot.x(), spot.z(), (int) GielinorMap.height(spot.x(), spot.z(), sampler)}, rough);
                }
            }
            return good;
        });
        q.note("scout: " + spots.size() + " places in the desert, " + found.size() + " of them will do");
        List<int[]> apart = new ArrayList<>();
        found.entrySet().stream().sorted(Map.Entry.comparingByValue()).map(Map.Entry::getKey).forEach(each -> {
            if (apart.size() < SITES && apart.stream().allMatch(other -> Math.hypot(other[0] - each[0], other[1] - each[1]) > 70)) {
                apart.add(each);
            }
        });
        return apart;
    }

    private static double roughness(Climate.Sampler sampler, int x, int z) {
        double low = 999;
        double high = 0;
        for (int dx = -40; dx <= 40; dx += 10) {
            for (int dz = -40; dz <= 50; dz += 10) {
                double height = GielinorMap.height(x + dx, z + dz, sampler);
                low = Math.min(low, height);
                high = Math.max(high, height);
                if (height < 65 || GielinorMap.biome(x + dx, z + dz, sampler) != GielinorBiome.KHARIDIAN_DESERT) {
                    return 99;
                }
            }
        }
        double cliff = 0;
        for (int dx = -110; dx <= 50; dx += 20) {
            for (int dz = -130; dz <= -60; dz += 10) {
                cliff = Math.max(cliff, GielinorMap.height(x + dx, z + dz, sampler) - low);
            }
        }
        double rough = Math.abs(high - low - 3);
        return rough > 5 ? 99 : rough - Math.min(cliff, 25) / 6;
    }

    private static String survey(ServerLevel level, int[] middle) {
        StringBuilder text = new StringBuilder("(" + middle[0] + ", " + middle[1] + ")");
        List<Integer> all = new ArrayList<>();
        for (int z = -54; z <= 54; z += 6) {
            text.append(" |");
            for (int x = -48; x <= 48; x += 6) {
                int top = top(level, middle[0] + x, middle[1] + z);
                all.add(top);
                text.append(' ').append(top).append(isWet(level, middle[0] + x, middle[1] + z) ? "~" : "");
            }
        }
        all.sort(Comparator.naturalOrder());
        return text + " range " + all.get(all.size() / 20) + ".." + all.get(all.size() * 19 / 20);
    }

    private static boolean isWet(ServerLevel level, int x, int z) {
        return level.getFluidState(new BlockPos(x, WATER, z)).is(Fluids.WATER);
    }

    // ---- Pictures ----

    static void shoot(QaContext q, String design) throws IOException {
        Plan plan = read(Files.readAllLines(Path.of(System.getenv("DESERT_VILLAGE_DIR"), design + ".txt")));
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
            for (Mob mob : plan.mobs) {
                summon(q, plan, mob);
            }
            int fov = q.client(() -> q.mc.options.fov().get());
            for (Shot shot : plan.shots) {
                aim(q, visit, plan, shot);
                q.screenshot(shot.name() + ".png");
            }
            q.client(() -> q.mc.options.fov().set(fov));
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
        Map<BlockPos, String> blocks = new LinkedHashMap<>();
        for (String line : lines) {
            String[] part = line.split(" ");
            switch (part[0]) {
                case "site" -> plan.site = new BlockPos(number(part, 1), 0, number(part, 2));
                case "ground" -> plan.groundNames = part;
                case "pad" -> {
                    blocks = new LinkedHashMap<>();
                    plan.pads.add(new Pad(part[1], number(part, 2), number(part, 3), number(part, 4), number(part, 5), blocks));
                }
                case "prop" -> {
                    blocks = new LinkedHashMap<>();
                    plan.props.add(new Prop(number(part, 1), number(part, 2), blocks));
                }
                case "b" -> blocks.put(new BlockPos(number(part, 1), number(part, 2), number(part, 3)), part[4]);
                case "trail" -> plan.trail.put(new BlockPos(number(part, 1), 0, number(part, 2)),
                        new Tread(part[3], part[4], "x".equals(part[5]) ? Direction.Axis.X : Direction.Axis.Z, number(part, 6)));
                case "clear" -> plan.views.add(new int[]{number(part, 1), number(part, 2), number(part, 3)});
                case "shot" -> plan.shots.add(new Shot(part[1], part[2], point(part, 3), point(part, 6), number(part, 9), number(part, 10)));
                case "mob" -> plan.mobs.add(new Mob(part[1], Double.parseDouble(part[2]), Double.parseDouble(part[3]), number(part, 4), part[5],
                        Float.parseFloat(part[6]), part.length > 7 ? part[7] : ""));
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
        Vec3 eye = new Vec3(plan.site.getX(), plan.floors.get(shot.pad()), plan.site.getZ()).add(shot.eye());
        Vec3 look = shot.target().subtract(shot.eye());
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
        visit.go(eye.x, eye.y - EYE, eye.z, yaw, pitch);
        q.ticks(40);
    }

    private static void summon(QaContext q, Plan plan, Mob mob) {
        double x = plan.site.getX() + mob.x();
        double z = plan.site.getZ() + mob.z();
        double y = plan.floors.containsKey(mob.pad()) ? plan.floors.get(mob.pad()) + mob.up()
                : q.server(() -> top(GielinorMap.level(q), (int) Math.floor(x), (int) Math.floor(z))) + mob.up();
        q.cmd(String.format(Locale.ROOT, "execute in wildycraft:gielinor run summon %s %.2f %.2f %.2f {NoAI:1b,Silent:1b,Invulnerable:1b,Rotation:[%.1ff,0f],"
                + "Tags:[%s]%s}", mob.type(), x, y, z, mob.yaw(), TAG, mob.data().isEmpty() ? "" : "," + mob.data()));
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
        String[] of = plan.groundNames;
        plan.ground = new Ground(state(level, of[1]), state(level, of[2]), state(level, of[3]), state(level, of[4]), state(level, of[5]));
        clearTrees(level, plan, before);
        for (Pad pad : plan.pads) {
            List<Integer> heights = new ArrayList<>();
            for (int x = pad.x0(); x <= pad.x1(); x++) {
                for (int z = pad.z0(); z <= pad.z1(); z++) {
                    heights.add(top(level, plan.site.getX() + x, plan.site.getZ() + z));
                }
            }
            heights.sort(Comparator.naturalOrder());
            plan.floors.put(pad.name(), heights.get(heights.size() / 2));
            q.note(pad.name() + ": floor at " + heights.get(heights.size() / 2) + ", ground " + heights.get(0) + " to " + heights.get(heights.size() - 1));
        }
        level(level, plan, before);
        Set<String> lanes = new LinkedHashSet<>();
        plan.trail.values().forEach(tread -> lanes.add(tread.lane()));
        for (String lane : lanes) {
            pave(level, plan, lane, before);
        }
        Map<BlockPos, String> all = new LinkedHashMap<>();
        for (Pad pad : plan.pads) {
            BlockPos origin = plan.site.above(plan.floors.get(pad.name()));
            pad.blocks().forEach((pos, state) -> all.put(origin.offset(pos), state));
        }
        for (Prop prop : plan.props) {
            int x = plan.site.getX() + prop.x();
            int z = plan.site.getZ() + prop.z();
            BlockPos ground = new BlockPos(x, top(level, x, z), z);
            prop.blocks().forEach((pos, state) -> all.put(ground.offset(pos), state));
        }
        raise(q, level, plan, all, before);
        bless(q, level, all.keySet());
    }

    private static void raise(QaContext q, ServerLevel level, Plan plan, Map<BlockPos, String> all, Map<BlockPos, BlockState> before)
            throws CommandSyntaxException {
        Map<BlockPos, BlockState> wanted = new LinkedHashMap<>();
        Map<BlockPos, CompoundTag> data = new HashMap<>();
        for (Map.Entry<BlockPos, String> each : all.entrySet()) {
            BlockStateParser.BlockResult result = parse(level, each.getValue());
            wanted.put(each.getKey(), result.blockState());
            if (result.nbt() != null) {
                data.put(each.getKey(), result.nbt());
            }
        }
        support(level, wanted, plan.ground.foundation(), before);
        wanted.forEach((pos, state) -> put(level, pos, state, before));
        int gone = 0;
        // Twice, as the corner of one stair decides on that of the next.
        for (int pass = 0; pass < 2; pass++) {
            for (Map.Entry<BlockPos, BlockState> each : wanted.entrySet()) {
                BlockState shaped = Block.updateFromNeighbourShapes(level.getBlockState(each.getKey()), level, each.getKey());
                if (pass == 0 && shaped.getBlock() != each.getValue().getBlock()) {
                    gone++;
                    Pad pad = plan.nearest(each.getKey().getX() - plan.site.getX(), each.getKey().getZ() - plan.site.getZ());
                    q.note("cannot stay: " + each.getValue() + " at " + each.getKey().subtract(plan.site.above(plan.floors.get(pad.name()))).toShortString()
                            + " of " + pad.name());
                }
                level.setBlock(each.getKey(), shaped, QUIET);
            }
        }
        data.forEach((pos, tag) -> fill(level, pos, tag));
        q.note(wanted.size() + " blocks, " + gone + " of them cannot stay");
    }

    /** Lights the candles at each Gilded altar for a moment, to see that they would count in full, and puts them out again. */
    private static void bless(QaContext q, ServerLevel level, Set<BlockPos> places) {
        for (BlockPos pos : places) {
            if (!(level.getBlockState(pos).getBlock() instanceof PrayerAltarBlock)) {
                continue;
            }
            int cold = PrayerProgression.litCandles(level, pos);
            setLit(level, pos, true);
            int warm = PrayerProgression.litCandles(level, pos);
            setLit(level, pos, false);
            q.note("altar at " + pos.toShortString() + ": litCandles " + cold + " as built, " + warm + " when lit, " + PrayerProgression.litCandles(level, pos)
                    + " again");
            if (cold != 0 || warm != PrayerProgression.MAX_CANDLES) {
                throw new IllegalStateException("the candles at the altar do not count: " + warm);
            }
        }
    }

    private static void setLit(ServerLevel level, BlockPos altar, boolean lit) {
        for (BlockPos beside : BlockPos.betweenClosed(altar.offset(-1, 0, -1), altar.offset(1, 0, 1))) {
            BlockState state = level.getBlockState(beside);
            if (state.is(BlockTags.CANDLES)) {
                level.setBlock(beside, state.setValue(CandleBlock.LIT, lit), QUIET);
            }
        }
    }

    private static BlockState state(ServerLevel level, String name) throws CommandSyntaxException {
        return parse(level, name).blockState();
    }

    private static BlockStateParser.BlockResult parse(ServerLevel level, String state) throws CommandSyntaxException {
        return BlockStateParser.parseForBlock(level.registryAccess().lookupOrThrow(Registries.BLOCK), state, true);
    }

    /** Takes the lowest solid blocks down to the ground. */
    private static void support(ServerLevel level, Map<BlockPos, BlockState> wanted, BlockState foundation, Map<BlockPos, BlockState> before) {
        for (Map.Entry<BlockPos, BlockState> each : wanted.entrySet()) {
            BlockPos pos = each.getKey();
            if (!each.getValue().isSolidRender() || wanted.containsKey(pos.below())) {
                continue;
            }
            boolean low = false;
            for (int down = 1; down <= 3; down++) {
                low |= isEarth(level.getBlockState(pos.below(down)));
            }
            for (int down = 1; low && down <= 3 && !isEarth(level.getBlockState(pos.below(down))) && !wanted.containsKey(pos.below(down)); down++) {
                if (pos.getY() - down <= top(level, pos.getX(), pos.getZ()) + 2 && level.getBlockState(pos).isAir()) {
                    break;
                }
                put(level, pos.below(down), foundation, before);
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

    // ---- Lanes ----

    /** Lays one lane at a height that changes gently along it, with a step of stone across it wherever it rises. */
    private static void pave(ServerLevel level, Plan plan, String lane, Map<BlockPos, BlockState> before) throws CommandSyntaxException {
        Map<BlockPos, Tread> cells = new LinkedHashMap<>();
        plan.trail.forEach((pos, tread) -> {
            if (tread.lane().equals(lane)) {
                cells.put(pos, tread);
            }
        });
        TreeMap<Integer, Integer> heights = grade(level, plan, cells);
        for (Map.Entry<BlockPos, Tread> each : cells.entrySet()) {
            Tread tread = each.getValue();
            int x = plan.site.getX() + each.getKey().getX();
            int z = plan.site.getZ() + each.getKey().getZ();
            int height = heights.get(tread.along());
            reshape(level, x, z, height, parse(level, tread.block()).blockState(), plan.ground.below(), before);
            for (int way = -1; way <= 1; way += 2) {
                if (heights.getOrDefault(tread.along() + way, height) > height) {
                    Direction up = Direction.fromAxisAndDirection(tread.axis(), way > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
                    put(level, new BlockPos(x, height, z), plan.ground.step(), before);
                    put(level, new BlockPos(x, height + 1, z), plan.ground.stairs().setValue(StairBlock.FACING, up), before);
                }
            }
        }
        verge(level, plan, cells, heights, before);
    }

    /** The middle height of the ground at each place along the lane, smoothed, and never more than one step within three blocks. */
    private static TreeMap<Integer, Integer> grade(ServerLevel level, Plan plan, Map<BlockPos, Tread> cells) {
        TreeMap<Integer, List<Integer>> found = new TreeMap<>();
        cells.forEach((pos, tread) -> found.computeIfAbsent(tread.along(), key -> new ArrayList<>())
                .add(top(level, plan.site.getX() + pos.getX(), plan.site.getZ() + pos.getZ())));
        TreeMap<Integer, Integer> middle = new TreeMap<>();
        found.forEach((along, tops) -> {
            tops.sort(Comparator.naturalOrder());
            middle.put(along, tops.get(tops.size() / 2));
        });
        // It begins at the end nearest to the square, whose height it has to meet.
        List<Integer> order = new ArrayList<>(middle.keySet());
        order.sort(Comparator.comparingInt(Math::abs));
        TreeMap<Integer, Integer> smooth = new TreeMap<>();
        int height = middle.get(order.get(0));
        int since = STRIDE;
        for (int along : order) {
            double sum = 0;
            int count = 0;
            for (int near : middle.subMap(along - EVEN, true, along + EVEN, true).values()) {
                sum += near;
                count++;
            }
            double wish = sum / count;
            since++;
            if (since >= STRIDE && Math.abs(wish - height) > 0.6) {
                height += wish > height ? 1 : -1;
                since = 0;
            }
            smooth.put(along, height);
        }
        return smooth;
    }

    /** Brings the grass on both sides of a lane to its height, or to within a block of that further out. */
    private static void verge(ServerLevel level, Plan plan, Map<BlockPos, Tread> cells, Map<Integer, Integer> heights, Map<BlockPos, BlockState> before) {
        for (int away = 1; away <= 3; away++) {
            Map<BlockPos, Integer> beside = new LinkedHashMap<>();
            for (Map.Entry<BlockPos, Tread> each : cells.entrySet()) {
                for (int side = -away; side <= away; side += 2 * away) {
                    BlockPos pos = each.getValue().axis() == Direction.Axis.X ? each.getKey().south(side) : each.getKey().east(side);
                    if (!plan.trail.containsKey(pos) && plan.nearest(pos.getX(), pos.getZ()).away(pos.getX(), pos.getZ()) > 0) {
                        beside.put(pos, heights.get(each.getValue().along()));
                    }
                }
            }
            for (Map.Entry<BlockPos, Integer> each : beside.entrySet()) {
                int x = plan.site.getX() + each.getKey().getX();
                int z = plan.site.getZ() + each.getKey().getZ();
                int top = top(level, x, z);
                int slack = away - 1;
                int target = Math.clamp(top, each.getValue() - slack, each.getValue() + slack);
                if (top != target) {
                    reshape(level, x, z, target, plan.ground.top(), plan.ground.below(), before);
                }
            }
        }
    }

    private static void reshape(ServerLevel level, int x, int z, int height, BlockState surface, BlockState below, Map<BlockPos, BlockState> before) {
        int top = top(level, x, z);
        for (int y = Math.max(top, height) + 2; y > height; y--) {
            put(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), before);
        }
        for (int y = height - 1; y >= Math.min(top, height - 1); y--) {
            put(level, new BlockPos(x, y, z), below, before);
        }
        put(level, new BlockPos(x, height, z), surface, before);
    }

    // ---- The ground ----

    /** Gives each building level ground at its own height. Around it, the ground goes over into the land. */
    private static void level(ServerLevel level, Plan plan, Map<BlockPos, BlockState> before) {
        int reach = plan.pads.stream().mapToInt(pad -> Math.max(Math.max(-pad.x0(), pad.x1()), Math.max(-pad.z0(), pad.z1()))).max().orElse(0) + BLEND;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double pull = 0;
                double sum = 0;
                double most = 0;
                boolean inside = false;
                int own = 0;
                for (Pad pad : plan.pads) {
                    double away = pad.away(x, z);
                    int floor = plan.floors.get(pad.name());
                    if (away == 0) {
                        inside = true;
                        own = floor;
                    } else if (away <= BLEND) {
                        double smooth = 1 - away / (BLEND + 1);
                        double share = smooth * smooth * (3 - 2 * smooth);
                        pull += share;
                        sum += share * floor;
                        most = Math.max(most, share);
                    }
                }
                if (inside || pull > 0) {
                    int column = plan.site.getX() + x;
                    int row = plan.site.getZ() + z;
                    int top = top(level, column, row);
                    turf(level, plan.ground, column, row, top, inside ? own : (int) Math.round(top + (sum / pull - top) * most), inside, before);
                }
            }
        }
    }

    private static void turf(ServerLevel level, Ground ground, int x, int z, int top, int target, boolean bare, Map<BlockPos, BlockState> before) {
        if (bare || top != target) {
            for (int y = Math.max(top, target) + CLEAR; y > target; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!level.getBlockState(pos).isAir()) {
                    put(level, pos, Blocks.AIR.defaultBlockState(), before);
                }
            }
        }
        for (int y = target - 1; y > target - DEEP && (y >= top || !isEarth(level.getBlockState(new BlockPos(x, y, z)))); y--) {
            put(level, new BlockPos(x, y, z), ground.below(), before);
        }
        if (bare || top != target) {
            put(level, new BlockPos(x, target, z), ground.top(), before);
            if (!bare && Math.floorMod(x * 31 + z * 17 + x * z, 43) == 0) {
                put(level, new BlockPos(x, target + 1, z), Blocks.DEAD_BUSH.defaultBlockState(), before);
            }
        }
    }

    /** Takes away whole trees that reach into a building or stand in front of a camera, and leaves the others whole. */
    private static void clearTrees(ServerLevel level, Plan plan, Map<BlockPos, BlockState> before) {
        BlockPos middle = new BlockPos(plan.site.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, plan.site.getX(), plan.site.getZ()),
                plan.site.getZ());
        int wide = plan.pads.stream().mapToInt(pad -> Math.max(Math.max(-pad.x0(), pad.x1()), Math.max(-pad.z0(), pad.z1()))).max().orElse(0) + WOODS;
        for (int[] view : plan.views) {
            wide = Math.max(wide, Math.max(Math.abs(view[0]), Math.abs(view[1])) + view[2] + WOODS);
        }
        List<BlockPos> logs = new ArrayList<>();
        List<BlockPos> leaves = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, -20, -wide), middle.offset(wide, CLEAR, wide))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LOGS)) {
                logs.add(pos.immutable());
            } else if (state.is(BlockTags.LEAVES)) {
                leaves.add(pos.immutable());
            }
        }
        Set<BlockPos> felled = new HashSet<>();
        List<BlockPos> todo = new ArrayList<>(logs.stream().filter(pos -> isInWay(plan, pos, 4)).toList());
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
            if (orphan || isInWay(plan, leaf, 0)) {
                put(level, leaf, Blocks.AIR.defaultBlockState(), before);
            }
        }
        for (BlockPos pos : felled) {
            boolean root = isEarth(level.getBlockState(pos.north())) && isEarth(level.getBlockState(pos.east()));
            put(level, pos, root ? plan.ground.top() : Blocks.AIR.defaultBlockState(), before);
        }
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, -20, -wide), middle.offset(wide, CLEAR, wide))) {
            BlockState state = level.getBlockState(pos);
            if ((state.is(Blocks.CACTUS) || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.SUGAR_CANE) || state.is(Blocks.VINE))
                    && isInWay(plan, pos, state.is(Blocks.CACTUS) ? 3 : 0)) {
                put(level, pos, Blocks.AIR.defaultBlockState(), before);
            }
        }
    }

    private static boolean isInWay(Plan plan, BlockPos pos, int more) {
        int x = pos.getX() - plan.site.getX();
        int z = pos.getZ() - plan.site.getZ();
        if (plan.nearest(x, z).away(x, z) <= 2 + more || plan.trail.containsKey(new BlockPos(x, 0, z))) {
            return true;
        }
        return plan.views.stream().anyMatch(view -> Math.hypot(view[0] - x, view[1] - z) <= view[2] + more);
    }

    private static int top(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        for (int i = 0; i < CLEAR && !isEarth(level.getBlockState(pos)) && !isPath(level.getBlockState(pos)); i++) {
            pos.move(0, -1, 0);
        }
        return pos.getY();
    }

    /** Cactus stops movement, so the mod takes it for ground. */
    private static boolean isEarth(BlockState state) {
        return GroundBlocks.isEarth(state) && !state.is(Blocks.CACTUS) && !state.is(Blocks.CACTUS_FLOWER);
    }

    private static boolean isPath(BlockState state) {
        return state.is(Blocks.DIRT_PATH) || state.is(Blocks.FARMLAND);
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state, Map<BlockPos, BlockState> before) {
        before.putIfAbsent(pos.immutable(), level.getBlockState(pos));
        level.setBlock(pos, state.hasProperty(BlockStateProperties.WATERLOGGED) && level.getFluidState(pos).is(Fluids.WATER)
                ? state.setValue(BlockStateProperties.WATERLOGGED, true) : state, QUIET);
    }
}
