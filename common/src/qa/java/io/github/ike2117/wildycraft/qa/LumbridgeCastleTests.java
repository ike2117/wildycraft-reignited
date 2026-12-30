package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
//? if >=26.1 {
import net.minecraft.world.entity.monster.zombie.Zombie;
//?} else {
/*import net.minecraft.world.entity.monster.Zombie;
*///?}
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lumbridge Castle in the test world: that the land leaves it whole, that it stands on the ground, what is in it, and how it looks. */
final class LumbridgeCastleTests {
    private static final int VIEW = 10;
    /** Where a second copy is put to compare with, far above the Overworld's test arena. */
    private static final BlockPos COPY = new BlockPos(64, 120, 64);
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int FOUNDATION = 24;
    private static final int WATER = -6;
    private static final int DECK = WATER + 1;
    private static final int BLOCKS = 25_000;
    /** Veins start this far below a structure. */
    private static final int ORES_BELOW = 16;
    private static final int CHAINS = 26;
    //? if >=26.1 {
    private static final Block CHAIN = Blocks.IRON_CHAIN;
    //?} else {
    /*private static final Block CHAIN = Blocks.CHAIN;
    *///?}
    private static final List<String> GOLD_ON_BLUE = List.of("rhombus/white", "border/yellow");
    private static final List<String> BLUE_ON_WHITE = List.of("rhombus/blue", "border/blue");
    private static final BlockPos GATE = new BlockPos(-21, 1, 0);
    private static final BlockPos ARRIVAL = new BlockPos(-5, 1, 0);
    private static final BlockPos ALTAR = new BlockPos(15, 5, 0);
    private static final BlockPos SMITHY_CHEST = new BlockPos(-10, 1, 12);
    private static final BlockPos CHAPEL_CHEST = new BlockPos(16, 3, -6);
    /** Down through the river tower to the landing, and up its outer steps to the terrace. */
    private static final List<BlockPos> TO_RIVER = List.of(new BlockPos(-6, 1, -5), new BlockPos(-6, 1, -11), new BlockPos(2, 1, -11), new BlockPos(2, 1, -13),
            new BlockPos(17, 1, -13), new BlockPos(17, 1, -14), new BlockPos(24, DECK + 1, -14), new BlockPos(24, DECK + 1, -9),
            new BlockPos(23, DECK + 1, -9), new BlockPos(23, 1, -2), new BlockPos(20, 1, -2));
    /** On one floor through the tower. */
    private static final List<BlockPos> TO_TERRACE = List.of(new BlockPos(4, 1, -12), new BlockPos(21, 1, -12), new BlockPos(21, 1, 5));
    private static final List<BlockPos> TO_WALL = List.of(new BlockPos(-6, 1, -11), new BlockPos(-9, 1, -11), new BlockPos(-9, 1, -13), new BlockPos(0, 8, -13));
    /** Long enough that monsters would have appeared somewhere in the dark, with the player as far away as they need. */
    private static final int NIGHT = 600;

    private LumbridgeCastleTests() {
    }

