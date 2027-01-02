package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.VillageWaystones;
import io.github.ike2117.wildycraft.mixin.StructureTemplatePoolAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/**
 * The waystones that the Waystones mod adds to villages: with each of its settings, those of Gielinor have to get them just as vanilla's do. A normal
 * run has no such mod, so there these only check that no village has any.
 */
final class WaystonesVillageTests {
    /** One that no other test uses: the village must not be there already, built with another setting of that mod. */
    static final long WORLD = 39;
    private static final String REGULAR = "REGULAR";
    private static final String FREQUENT = "FREQUENT";
    private static final String DISABLED = "DISABLED";
    /** What the pools of houses add up to without that mod: vanilla's of the plains, the desert, the snow and the taiga, and ours of all four. */
    private static final int PLAINS_DRAWS = 87;
    private static final int DESERT_DRAWS = 72;
    private static final int SNOWY_DRAWS = 68;
    private static final int TAIGA_DRAWS = 76;
    private static final int MISTHALIN_DRAWS = 337;
    private static final int KHARIDIAN_DRAWS = 278;
    private static final int FREMENNIK_DRAWS = 379;
    private static final int MORYTANIA_DRAWS = 304;
    private static final int WORLDS = 12;
    /** The desert and the north have fewer places for a village. */
    private static final int MORE_WORLDS = 48;
    private static final int FEWEST_PLACES = 12;
    private static final int SQUARES = 6;
    /** How often each place is drawn again, with other pieces each time. */
    private static final int DRAWS = 12;
    private static final int QUICK_DRAWS = 6;
    /**
     * How far the two shares may be apart. Of some 300 villages each, 55% of ours in Misthalin had one and 56% of vanilla's. That mod has one draw in either
     * pool, so ours is as much larger as our villages draw more often: see HOUSES_BY_NAME in tools/gielinor/misthalin_village.py. In the desert it was 46% of
     * both, and in the snow 44% and 42%. A normal run plans far fewer.
     */
    private static final double APART = 0.2;
    private static final double NEARLY_ALL = 0.95;
    private static final int REACH = 100;
    private static final int APART_BLOCKS = 100;
    private static final int VIEW = 7;
    private static final double EYE = 1.62;

    private record Place(RandomState state, ChunkPos chunk) {
    }

    /** Of villages with people at the same places: all of ours and of vanilla's, those that have a waystone, and how many of those have more. Then how many more are abandoned. */
    private record Shares(int ours, int oursWith, int oursMore, int theirs, int theirsWith, int theirsMore, int oursLost, int theirsLost) {
        Shares plus(Shares other) {
            return new Shares(ours + other.ours, oursWith + other.oursWith, oursMore + other.oursMore, theirs + other.theirs,
                    theirsWith + other.theirsWith, theirsMore + other.theirsMore, oursLost + other.oursLost, theirsLost + other.theirsLost);
        }

        double our() {
            return (double) oursWith / ours;
        }

        double their() {
            return (double) theirsWith / theirs;
        }

        String text(VillageKind kind) {
            return String.format(Locale.ROOT, "%s: %d of %d villages have a waystone (%.1f%%), %d more than one, and %d of %d of vanilla's (%.1f%%), %d more than one. Besides, %d of ours and %d of vanilla's are abandoned", kind,
                    oursWith, ours, 100 * our(), oursMore, theirsWith, theirs, 100 * their(), theirsMore, oursLost, theirsLost);
        }
    }

    private WaystonesVillageTests() {
    }

    // ---- The pools ----

    /** The houses of our villages of a land. */
    private static String ours(VillageKind kind) {
        return WildycraftMod.MOD_ID + ":village/" + kind.id.replace("_village", "") + "/houses";
    }

    /** Those of vanilla's that are most like them, whose folder is named as what their villagers wear, except in the snow and in Morytania. */
    private static String vanilla(VillageKind kind) {
        return "minecraft:village/" + switch (kind) {
            case FREMENNIK -> "snowy";
            case MORYTANIA -> "taiga";
            default -> kind.villagers.replace("minecraft:", "");
        } + "/houses";
    }

