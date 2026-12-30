package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.block.ObeliskBlock;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Wilderness's obelisks with the blocks they are made of, and the Cinder Keeps: where they stand, and that the land leaves them whole. */
final class WildernessLandmarkTests {
    private static final int VIEW = 8;
    /** So many of each kind are looked at block by block. */
    private static final int VISITED = 3;
    /**
     * How many there are on as much of the Wilderness as one has on average, give or take one world's chance. That is some 2 or 3 obelisks. Keeps are 5 to 7 in
     * most Wildernesses of that size, but more by this count: it leaves out rivers and mixed borders, and small pieces of the land have one each.
     */
    private static final Map<WildernessLandmark.Kind, double[]> RATES = Map.of(WildernessLandmark.Kind.OBELISK, new double[] {1.4, 3.9},
            WildernessLandmark.Kind.KEEP, new double[] {6, 11});
    /** So many Wildernesses' worth of land has to be there to count on, and so many percent of the places picked for keeps have one: those know the land. */
    private static final double ENOUGH = 3;
    private static final int STANDING = 75;
    /** What the ground may differ by: 6 blocks where it was looked at, and a little more in between. */
    private static final int UNEVEN = 9;
    /** In squares of the grid, and in blocks from what /locate gives: that is the corner of the chunk that chance picked. */
    private static final int LOCATE_RADIUS = 6;
    private static final int LOCATED = 44;
    /** Nothing else that is built comes closer. */
    private static final int CLEARANCE = 12;
    private static final int AROUND = 4;
    /** A pool of lava may lie beside the steps or the rubble, but no closer than this. */
    private static final int OFF_LAVA = 2;
    /** Where a second copy is put to compare with, far above the Overworld's test arena. */
    private static final BlockPos COPY = new BlockPos(64, 120, 64);
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final BlockPos CHEST = new BlockPos(2, 15, -4);
    private static final BlockPos GATE = new BlockPos(0, 1, 5);
    private static final BlockPos BENCH = new BlockPos(0, QaSuite.FLOOR + 1, 4);
    private static final List<String> CLOTH = List.of("gradient_up/black", "skull/black", "triangles_bottom/black");
    //? if >=26.1 {
    private static final Block CHAIN = Blocks.IRON_CHAIN;
    //?} else {
    /*private static final Block CHAIN = Blocks.CHAIN;
    *///?}
    /** Each block of the obelisk with its light and how many there are in one. */
    private static final Map<String, List<Integer>> STONES = Map.of("obelisk_eye_runestone", List.of(7, 5), "obelisk_trident_runestone", List.of(7, 4),
            "obelisk_inlay_tile", List.of(5, 16), "obelisk_lantern", List.of(14, 4), "obelisk_capstone", List.of(0, 4));
    private static final float BLAST = 4;

    private WildernessLandmarkTests() {
    }

    // ---- The obelisk's blocks ----

    /** Any pickaxe breaks them and nothing at all drops, whatever is used. Their light and what one bumps into are those of their looks. */
    static void obeliskBlocks(QaContext q) {
        q.server(() -> {
            STONES.forEach((name, numbers) -> stone(q, name, numbers.get(0)));
            QaContext.equal(QaItems.recipes(q).stream().filter(id -> id.contains("obelisk")).toList(), List.of(), "recipes");
        });
        q.note(STONES.size() + " blocks");
        if (q.pictures()) {
            showcase(q);
        }
    }