    static void generates(QaContext q) {
        LumbridgeCastle castle = q.server(() -> LumbridgeCastle.find(GielinorMap.level(q)));
        q.note("the castle is at " + castle.spot() + ", turned by " + castle.rotation());
        try (GielinorChunks land = GielinorChunks.ticking(q, castle.spot(), 48)) {
            q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                isWhole(q, level, castle);
                standsOnGround(level, castle);
                hasOresBelow(q, level, castle.box());
                overlooksTheRiver(q, level, castle);
                hasDetails(level, castle);
                holdsLoot(q, level, castle, SMITHY_CHEST, "smithy");
                holdsLoot(q, level, castle, CHAPEL_CHEST, "chapel");
                canBeWalked(level, castle);
                walks(level, castle, TO_RIVER);
                walks(level, castle, TO_TERRACE);
                walks(level, castle, TO_WALL);
                LumbridgePockets.check(q, level, List.of(castle.box()), castle.at(ARRIVAL), castle.at(0, WATER, 0).getY(), castle::local);
                keepsMonstersAway(level, castle);
            });
        }
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            staysSafe(q, castle);
            pictures(q, visit, castle);
        }
    }

    /** Compares it with its template: nothing of the land has dug into it, and only grass and flowers have grown on its lawns. */
    private static void isWhole(QaContext q, ServerLevel level, LumbridgeCastle castle) {
        StructureTemplate template = level.getStructureManager().getOrCreate(WildycraftMod.id("lumbridge_castle/castle"));
        ServerLevel elsewhere = q.level();
        template.placeInWorld(elsewhere, COPY, COPY, new StructurePlaceSettings().setRotation(castle.rotation()), RandomSource.create(1), QUIET);
        BlockPos shift = castle.piece().getPosition().subtract(COPY);
        Map<String, Integer> wrong = new TreeMap<>();
        int count = 0;
        BoundingBox box = castle.box();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockPos copied = pos.subtract(shift);
            BlockState wanted = elsewhere.getBlockState(copied);
            elsewhere.setBlock(copied, Blocks.AIR.defaultBlockState(), QUIET);
            BlockState found = level.getBlockState(pos);
            count += wanted.isAir() ? 0 : 1;
            // Its own tree is in the template, so any other log is of one that has grown there.
            boolean isRight = wanted.isAir() ? !found.is(BlockTags.LOGS) : wanted.is(Blocks.JIGSAW) || found.is(wanted.getBlock());
            if (!isRight && !(pos.getY() < LumbridgeSite.SURFACE && isBedOfRiver(wanted, found))) {
                wrong.merge(QaContext.id(wanted) + " is " + QaContext.id(found), 1, Integer::sum);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(-16, 1, -13, 21, 7, 13)) {
            BlockPos here = castle.at(pos);
            BlockState found = level.getBlockState(here);
            QaContext.check(found.getFluidState().isEmpty(), QaContext.id(found) + " in the castle at " + pos.toShortString());
        }
        QaContext.check(count > BLOCKS, "the template has only " + count + " blocks");
        QaContext.check(wrong.isEmpty(), "the castle is not whole: " + wrong);
    }

    /** The earth inside of the quay, where the river of a chunk beside it can put its sand, clay and gravel. Nobody sees that. */
    private static boolean isBedOfRiver(BlockState wanted, BlockState found) {
        return wanted.is(Blocks.DIRT) && (found.is(Blocks.SAND) || found.is(Blocks.CLAY) || found.is(Blocks.GRAVEL));
    }

    /** Whatever its lowest layer has goes on down to the ground, of the castle's own materials. */
    private static void standsOnGround(ServerLevel level, LumbridgeCastle castle) {
        BoundingBox box = castle.box();
        for (BlockPos column : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.minY(), box.maxZ())) {
            if (!GroundBlocks.isSolid(level.getBlockState(column))) {
                continue;
            }
            BlockPos.MutableBlockPos pos = column.mutable();
            int depth = 0;
            BlockState below = level.getBlockState(pos.move(Direction.DOWN));
            while (depth < FOUNDATION && !isBed(below)) {
                QaContext.check(GroundBlocks.isSolid(below), "the castle hangs over " + QaContext.id(below) + " at " + pos.toShortString());
                QaContext.check(!below.is(Blocks.BLACKSTONE), "blackstone below the castle at " + pos.toShortString());
                below = level.getBlockState(pos.move(Direction.DOWN));
                depth++;
            }
        }
    }

    /** Veins keep off a structure, but not all the way down. */
    static void hasOresBelow(QaContext q, ServerLevel level, BoundingBox box) {
        Map<String, Integer> ores = new TreeMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), level.dimensionType().minY(), box.minZ(), box.maxX(), box.minY() - ORES_BELOW, box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.COAL_ORE) || state.is(Blocks.IRON_ORE) || state.is(Blocks.COPPER_ORE)) {
                ores.merge(QaContext.id(state), 1, Integer::sum);
            }
        }
        q.note("below it: " + ores);
        QaContext.equal(ores.size(), 3, "kinds of coal, iron and copper ore below the structure, " + ores);
    }

    private static boolean isBed(BlockState state) {
        return GroundBlocks.isEarth(state) && !state.is(Blocks.COBBLESTONE) && !state.is(Blocks.MOSSY_COBBLESTONE);
    }

    /** The river goes on below the landing and before it, and the drain is open. */
    private static void overlooksTheRiver(QaContext q, ServerLevel level, LumbridgeCastle castle) {
        int below = 0;
        for (BlockPos pos : BlockPos.betweenClosed(23, DECK, -17, 25, DECK, -9)) {
            BlockPos boards = castle.at(pos);
            BlockState deck = level.getBlockState(boards);
            QaContext.check(deck.is(Blocks.SPRUCE_SLAB) || deck.is(Blocks.SPRUCE_LOG), QaContext.id(deck) + " in the landing");
            below += level.getBlockState(boards.below()).getFluidState().is(FluidTags.WATER) ? 1 : 0;
        }
        int river = 0;
        while (river < 64 && level.getBlockState(castle.at(26 + river, WATER, -12)).getFluidState().is(FluidTags.WATER)) {
            river++;
        }
        q.note("water below " + below + " of the landing's 27 columns, and " + river + " blocks of river beyond");
        QaContext.check(below >= 15 && river >= 10, "too little water at the landing: below " + below + " columns, and " + river + " blocks beyond");
        for (int z = 3; z <= 5; z++) {
            BlockState bars = level.getBlockState(castle.at(22, WATER, z));
            QaContext.check(bars.is(Blocks.IRON_BARS) && bars.getValue(BlockStateProperties.WATERLOGGED), "the drain has " + bars);
        }
    }

    /**
     * The template and its copy come from the same file, so {@link #isWhole} cannot tell whether the game understood everything in that. These are the
     * blocks that have changed their names or how they are stored, and those that players come for.
     */
    private static void hasDetails(ServerLevel level, LumbridgeCastle castle) {
        Map<Block, Integer> counts = new HashMap<>();
        List<String> cloths = new ArrayList<>();
        BoundingBox box = castle.box();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            LumbridgeStairs.check(level, pos, state);
            counts.merge(state.getBlock(), 1, Integer::sum);
            QaContext.check(!state.is(BlockTags.BEDS) && !state.is(Blocks.SPAWNER) && !state.is(Blocks.JIGSAW), QaContext.id(state) + " in the castle");
            if (state.is(CHAIN)) {
                QaContext.equal(state.getValue(BlockStateProperties.AXIS), Direction.Axis.Y, "how the chain at " + pos.toShortString() + " hangs");
            }
            if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
                List<String> cloth = QaCompat.patterns(banner);
                cloths.add(QaContext.id(state));
                QaContext.equal(cloth, state.is(Blocks.WHITE_WALL_BANNER) ? BLUE_ON_WHITE : GOLD_ON_BLUE, "the cloth at " + pos.toShortString());
            }
        }
        QaContext.equal(counts.get(CHAIN), CHAINS, "chains");
        QaContext.equal(cloths.stream().filter("minecraft:blue_wall_banner"::equals).count(), 8L, "blue banners on walls");
        QaContext.equal(cloths.stream().filter("minecraft:blue_banner"::equals).count(), 2L, "flags");
        QaContext.equal(cloths.size(), 11, "banners");
        QaContext.equal(counts.get(Blocks.FURNACE), 2, "furnaces");
        QaContext.equal(counts.get(Blocks.CHEST), 2, "chests");
        QaContext.check(counts.containsKey(Blocks.ANVIL) && counts.containsKey(Blocks.CRAFTING_TABLE), "no anvil or crafting table");
        BlockState altar = level.getBlockState(castle.at(ALTAR));
        QaContext.equal(QaContext.id(altar), "wildycraft:oak_prayer_altar", "the altar");
        QaContext.equal(altar.getValue(HorizontalDirectionalBlock.FACING), castle.rotation().rotate(Direction.WEST), "where the altar faces");
        BlockState gate = level.getBlockState(castle.at(-20, 9, 0));
        QaContext.equal(gate.getValue(HorizontalDirectionalBlock.FACING), castle.site().river().getOpposite(), "where the banner over the gate faces");
        star(level, castle);
    }

    /** Four thin points of gold on blue, with blue above the highest and below the lowest. */
    private static void star(ServerLevel level, LumbridgeCastle castle) {
        List<String> star = List.of(".......", ".......", "...#...", "..###..", ".#####.", "..###..", "...#...");
        for (int i = 0; i < 49; i++) {
            BlockPos place = new BlockPos(16, 17 - i / 7, i % 7 - 3);
            boolean gold = star.get(i / 7).charAt(i % 7) == '#';
            BlockState front = level.getBlockState(castle.at(place));
            QaContext.equal(front.is(Blocks.BAMBOO_PLANKS) || front.is(Blocks.BAMBOO_SLAB), gold, "gold at " + place.toShortString());
            QaContext.check(level.getBlockState(castle.at(place.east())).is(Blocks.BLUE_WOOL), "no blue behind " + place.toShortString());
        }
    }

    private static void holdsLoot(QaContext q, ServerLevel level, LumbridgeCastle castle, BlockPos place, String name) throws ReflectiveOperationException {
        QaContext.check(level.getBlockEntity(castle.at(place)) instanceof ChestBlockEntity, "no chest in the " + name);
        if (level.getBlockEntity(castle.at(place)) instanceof ChestBlockEntity chest) {
            QaContext.equal(QaCompat.lootTable(chest), "wildycraft:chests/lumbridge_castle_" + name, "the loot of the " + name);
            List<String> stacks = new ArrayList<>();
            for (int i = 0; i < chest.getContainerSize(); i++) {
                // Looking into it fills it.
                if (!chest.getItem(i).isEmpty()) {
                    stacks.add(QaContext.describe(chest.getItem(i)));
                }
            }
            q.note("in the " + name + "'s chest: " + stacks);
            QaContext.check(stacks.size() >= 2, "only " + stacks + " in the " + name + "'s chest");
        }
    }

    /** From the gate one gets to all that is worth it, down to the river. */
    private static void canBeWalked(ServerLevel level, LumbridgeCastle castle) {
        Set<BlockPos> seen = ChaosTempleTests.reached(level, castle.box(), castle.at(GATE));
        Map<String, BlockPos> places = Map.of("the court", ARRIVAL, "the altar", ALTAR.west(), "the chapel's chest", CHAPEL_CHEST.west(), "the smithy's chest",
                SMITHY_CHEST.east(), "the anvil", new BlockPos(-6, 1, 9), "the walk on the wall", new BlockPos(0, 8, -13), "the landing", new BlockPos(24, DECK + 1, -11),
                "the terrace", new BlockPos(20, 1, 0));
        places.forEach((name, place) -> QaContext.check(seen.contains(castle.at(place)), "no way from the gate to " + name));
        // Nothing narrows the way past the steps to the wall and along the keep.
        BlockPos.betweenClosedStream(-7, 1, -12, 2, 3, -11).forEach(pos -> isFree(level, castle, pos));
        BlockPos.betweenClosedStream(2, 1, -14, 14, 3, -12).forEach(pos -> isFree(level, castle, pos));
    }

    private static void isFree(ServerLevel level, LumbridgeCastle castle, BlockPos pos) {
        BlockState state = level.getBlockState(castle.at(pos));
        QaContext.check(state.getCollisionShape(level, castle.at(pos)).isEmpty(), QaContext.id(state) + " in the alley at " + pos.toShortString());
    }

    /** There and back with the game's own step-up collision and a player-width walker, never spawned in the world. No jumping or swimming. */
    private static void walks(ServerLevel level, LumbridgeCastle castle, List<BlockPos> places) {
        Entity walker = new Zombie(level);
        List<BlockPos> route = places.stream().map(castle::at).toList();
        walker.setPos(Vec3.atBottomCenterOf(route.get(0)));
        walker.setOnGround(true);
        for (int i = 1; i < route.size(); i++) {
            walk(walker, route.get(i));
        }
        for (int i = route.size() - 2; i >= 0; i--) {
            walk(walker, route.get(i));
        }
    }

    private static void walk(Entity walker, BlockPos end) {
        Vec3 target = Vec3.atBottomCenterOf(end);
        Vec3 delta = target.subtract(walker.position());
        int steps = (int) Math.round(delta.horizontalDistance() * 5);
        QaContext.check(steps > 0 && steps <= 100, "unexpected walk to " + end);
        Vec3 stride = new Vec3(delta.x / steps, -0.6, delta.z / steps);
        for (int i = 0; i < steps; i++) {
            walker.move(MoverType.SELF, stride);
            QaContext.check(walker.onGround() && !walker.isInWater(), "lost footing at " + walker.position());
        }
        QaContext.check(walker.position().distanceTo(target) < 0.01, "stuck at " + walker.position() + " walking to " + end);
    }

    private static void keepsMonstersAway(ServerLevel level, LumbridgeCastle castle) {
        for (BlockPos place : List.of(ARRIVAL, ALTAR, SMITHY_CHEST, new BlockPos(24, WATER, -11), new BlockPos(-22, 1, 19), new BlockPos(-30, 1, 0))) {
            BlockPos pos = castle.at(place);
            QaContext.check(level.getChunkSource().getGenerator().getMobsAt(level.getBiome(pos), level.structureManager(), MobCategory.MONSTER, pos).isEmpty(),
                    "monsters may appear at " + place.toShortString());
        }
    }

    /** A night with monsters, watched from the other side of the river. */
    private static void staysSafe(QaContext q, LumbridgeCastle castle) {
        Difficulty original = q.server(() -> q.level().getDifficulty());
        Vec3 watch = castle.point(new Vec3(66, 40, 0));
        int cx = (int) Math.floor(watch.x) >> 4;
        int cz = (int) Math.floor(watch.z) >> 4;
        try {
            // Flies there, and still does in creative mode, which monsters need. Whoever falls while the land loads never gets to that place.
            q.unattended(() -> {
                LumbridgeBridgeTests.enterWithoutRendering(q, watch);
                q.waitServer("chunks around the castle to load", 6_000, () -> chunksLoaded(GielinorMap.level(q), cx, cz, VIEW));
                q.gameMode(GameType.CREATIVE);
                q.cmd("time set 18000");
                q.gameRule("doMobSpawning", true);
                EquipmentTests.difficulty(q, Difficulty.NORMAL);
                q.ticks(NIGHT);
            });
            int[] found = q.server(() -> {
                ServerLevel level = GielinorMap.level(q);
                AABB inside = AABB.of(castle.box());
                return new int[] {level.getEntities((Entity) null, inside, entity -> entity instanceof Enemy).size(),
                    level.getEntities((Entity) null, inside.inflate(100), entity -> entity instanceof Enemy).size()};
            });
            q.note(found[0] + " monsters in the castle after a night, and " + (found[1] - found[0]) + " around it");
            QaContext.equal(found[0], 0, "monsters in the castle");
            QaContext.check(found[1] > 0, "no monsters appeared around the castle either");
        } finally {
            q.gameRule("doMobSpawning", false);
            EquipmentTests.difficulty(q, original);
            q.cmd("time set 1000");
        }
    }

    private static boolean chunksLoaded(ServerLevel level, int cx, int cz, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz < radius * radius - radius && level.getChunkSource().getChunkNow(cx + dx, cz + dz) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void pictures(QaContext q, GielinorVisit visit, LumbridgeCastle castle) {
        try {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            q.cmd("time set 5000");
            shot(q, visit, castle, "river", new Vec3(45, 19, 36), new Vec3(1, 7.5, -1));
            shot(q, visit, castle, "altar", new Vec3(8.2, 7.2, 1.7), new Vec3(17, 9.7, 0.4));
            if (q.pictures()) {
                shot(q, visit, castle, "entrance", new Vec3(0.55, 3.62, 0.5), new Vec3(5.5, 4.6, 0.5));
                shot(q, visit, castle, "stairs", new Vec3(-10.5, 2.62, -6.5), new Vec3(-2, 3.4, -12.5));
                shot(q, visit, castle, "alley", new Vec3(-1.2, 2.62, -7), new Vec3(4.2, 2.7, -12.6));
                shot(q, visit, castle, "alley_arch", new Vec3(7.5, 2.62, -12.6), new Vec3(16.5, 3.1, -12.9));
                shot(q, visit, castle, "water_gate", new Vec3(17.2, 2.62, -11.9), new Vec3(22, -1.2, -15));
                shot(q, visit, castle, "water_gate_up", new Vec3(25.2, -2.38, -13.6), new Vec3(18, 0.4, -14.6));
                shot(q, visit, castle, "windows", new Vec3(-3.4, 15.4, -1.2), new Vec3(4.5, 14, -2));
                shot(q, visit, castle, "gable", new Vec3(11.1, 22.62, 14.4), new Vec3(11.5, 22.35, 8.5));
                shot(q, visit, castle, "tower_foot", new Vec3(22.8, 6.8, 21), new Vec3(21.1, 1.5, 18.2));
                shot(q, visit, castle, "chapel", new Vec3(5.4, 4.62, 0.5), new Vec3(17, 8.2, 0.5));
                shot(q, visit, castle, "gate", new Vec3(-49, 7, 9), new Vec3(-4, 10.5, -0.5));
                shot(q, visit, castle, "arrival", new Vec3(-4.5, 2.62, 0.5), new Vec3(4, 6, 0.5));
                shot(q, visit, castle, "court", new Vec3(-11.6, 9.4, 6), new Vec3(4, 8.6, -1.4));
                shot(q, visit, castle, "smithy", new Vec3(-3.5, 3.4, 3.5), new Vec3(-7, 2, 12));
                shot(q, visit, castle, "quay", new Vec3(40, 5, -31), new Vec3(13, 11, -3));
                shot(q, visit, castle, "waterline", new Vec3(35, -1.5, 9), new Vec3(22, -3, -4));
                shot(q, visit, castle, "aisle", new Vec3(8.6, 4.62, 6.35), new Vec3(16.5, 3.8, 6.8));
                shot(q, visit, castle, "terrace_way", new Vec3(16.8, 2.62, -11.9), new Vec3(21.5, 2, -11.5));
                shot(q, visit, castle, "terrace", new Vec3(31.8, 11.2, -16.6), new Vec3(21, 0, -2.5));
                shot(q, visit, castle, "landing", new Vec3(33, -2.5, -21), new Vec3(24, -4.5, -11));
                shot(q, visit, castle, "above", new Vec3(-1, 62, 0.5), new Vec3(2, 0, 0.5));
            }
        } finally {
            q.cmd("time set 1000");
        }
    }

    private static void shot(QaContext q, GielinorVisit visit, LumbridgeCastle castle, String name, Vec3 eye, Vec3 target) {
        look(visit, castle, eye, target);
        q.ticks(20);
        q.screenshot("lumbridge_castle-" + name + ".png");
    }

    /** Looks from the eyes of someone at one point to another. */
    private static void look(GielinorVisit visit, LumbridgeCastle castle, Vec3 eye, Vec3 target) {
        Vec3 from = castle.point(eye);
        Vec3 way = castle.point(target).subtract(from);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        double pitch = -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        visit.go(from.x, from.y - 1.62, from.z, (float) yaw, (float) pitch);
    }
}