    private static StructureTemplatePoolAccessor pool(ServerLevel level, String id) {
        //? if >=26.1 {
        StructureTemplatePool pool = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL)
                .getValueOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, Identifier.parse(id)));
        //?} elif >=1.21 {
        /*StructureTemplatePool pool = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL)
                .getOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, ResourceLocation.parse(id)));
        *///?} else {
        /*StructureTemplatePool pool = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL)
                .getOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, new ResourceLocation(id)));
        *///?}
        return (StructureTemplatePoolAccessor) pool;
    }

    private static List<StructurePoolElement> waystones(ServerLevel level, String pool) {
        return pool(level, pool).wildycraft$getTemplates().stream().filter(VillageWaystones::isWaystone).toList();
    }

    /** How many of the draws are for a waystone, and how many there are. Both lists of a pool have to say the same. */
    private static String draws(ServerLevel level, String id) {
        StructureTemplatePoolAccessor pool = pool(level, id);
        int weight = pool.wildycraft$getRawTemplates().stream().filter(each -> VillageWaystones.isWaystone(each.getFirst())).mapToInt(each -> each.getSecond()).sum();
        int all = pool.wildycraft$getRawTemplates().stream().mapToInt(each -> each.getSecond()).sum();
        QaContext.equal(weight, waystones(level, id).size(), "the weight of waystones in " + id);
        QaContext.equal(all, pool.wildycraft$getTemplates().size(), "the weight of all pieces in " + id);
        return weight + " of " + all;
    }

    /** As if a server had just started with a setting. */
    private static void start(ServerLevel level, String setting) throws ReflectiveOperationException {
        for (String id : Stream.of(VillageKind.values()).flatMap(kind -> Stream.of(ours(kind), vanilla(kind))).toList()) {
            StructureTemplatePoolAccessor pool = pool(level, id);
            pool.wildycraft$getTemplates().removeIf(VillageWaystones::isWaystone);
            pool.wildycraft$setRawTemplates(pool.wildycraft$getRawTemplates().stream().filter(each -> !VillageWaystones.isWaystone(each.getFirst())).toList());
        }
        QaWaystones.villages(setting);
        QaWaystones.setUpVillages(level);
        VillageWaystones.follow(level.getServer());
        // Again, as a server does after it has started.
        VillageWaystones.follow(level.getServer());
    }

    // ---- How many villages have one ----

    static void misthalinSettings(QaContext q) {
        settings(q, VillageKind.MISTHALIN, WORLDS);
    }

    static void kharidianSettings(QaContext q) {
        settings(q, VillageKind.KHARIDIAN, MORE_WORLDS);
    }

    static void fremennikSettings(QaContext q) {
        settings(q, VillageKind.FREMENNIK, MORE_WORLDS);
    }

    static void morytaniaSettings(QaContext q) {
        settings(q, VillageKind.MORYTANIA, MORE_WORLDS);
    }

    private static void settings(QaContext q, VillageKind kind, int worlds) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        q.server(() -> GielinorVillage.prepare(level));
        q.server(() -> areDrawn(level));
        List<Place> places = places(q, level, kind, worlds);
        q.note(places.size() + " places in " + worlds + " worlds");
        if (!QaWaystones.present()) {
            hasNone(q, level, kind, places);
            q.note("without Waystones, no village has one");
            return;
        }
        Shares regular = shares(q, level, kind, places, q.spec.exhaustive() ? DRAWS : QUICK_DRAWS);
        q.note("regular, " + regular.text(kind));
        QaContext.check(regular.oursWith() > 0 && regular.oursWith() < regular.ours() && Math.abs(regular.our() - regular.their()) < APART,
                "not much like in vanilla's villages, " + regular.text(kind));
        try {
            q.server(() -> start(level, FREQUENT));
            Shares frequent = shares(q, level, kind, places, 1);
            q.note("frequent, " + frequent.text(kind));
            QaContext.check(frequent.our() >= NEARLY_ALL, "not in every village, " + frequent.text(kind));
            q.server(() -> start(level, DISABLED));
            hasNone(q, level, kind, places);
        } finally {
            q.server(() -> start(level, REGULAR));
        }
        q.server(() -> areDrawn(level));
    }

    private static void hasNone(QaContext q, ServerLevel level, VillageKind kind, List<Place> places) {
        Shares none = shares(q, level, kind, places, 1);
        q.note("none, " + none.text(kind));
        QaContext.equal(none.oursWith() + none.theirsWith(), 0, "villages with a waystone");
    }

    /** How often a waystone is drawn on a server that has started with the usual setting. */
    private static void areDrawn(ServerLevel level) {
        int added = QaWaystones.present() ? 1 : 0;
        for (VillageKind kind : VillageKind.values()) {
            int vanilla = switch (kind) {
                case MISTHALIN -> PLAINS_DRAWS;
                case KHARIDIAN -> DESERT_DRAWS;
                case FREMENNIK -> SNOWY_DRAWS;
                case MORYTANIA -> TAIGA_DRAWS;
            };
            QaContext.equal(draws(level, vanilla(kind)), added + " of " + (vanilla + added), "the draws for a waystone in " + vanilla(kind));
            int ours = switch (kind) {
                case MISTHALIN -> MISTHALIN_DRAWS;
                case KHARIDIAN -> KHARIDIAN_DRAWS;
                case FREMENNIK -> FREMENNIK_DRAWS;
                case MORYTANIA -> MORYTANIA_DRAWS;
            };
            QaContext.equal(draws(level, ours(kind)), added + " of " + (ours + added), "the draws for a waystone in " + ours(kind));
        }
    }

    /** Where villages are in some worlds. */
    private static List<Place> places(QaContext q, ServerLevel level, VillageKind kind, int number) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        List<Place> places = new ArrayList<>();
        QaWork.inOrder(q, LongStream.range(0, number).boxed().toList(), seed -> places(level, worlds.apply(seed), seed, kind), places::addAll);
        QaContext.check(places.size() >= FEWEST_PLACES, "only " + places.size() + " places");
        return places;
    }

    private static List<Place> places(ServerLevel level, RandomState state, long seed, VillageKind kind) {
        RandomSpreadStructurePlacement placement = GielinorVillage.placement(level, kind);
        List<Place> found = new ArrayList<>();
        for (int i = 0; i < 4 * SQUARES * SQUARES; i++) {
            ChunkPos chunk = placement.getPotentialStructureChunk(seed, (i % (2 * SQUARES) - SQUARES) * placement.spacing(), (i / (2 * SQUARES) - SQUARES) * placement.spacing());
            boolean isInLand = GielinorMap.biome(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), state.sampler()) == kind.land;
            if (isInLand && GielinorVillage.plan(level, state, seed, chunk, kind) != null) {
                found.add(new Place(state, chunk));
            }
        }
        return found;
    }

    private static Shares shares(QaContext q, ServerLevel level, VillageKind kind, List<Place> places, int draws) {
        List<Shares> all = new ArrayList<>();
        QaWork.inOrder(q, places, place -> shares(level, kind, place, draws), all::add);
        return all.stream().reduce(new Shares(0, 0, 0, 0, 0, 0, 0, 0), Shares::plus);
    }

    /** The land stays the same, and the pieces are drawn with other seeds. Abandoned villages never have a waystone, and do not count. */
    private static Shares shares(ServerLevel level, VillageKind kind, Place place, int draws) {
        List<Integer> ours = new ArrayList<>();
        List<Integer> theirs = new ArrayList<>();
        int oursLost = 0;
        int theirsLost = 0;
        for (int draw = 0; draw < draws; draw++) {
            GielinorVillage village = GielinorVillage.plan(level, place.state(), draw, place.chunk(), kind);
            GielinorVillage other = GielinorVillage.vanilla(level, place.state(), draw, place.chunk(), kind);
            QaContext.check(village == null || !village.isAbandoned() || village.waystones().isEmpty(), "an abandoned village has a waystone");
            // Houses beside a waystone are taken out again, and what only led to them with them.
            QaContext.check(village == null || village.idle().isEmpty(), "a lane of a village at " + place.chunk() + " leads to no house, drawn with seed " + draw);
            oursLost += village != null && village.isAbandoned() ? 1 : 0;
            theirsLost += other != null && other.isAbandoned() ? 1 : 0;
            if (village != null && !village.isAbandoned()) {
                ours.add(village.waystones().size());
            }
            if (other != null && !other.isAbandoned()) {
                theirs.add(other.waystones().size());
            }
        }
        return new Shares(ours.size(), count(ours, 1), count(ours, 2), theirs.size(), count(theirs, 1), count(theirs, 2), oursLost, theirsLost);
    }

    private static int count(List<Integer> waystones, int least) {
        return (int) waystones.stream().filter(number -> number >= least).count();
    }

    // ---- One that stands ----

    /** The game builds the village that is closest to the middle, with the setting that puts a waystone in each. */
    static void misthalin(QaContext q) {
        stands(q, VillageKind.MISTHALIN, "waystones-village", "waystones:");
    }

    /** That of the desert is called sandy_waystone, and sandstone_waystone since 26.1. */
    static void kharidian(QaContext q) {
        stands(q, VillageKind.KHARIDIAN, "waystones-kharidian_village", "waystones:sand");
    }

    static void fremennik(QaContext q) {
        stands(q, VillageKind.FREMENNIK, "waystones-fremennik_village", "waystones:");
    }

    static void morytania(QaContext q) {
        stands(q, VillageKind.MORYTANIA, "waystones-morytania_village", "waystones:");
    }

    private static void stands(QaContext q, VillageKind kind, String picture, String block) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        if (!QaWaystones.present()) {
            try (GielinorChunks chunks = GielinorChunks.finished(q, village(q, level, kind).spot(), REACH)) {
                QaContext.equal(q.server(() -> stones(level, village(q, level, kind))), List.of(), "blocks of Waystones");
            }
            q.note("without Waystones, the village has none");
            return;
        }
        try {
            q.server(() -> QaWaystones.villages(FREQUENT));
            GielinorVillage village = village(q, level, kind);
            QaContext.check(!village.waystones().isEmpty(), "no waystone is planned");
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 5000");
            try (GielinorChunks chunks = GielinorChunks.ticking(q, village.spot(), REACH)) {
                List<PoolElementStructurePiece> built = q.server(() -> built(level, village));
                q.note(built.size() + " of " + village.waystones().size() + " waystones that were drawn for the village at " + village.spot() + " are built");
                try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
                    look(q, visit, built.get(0), picture + "_far.png", new Vec3(-9, 11, -15));
                    look(q, visit, built.get(0), picture + ".png", new Vec3(-1.5, 4.5, -5));
                    // They only are once their chunk ticks, for which older versions of the game need a player in the dimension.
                    q.waitServer("the waystones to be ready", 100, () -> built.stream().allMatch(piece -> isValid(level, stone(piece))));
                }
                q.server(() -> works(q, level, village, built, block));
            }
        } finally {
            q.server(() -> QaWaystones.villages(REGULAR));
            q.cmd("time set 1000");
        }
    }

    private static GielinorVillage village(QaContext q, ServerLevel level, VillageKind kind) {
        return q.server(() -> GielinorVillage.closest(level, kind, found -> !found.isAbandoned()));
    }

    /** From a place in the plan of that mod's building, whose front is at Z 0. */
    private static void look(QaContext q, GielinorVisit visit, PoolElementStructurePiece piece, String name, Vec3 from) {
        Vec3 low = Vec3.atLowerCornerOf(piece.getPosition());
        Vec3 eye = StructureTemplate.transform(from, Mirror.NONE, piece.getRotation(), BlockPos.ZERO).add(low);
        Vec3 way = StructureTemplate.transform(new Vec3(2.5, 1.5, 3.5), Mirror.NONE, piece.getRotation(), BlockPos.ZERO).add(low).subtract(eye);
        visit.go(eye.x, eye.y - EYE, eye.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
        q.screenshot(name);
    }

    /** The places of all blocks of that mod that have data, in every chunk of a village. */
    private static List<BlockPos> stones(ServerLevel level, GielinorVillage village) {
        ChunkPos west = new ChunkPos(village.spot().x() - REACH >> 4, village.spot().z() - REACH >> 4);
        ChunkPos east = new ChunkPos(village.spot().x() + REACH >> 4, village.spot().z() + REACH >> 4);
        Stream<BlockPos> all = ChunkPos.rangeClosed(west, east).flatMap(chunk -> level.getChunk(chunk.getWorldPosition()).getBlockEntitiesPos().stream());
        return all.filter(pos -> QaWaystones.blockId(level, pos).startsWith("waystones:")).sorted().toList();
    }

    private static BlockPos stone(PoolElementStructurePiece piece) {
        return StructureTemplate.transform(new BlockPos(2, 1, 3), Mirror.NONE, piece.getRotation(), BlockPos.ZERO).offset(piece.getPosition());
    }

    private static List<PoolElementStructurePiece> built(ServerLevel level, GielinorVillage village) {
        return village.waystones().stream().filter(piece -> QaWaystones.blockId(level, stone(piece)).startsWith("waystones:")).toList();
    }

    private static boolean isValid(ServerLevel level, BlockPos stone) {
        try {
            return (boolean) QaReflect.call(QaReflect.call(level.getBlockEntity(stone), "getWaystone"), "isValid");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * There is at least one waystone, none stands within 100 blocks of another, as that mod has it, and there is none that is not from the village.
     * Each has both halves and firm ground.
     */
    private static void works(QaContext q, ServerLevel level, GielinorVillage village, List<PoolElementStructurePiece> built, String block)
            throws ReflectiveOperationException {
        List<BlockPos> stones = built.stream().map(WaystonesVillageTests::stone).toList();
        QaContext.check(!stones.isEmpty(), "no waystone is built");
        QaContext.equal(stones(level, village), stones.stream().flatMap(pos -> Stream.of(pos, pos.above())).sorted().toList(), "blocks of Waystones");
        for (PoolElementStructurePiece piece : built) {
            QaContext.check(built.stream().allMatch(other -> other == piece || !other.getPosition().closerThan(piece.getPosition(), APART_BLOCKS)), "two waystones are too close");
            BlockPos stone = stone(piece);
            Object waystone = QaReflect.call(level.getBlockEntity(stone), "getWaystone");
            QaContext.equal(QaReflect.call(waystone, "getOrigin").toString().toUpperCase(Locale.ROOT), "VILLAGE", "where the waystone is from");
            QaContext.check(QaWaystones.blockId(level, stone).startsWith(block), "the waystone is a " + QaWaystones.blockId(level, stone));
            q.note("a " + QaWaystones.blockId(level, stone) + " at " + stone.toShortString());
            BoundingBox box = piece.getBoundingBox();
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.minY(), box.maxZ())) {
                QaContext.check(level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).isAir(), "it hangs over " + pos.below());
            }
        }
    }
}