    private static void stone(QaContext q, String name, int light) {
        Block block = QaItems.block(name);
        BlockState state = block.defaultBlockState();
        QaContext.check(state.is(BlockTags.MINEABLE_WITH_PICKAXE), "no pickaxe digs " + name);
        QaContext.equal(state.getDestroySpeed(q.level(), BENCH), 3.0F, "hardness of " + name);
        QaContext.equal(block.getExplosionResistance(), 9.0F, "blast resistance of " + name);
        QaContext.check(state.requiresCorrectToolForDrops(), name + " needs no tool");
        QaContext.check(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "a wooden pickaxe is no tool for " + name);
        QaContext.check(!ItemStack.EMPTY.isCorrectToolForDrops(state), "a hand is a tool for " + name);
        QaContext.equal(state.getLightEmission(), light, "light of " + name);
        QaContext.check(!state.ignitedByLava(), "lava lights " + name);
        VoxelShape wanted = name.endsWith("lantern") ? ObeliskBlock.LANTERN : name.endsWith("capstone") ? ObeliskBlock.CAPSTONE : Shapes.block();
        QaContext.check(!Shapes.joinIsNotEmpty(state.getCollisionShape(q.level(), BENCH), wanted, BooleanOp.NOT_SAME), "the shape of " + name);
        List<ItemStack> tools = List.of(ItemStack.EMPTY, new ItemStack(Items.WOODEN_PICKAXE), new ItemStack(Items.NETHERITE_PICKAXE),
                QaItems.enchant(q, new ItemStack(Items.DIAMOND_PICKAXE), Enchantments.SILK_TOUCH, 1),
                QaItems.enchant(q, new ItemStack(Items.DIAMOND_PICKAXE), fortune(), 3));
        for (ItemStack tool : tools) {
            List<ItemStack> drops = Block.getDrops(state, q.level(), BENCH, null, q.player(), tool);
            QaContext.check(drops.isEmpty(), name + " drops " + drops + " when dug with " + QaContext.describe(tool));
        }
        LootParams.Builder blast = new LootParams.Builder(q.level()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(BENCH))
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY).withParameter(LootContextParams.EXPLOSION_RADIUS, BLAST);
        QaContext.check(state.getDrops(blast).isEmpty(), name + " drops something in a blast");
    }

    //? if >=1.21 {
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> fortune() {
        return Enchantments.FORTUNE;
    }
    //?} else {
    /*private static net.minecraft.world.item.enchantment.Enchantment fortune() {
        return Enchantments.BLOCK_FORTUNE;
    }
    *///?}

    /** Each block by itself in front, and other things made of them behind, as in prototypes/wilderness-landmarks. */
    private static void showcase(QaContext q) {
        q.gameMode(GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        try {
            List<String> names = List.of("eye_runestone", "trident_runestone", "inlay_tile", "lantern", "capstone");
            for (int i = 0; i < names.size(); i++) {
                put(q, 4 - 2 * i, 1, 4, names.get(i));
            }
            for (int i = 0; i < 12; i++) {
                put(q, 6 - i % 4, 1 + i / 4, 8, i / 4 == 1 ? "inlay_tile" : names.get(i % 2));
            }
            for (int i = 0; i < 6; i++) {
                put(q, 1 - i % 3, 1, 8 + i / 3, "inlay_tile");
            }
            for (int i = 0; i < 9; i++) {
                put(q, 4 - i, 1, 1, names.get(i % 2));
            }
            put(q, 0, 2, 8, "lantern");
            for (int x = -5; x <= -3; x++) {
                q.setblock(x, QaSuite.FLOOR + 1, 8, "wildycraft:forinthry_brick_wall");
                put(q, x, 2, 8, x == -4 ? "capstone" : "lantern");
            }
            put(q, -3, 3, 8, "capstone");
            put(q, -5, 3, 8, "capstone");
            WoodUseTests.picture(q, -2.6, 3.4, 26, "obelisk_blocks-showcase.png");
            q.gameMode(GameType.CREATIVE);
            q.server(() -> names.forEach(name -> q.player().getInventory().add(QaItems.stack("obelisk_" + name))));
            q.view(CameraType.FIRST_PERSON, false);
            WoodUseTests.picture(q, -2.6, 0, 10, "obelisk_blocks-items.png");
        } finally {
            WoodUseTests.clear(q);
            q.clearInventory();
            q.resetView();
            q.gameMode(GameType.CREATIVE);
        }
    }

    private static void put(QaContext q, int x, int y, int z, String name) {
        q.setblock(x, QaSuite.FLOOR + y, z, "wildycraft:obelisk_" + name);
    }

    // ---- Where they stand ----

    static void obelisk(QaContext q) {
        List<WildernessLandmark> obelisks = find(q, WildernessLandmark.Kind.OBELISK);
        for (WildernessLandmark obelisk : obelisks.subList(0, VISITED)) {
            visit(q, obelisk, level -> {
                counts(level, obelisk);
                Set<BlockPos> seen = ChaosTempleTests.reached(level, obelisk.box(), obelisk.at(0, 1, 9));
                QaContext.check(seen.contains(obelisk.at(0, 2, 0)), "no way to the middle of the " + obelisk);
            });
        }
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            WildernessLandmark first = obelisks.get(0);
            shot(q, visit, first, "wilderness_obelisk-front.png", new Vec3(8.1, 5.2, 14.7), new Vec3(0.6, 4.7, 0.5));
            if (q.pictures()) {
                shot(q, visit, first, "wilderness_obelisk-pad.png", new Vec3(1.4, 7.4, 10.5), new Vec3(0.6, 2.2, -0.1));
                shot(q, visit, first, "wilderness_obelisk-distance.png", new Vec3(26, 14, 49), new Vec3(1, 8, 0.5));
                shot(q, visit, first, "wilderness_obelisk-back.png", new Vec3(-13, 13, -14), new Vec3(0.5, 4.2, 0.5));
                shot(q, visit, first, "wilderness_obelisk-side.png", new Vec3(16, 2.6, 0.5), new Vec3(0.5, 3, 0.5));
                shot(q, visit, obelisks.get(1), "wilderness_obelisk-second.png", new Vec3(8.1, 6.2, 14.7), new Vec3(0.6, 4, 0.5));
                shot(q, visit, obelisks.get(2), "wilderness_obelisk-third.png", new Vec3(8.1, 6.2, 14.7), new Vec3(0.6, 4, 0.5));
            }
        }
    }

    static void cinderKeep(QaContext q) {
        List<WildernessLandmark> keeps = find(q, WildernessLandmark.Kind.KEEP);
        for (WildernessLandmark keep : keeps.subList(0, VISITED)) {
            visit(q, keep, level -> {
                hasDetails(level, keep);
                holdsLoot(q, level, keep);
                canBeClimbed(q, level, keep);
            });
        }
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            WildernessLandmark first = keeps.get(0);
            shot(q, visit, first, "cinder_keep-exterior.png", new Vec3(17.5, 12, 18.5), new Vec3(0.8, 9.6, 0.5));
            if (q.pictures()) {
                shot(q, visit, first, "cinder_keep-interior.png", new Vec3(-1.7, 3.4, 3.5), new Vec3(3.9, 4.2, -1.9));
                shot(q, visit, first, "cinder_keep-summit.png", new Vec3(5.1, 18.6, 3.9), new Vec3(-0.1, 14.6, -2.7));
                shot(q, visit, first, "cinder_keep-back.png", new Vec3(-16.5, 14, -16.5), new Vec3(0.5, 10, 0.5));
                shot(q, visit, first, "cinder_keep-distance.png", new Vec3(28.5, 14, 44.5), new Vec3(1, 9, 0.5));
                shot(q, visit, first, "cinder_keep-west.png", new Vec3(-19.5, 9, 12.5), new Vec3(0, 10, 0.5));
                shot(q, visit, first, "cinder_keep-watch_room.png", new Vec3(2.5, 9.62, 3), new Vec3(-1.5, 9.4, -3));
                shot(q, visit, keeps.get(1), "cinder_keep-second.png", new Vec3(17.5, 12, 18.5), new Vec3(0.8, 7.6, 0.5));
                shot(q, visit, keeps.get(2), "cinder_keep-third.png", new Vec3(17.5, 12, 18.5), new Vec3(0.8, 7.6, 0.5));
            }
        }
    }

    private static List<WildernessLandmark> find(QaContext q, WildernessLandmark.Kind kind) {
        return q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            List<WildernessLandmark> all = WildernessLandmark.all(level);
            List<WildernessLandmark> own = all.stream().filter(each -> each.kind() == kind).toList();
            areFrequent(q, level, kind, own);
            QaContext.check(own.size() >= VISITED, "only " + own);
            own.forEach(each -> fitsItsPlace(level, each));
            areApart(level, all);
            if (kind == WildernessLandmark.Kind.KEEP) {
                areEven(q, level, own);
            }
            own.subList(0, VISITED).forEach(each -> isLocated(level, own, each));
            return own;
        });
    }

    /** Neither too many nor too few, and in both parts of the Wilderness. */
    private static void areFrequent(QaContext q, ServerLevel level, WildernessLandmark.Kind kind, List<WildernessLandmark> own) {
        long volcanic = own.stream().filter(each -> WildernessLandmark.isVolcanic(level, each.spot().x(), each.spot().z())).count();
        double land = WildernessLandmark.wildernesses(level, kind);
        double rate = own.size() / land;
        q.note(String.format(Locale.ROOT, "%d on the land of %.1f Wildernesses, so %.1f on one, %d of all in its volcanic part. The closest: %s", own.size(), land,
                rate, volcanic, own.stream().limit(6).toList()));
        double[] rates = RATES.get(kind);
        QaContext.check(land >= ENOUGH && rate >= rates[0] && rate <= rates[1], rate + " on a Wilderness, from the land of " + land);
        QaContext.check(volcanic > 0 && volcanic < own.size(), volcanic + " of " + own.size() + " are in the volcanic part");
    }

    /** Keeps are picked for places that have the ground for one, and none is close to another. */
    private static void areEven(QaContext q, ServerLevel level, List<WildernessLandmark> keeps) {
        List<ChunkPos> chosen = WildernessLandmark.chosen(level, WildernessLandmark.Kind.KEEP);
        QaContext.check(keeps.size() * 100 >= chosen.size() * STANDING, "only " + keeps.size() + " keeps at " + chosen.size() + " places");
        double least = 16.0 * WildernessLandmark.keepsApart(level);
        double closest = Double.MAX_VALUE;
        for (int i = 0; i < chosen.size(); i++) {
            for (ChunkPos other : chosen.subList(i + 1, chosen.size())) {
                closest = Math.min(closest, Math.hypot(chosen.get(i).getMinBlockX() - other.getMinBlockX(), chosen.get(i).getMinBlockZ() - other.getMinBlockZ()));
            }
        }
        q.note(keeps.size() + " keeps at " + chosen.size() + " places, the closest two of which are " + Math.round(closest) + " blocks apart");
        QaContext.check(closest >= least, "two places for keeps are " + closest + " blocks apart, and not " + least);
    }

    /** All of it is in the Wilderness and close to the chunk that was picked for it, on ground that was level before anything was built. */
    private static void fitsItsPlace(ServerLevel level, WildernessLandmark landmark) {
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {
            BlockPos corner = landmark.at((i % 3 - 1) * 9, 0, (i / 3 - 1) * 9);
            QaContext.check(WildernessLandmark.isWilderness(level, corner.getX(), corner.getZ()), landmark + " is not all in the Wilderness");
            int height = level.getChunkSource().getGenerator().getFirstOccupiedHeight(corner.getX(), corner.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level,
                    level.getChunkSource().randomState());
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
        }
        int floor = landmark.box().minY();
        QaContext.check(highest - lowest <= UNEVEN && floor >= lowest - 1 && floor <= highest + 1 && lowest > level.getSeaLevel(),
                landmark + " has its floor at " + floor + ", on ground from " + lowest + " to " + highest);
        BlockPos middle = landmark.at(0, 0, 0);
        QaContext.check(Math.abs(middle.getX() - landmark.origin().getMiddleBlockX()) <= WildernessLandmark.SEARCHED + 1
                && Math.abs(middle.getZ() - landmark.origin().getMiddleBlockZ()) <= WildernessLandmark.SEARCHED + 1, landmark + " is far from " + landmark.origin());
    }

    /** No two of them meet, and none meets a temple. */
    private static void areApart(ServerLevel level, List<WildernessLandmark> all) {
        List<ChaosTemple> temples = ChaosTemple.all(level);
        for (int i = 0; i < all.size(); i++) {
            BoundingBox room = all.get(i).box().inflatedBy(CLEARANCE);
            for (WildernessLandmark other : all.subList(i + 1, all.size())) {
                QaContext.check(!room.intersects(other.box().minX(), other.box().minZ(), other.box().maxX(), other.box().maxZ()), all.get(i) + " meets " + other);
            }
            for (ChaosTemple temple : temples) {
                BoundingBox box = temple.box();
                QaContext.check(!room.intersects(box.minX(), box.minZ(), box.maxX(), box.maxZ()), all.get(i) + " meets the temple at " + temple.spot());
            }
        }
    }

    /** What /locate does, for one kind alone: it finds this one from its own square. */
    private static void isLocated(ServerLevel level, List<WildernessLandmark> own, WildernessLandmark landmark) {
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(landmark.kind().holder(level)),
                landmark.origin().getWorldPosition(), LOCATE_RADIUS, false);
        QaContext.check(found != null, landmark + " is not found");
        BlockPos place = found.getFirst();
        ChunkPos chunk = new ChunkPos(place.getX() >> 4, place.getZ() >> 4);
        QaContext.equal(own.stream().filter(each -> each.origin().equals(chunk)).findFirst().orElse(null), landmark, "what is found from its own square");
        BoundingBox box = landmark.box().inflatedBy(LOCATED);
        QaContext.check(box.isInside(place.getX(), box.minY(), place.getZ()), place.toShortString() + " is too far from the " + landmark);
    }

    // ---- What they are like ----

    @FunctionalInterface
    private interface Check {
        void run(ServerLevel level) throws ReflectiveOperationException;
    }

    private static void visit(QaContext q, WildernessLandmark landmark, Check check) {
        try (GielinorChunks land = GielinorChunks.ticking(q, landmark.spot(), 40)) {
            q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                isWhole(q, level, landmark);
                standsOnGround(q, level, landmark);
                LumbridgeCastleTests.hasOresBelow(q, level, landmark.box());
                keepsMonstersAway(level, landmark);
                check.run(level);
            });
        }
    }

    /** Compares it with its template: nothing of the land has dug into it, and nothing has grown in it. */
    private static void isWhole(QaContext q, ServerLevel level, WildernessLandmark landmark) {
        StructureTemplate template = level.getStructureManager().getOrCreate(WildycraftMod.id(landmark.kind().template));
        ServerLevel elsewhere = q.level();
        template.placeInWorld(elsewhere, COPY, COPY, new StructurePlaceSettings().setRotation(landmark.rotation()), RandomSource.create(1), QUIET);
        BlockPos shift = landmark.piece().getPosition().subtract(COPY);
        Map<String, Integer> wrong = new TreeMap<>();
        int count = 0;
        BoundingBox box = landmark.box();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockPos copied = pos.subtract(shift);
            BlockState wanted = elsewhere.getBlockState(copied);
            elsewhere.setBlock(copied, Blocks.AIR.defaultBlockState(), QUIET);
            BlockState found = level.getBlockState(pos);
            boolean isInside = isInside(landmark, landmark.local(pos));
            if (isInside) {
                // Not those in the rubble, which lie as they fell.
                LumbridgeStairs.check(level, pos, found);
            }
            count += wanted.isAir() ? 0 : 1;
            boolean isRight = wanted.isAir() ? found.isAir() || !isInside || isOnDoorstep(landmark, landmark.local(pos), found) : wanted.is(Blocks.JIGSAW) || found.is(wanted.getBlock());
            if (!isRight) {
                wrong.merge(QaContext.id(wanted) + " is " + QaContext.id(found), 1, Integer::sum);
            }
        }
        QaContext.check(count > 400, "the template has only " + count + " blocks");
        QaContext.check(wrong.isEmpty(), landmark + " is not whole: " + wrong);
    }

    /** What the template clears: the lambdas in tools/gielinor/structures.py. But dead bushes may grow in the four corners between the obelisk's steps. */
    private static boolean isInside(WildernessLandmark landmark, BlockPos pos) {
        int x = Math.abs(pos.getX());
        int z = pos.getZ();
        boolean isColumn = landmark.kind() == WildernessLandmark.Kind.KEEP ? x <= 5 && z >= -5 && z <= 6
                : Math.max(x, Math.abs(z)) <= 5 || Math.max(x, Math.abs(z)) == 6 && Math.min(x, Math.abs(z)) < 5;
        return isColumn && pos.getY() > 0;
    }

    /** The row in front of a keep's door is the land's own ground, so a dead bush may grow there as well. */
    private static boolean isOnDoorstep(WildernessLandmark landmark, BlockPos pos, BlockState found) {
        return landmark.kind() == WildernessLandmark.Kind.KEEP && pos.getZ() == 6 && pos.getY() == 1 && found.is(Blocks.DEAD_BUSH);
    }

    private static void standsOnGround(QaContext q, ServerLevel level, WildernessLandmark landmark) {
        BoundingBox box = landmark.box();
        int floor = box.minY();
        int higher = 0;
        int lower = 0;
        int columns = 0;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX() - AROUND, floor, box.minZ() - AROUND, box.maxX() + AROUND, floor, box.maxZ() + AROUND)) {
            if (box.isInside(pos)) {
                boolean hangs = GroundBlocks.isSolid(level.getBlockState(pos)) && !GroundBlocks.isSolid(level.getBlockState(pos.below()));
                QaContext.check(!hangs, landmark + " hangs in the air at " + pos.toShortString());
                continue;
            }
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) - 1;
            BlockState ground = level.getBlockState(new BlockPos(pos.getX(), top, pos.getZ()));
            columns++;
            QaContext.check(!ground.is(BlockTags.LOGS) && !ground.is(Blocks.BONE_BLOCK) && !(ground.is(Blocks.LAVA) && box.inflatedBy(OFF_LAVA).isInside(pos)),
                    QaContext.id(ground) + " beside " + landmark + " at " + pos.toShortString());
            higher += top > floor + 2 ? 1 : 0;
            lower += top < floor - 2 ? 1 : 0;
        }
        q.note(landmark + ", Y " + floor + ": " + higher + " columns around it are higher by more than 2 and " + lower + " lower");
        // On the side of a hill, a third of them.
        QaContext.check(3 * (higher + lower) < columns, "the ground around " + landmark + " is too uneven: " + higher + " and " + lower);
    }

    private static void keepsMonstersAway(ServerLevel level, WildernessLandmark landmark) {
        for (BlockPos place : List.of(new BlockPos(0, 2, 0), new BlockPos(2, 2, 2), new BlockPos(-2, 7, 2))) {
            BlockPos pos = landmark.at(place.getX(), place.getY(), place.getZ());
            QaContext.check(level.getChunkSource().getGenerator().getMobsAt(level.getBiome(pos), level.structureManager(), MobCategory.MONSTER, pos).isEmpty(),
                    "monsters may appear at " + place.toShortString() + " of " + landmark);
        }
    }

    private static Map<Block, Integer> blocksOf(ServerLevel level, WildernessLandmark landmark) {
        Map<Block, Integer> counts = new HashMap<>();
        BoundingBox box = landmark.box();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            counts.merge(level.getBlockState(pos).getBlock(), 1, Integer::sum);
        }
        QaContext.check(!counts.containsKey(Blocks.JIGSAW) && !counts.containsKey(Blocks.SPAWNER), "a jigsaw block or a spawner in " + landmark);
        return counts;
    }

    private static void counts(ServerLevel level, WildernessLandmark obelisk) {
        Map<Block, Integer> counts = blocksOf(level, obelisk);
        STONES.forEach((name, numbers) -> QaContext.equal(counts.get(QaItems.block(name)), numbers.get(1), name + " in " + obelisk));
    }

    /**
     * The template and its copy come from the same file, so {@link #isWhole} cannot tell whether the game understood everything in that. These are the
     * blocks that have changed their names or how they are stored, and those that make it a watch's home.
     */
    private static void hasDetails(ServerLevel level, WildernessLandmark keep) {
        Map<Block, Integer> counts = blocksOf(level, keep);
        Map<Block, Integer> wanted = new LinkedHashMap<>(Map.of(CHAIN, 2, Blocks.RED_WALL_BANNER, 2, Blocks.CHEST, 1, Blocks.BREWING_STAND, 1,
                Blocks.CAMPFIRE, 2, Blocks.BARREL, 5, Blocks.SKELETON_SKULL, 3, Blocks.WITHER_SKELETON_SKULL, 2, Blocks.RED_CANDLE, 3, Blocks.LANTERN, 4));
        wanted.put(QaItems.block("stripped_charred_log"), 3);
        wanted.forEach((block, count) -> QaContext.equal(counts.get(block), count, block + " in " + keep));
        for (BlockPos place : List.of(new BlockPos(0, 5, -1), new BlockPos(-1, 12, 0))) {
            BlockState chain = level.getBlockState(keep.at(place.getX(), place.getY(), place.getZ()));
            QaContext.check(chain.is(CHAIN) && chain.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y, "a chain at " + place.toShortString() + " is " + chain);
        }
        Map.of(new BlockPos(-1, 12, 5), Direction.SOUTH, new BlockPos(-5, 10, 2), Direction.WEST).forEach((place, side) -> {
            BlockPos pos = keep.at(place.getX(), place.getY(), place.getZ());
            QaContext.equal(level.getBlockState(pos).getValue(HorizontalDirectionalBlock.FACING), keep.rotation().rotate(side), "where a banner faces");
            QaContext.equal(level.getBlockEntity(pos) instanceof BannerBlockEntity banner ? QaCompat.patterns(banner) : List.of(), CLOTH, "a banner");
        });
        for (BlockPos place : List.of(new BlockPos(0, 8, 0), new BlockPos(-4, 16, 3))) {
            QaContext.check(level.getBlockState(keep.at(place.getX(), place.getY(), place.getZ())).getValue(BlockStateProperties.LIT), "a campfire is out");
        }
    }

    private static void holdsLoot(QaContext q, ServerLevel level, WildernessLandmark keep) throws ReflectiveOperationException {
        BlockPos pos = keep.at(CHEST.getX(), CHEST.getY(), CHEST.getZ());
        QaContext.check(level.getBlockEntity(pos) instanceof ChestBlockEntity, "no chest at " + pos.toShortString());
        QaContext.check(!ChestBlock.isChestBlockedAt(level, pos), "the chest does not open");
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            // Looking into it fills it.
            QaContext.equal(QaCompat.lootTable(chest), "wildycraft:chests/cinder_keep", "the loot of the chest");
            int stacks = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                stacks += chest.getItem(i).isEmpty() ? 0 : 1;
            }
            q.note(stacks + " stacks in its chest");
            QaContext.check(stacks >= 4, "only " + stacks + " stacks in the chest");
        }
    }

    /**
     * From the land one gets through the gate, and from there up both flights of stairs to the chest and back, without a leap or a fall. Nor is there
     * any place in the tower or its rubble that one cannot leave again.
     */
    private static void canBeClimbed(QaContext q, ServerLevel level, WildernessLandmark keep) {
        BlockPos gate = keep.at(GATE.getX(), GATE.getY(), GATE.getZ());
        QaContext.check(ChaosTempleTests.reached(level, keep.box(), keep.at(0, 1, 13)).contains(gate), "no way to the gate of " + keep);
        Set<BlockPos> walked = LumbridgePockets.walked(level, keep.box(), gate, keep::local);
        for (BlockPos place : List.of(new BlockPos(0, 1, 0), new BlockPos(0, 8, 1), CHEST.south())) {
            QaContext.check(walked.contains(place), "no stairs to " + place.toShortString() + " in " + keep);
        }
        LumbridgePockets.check(q, level, List.of(keep.box()), gate, keep.box().minY() - 2, keep::local);
    }

    // ---- Looks ----

    /** Always by day: the Wilderness looks the same at night. */
    private static void shot(QaContext q, GielinorVisit visit, WildernessLandmark landmark, String name, Vec3 eye, Vec3 target) {
        q.gameMode(GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        landmark.look(visit, eye, target);
        q.ticks(20);
        q.screenshot(name);
    }
}
