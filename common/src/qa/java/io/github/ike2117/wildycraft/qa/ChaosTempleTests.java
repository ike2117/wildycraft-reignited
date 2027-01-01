package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.StructureGuards;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The ruined chaos temples of the Wilderness: where they stand, that the land leaves them whole, and who guards them. */
final class ChaosTempleTests {
    private static final int VIEW = 8;
    /** So many temples are looked at block by block. */
    private static final int VISITED = 3;
    /** On as much of the Wilderness as one has on average. It is meant to be 0.4, so many of them have none. */
    private static final double FEWEST = 0.1;
    private static final double MOST = 1;
    private static final int PLACES = 25;
    /** What the ground may differ by: 6 blocks where it was looked at, and a little more in between. */
    private static final int UNEVEN = 8;
    /** In squares of the grid. */
    private static final int LOCATE_RADIUS = 4;
    /** The wiki says that /locate leads to some 40 blocks from a temple. */
    private static final int LOCATED = 40;
    private static final int CHAINS = 8;
    private static final int BANNERS = 5;
    private static final List<String> CLOTH = List.of("gradient_up/black", "gradient_up/black", "skull/black", "triangles_bottom/black");
    //? if >=26.1 {
    private static final Block CHAIN = Blocks.IRON_CHAIN;
    //?} else {
    /*private static final Block CHAIN = Blocks.CHAIN;
    *///?}
    /** Where a second copy is put to compare with, far above the Overworld's test arena. */
    private static final BlockPos COPY = new BlockPos(64, 120, 64);
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int AROUND = 4;
    private static final BlockPos ALTAR = new BlockPos(0, 4, -6);
    private static final BlockPos CHEST = new BlockPos(5, 2, -7);
    /** Longer than all guards need to come while nobody is inside, and than one needs to come back to somebody who is. */
    private static final int ARRIVAL = 10 * StructureGuards.PULSE;
    private static final int RESPAWN = StructureGuards.PULSE * StructureGuards.PULSES_PER_RESPAWN;
    private static final Vec3 INSIDE = new Vec3(0.5, 3.62, 3);
    private static final Vec3 ALTAR_SIDE = new Vec3(0.5, 3.4, -8);
    private static final Vec3 OUTSIDE = new Vec3(0.5, 4, 40);
    /** So many guards are put so far from the walls, where they still count, and the player so far from those on the other side. */
    private static final int STRAYS = 4;
    private static final int STRAY = 21;
    private static final int SOUTH = 32;
    /** So far behind its southern wall the nave begins. */
    private static final int NAVE = 6;

    private ChaosTempleTests() {
    }

    static void generates(QaContext q) {
        List<ChaosTemple> temples = q.server(() -> ChaosTemple.all(GielinorMap.level(q)));
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            areFrequent(q, level, temples);
            temples.forEach(temple -> fitsItsPlace(level, temple));
            temples.subList(0, VISITED).forEach(temple -> isLocated(level, temples, temple));
            guardsAreBounded(level);
        });
        for (ChaosTemple temple : temples.subList(0, VISITED)) {
            try (GielinorChunks land = GielinorChunks.finished(q, temple.spot(), 40)) {
                q.server(() -> {
                    isWhole(q, GielinorMap.level(q), temple);
                    hasDetails(GielinorMap.level(q), temple);
                    standsOnGround(q, GielinorMap.level(q), temple);
                    LumbridgeCastleTests.hasOresBelow(q, GielinorMap.level(q), temple.box());
                    hasAltar(GielinorMap.level(q), temple);
                    holdsLoot(q, GielinorMap.level(q), temple);
                    canBeWalked(GielinorMap.level(q), temple);
                });
            }
        }
        pictures(q, temples.get(0));
    }

    /**
     * Temples are rare. One whose place lies beyond the border but found ground inside does not count.
     */
    private static void areFrequent(QaContext q, ServerLevel level, List<ChaosTemple> temples) {
        Set<ChunkPos> inside = ChaosTemple.chosen(level).stream()
                .filter(chunk -> WildernessLandmark.isWilderness(level, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ())).collect(Collectors.toSet());
        long own = temples.stream().filter(temple -> inside.contains(temple.origin())).count();
        double rate = own * WildernessLandmark.placesOnOne(WildernessLandmark.spacing(level, WildernessLandmark.Kind.OBELISK)) / inside.size();
        q.note(own + " temples at " + inside.size() + " places in the Wilderness, which is " + rate + " on one of them, and " + (temples.size() - own) + " from beyond its border: "
                + temples.stream().map(each -> each.spot() + " " + each.rotation()).toList());
        QaContext.check(inside.size() >= PLACES && rate >= FEWEST && rate <= MOST,
                own + " temples at " + inside.size() + " places");
    }

    /** All of it is in the Wilderness and close to where chance wanted it, on ground that was level before anything was built. */
    private static void fitsItsPlace(ServerLevel level, ChaosTemple temple) {
        BoundingBox box = temple.box();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        int outside = 0;
        for (int i = 0; i < 9; i++) {
            int x = box.minX() + i % 3 * (box.getXSpan() - 1) / 2;
            int z = box.minZ() + i / 3 * (box.getZSpan() - 1) / 2;
            boolean isInside = ChaosTemple.isWilderness(level, x, z);
            QaContext.check(isInside || i != 4, "the middle of the temple at " + temple.spot() + " is outside the Wilderness");
            outside += isInside ? 0 : 1;
            int height = level.getChunkSource().getGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level,
                    level.getChunkSource().randomState());
            lowest = Math.min(lowest, height);
            highest = Math.max(highest, height);
        }
        // Its place is looked at every 8 blocks, so a small patch of the next land may be in between, but only at its rim.
        QaContext.check(outside <= 1, "the temple at " + temple.spot() + " is not all in the Wilderness");
        QaContext.check(highest - lowest <= UNEVEN && box.minY() >= lowest - 1 && box.minY() <= highest + 1 && lowest > level.getSeaLevel(),
                "the temple at " + temple.spot() + " has its floor at " + box.minY() + ", on ground from " + lowest + " to " + highest);
        BlockPos middle = temple.at(0, 0, 4);
        QaContext.check(Math.abs(middle.getX() - temple.origin().getMiddleBlockX()) <= ChaosTemple.SEARCHED + 1
                && Math.abs(middle.getZ() - temple.origin().getMiddleBlockZ()) <= ChaosTemple.SEARCHED + 1, "the temple at " + temple.spot()
                + " is far from " + temple.origin());
    }

    /**
     * What /locate does. It gives the corner of the chunk that chance picked, and goes through the squares of the grid around a player. So it finds a
     * temple from its own square, but from inside a temple it may give another one that is farther away.
     */
    private static void isLocated(ServerLevel level, List<ChaosTemple> temples, ChaosTemple temple) {
        QaContext.equal(located(level, temples, temple.origin().getWorldPosition()), temple, "the temple in its own square");
        located(level, temples, temple.at(0, 0, 4));
    }

    private static ChaosTemple located(ServerLevel level, List<ChaosTemple> temples, BlockPos from) {
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(ChaosTemple.holder(level)), from,
                LOCATE_RADIUS, false);
        QaContext.check(found != null, "no temple is found from " + from.toShortString());
        BlockPos place = found.getFirst();
        ChunkPos chunk = new ChunkPos(place.getX() >> 4, place.getZ() >> 4);
        ChaosTemple temple = temples.stream().filter(each -> each.origin().equals(chunk)).findFirst().orElse(null);
        QaContext.check(temple != null, "there is no temple at " + place.toShortString());
        BoundingBox box = temple.box().inflatedBy(LOCATED);
        QaContext.check(box.isInside(place.getX(), box.minY(), place.getZ()), place.toShortString() + " is too far from the temple at " + temple.spot());
        return temple;
    }

    /** A data pack cannot let the guards search a tower of blocks or chunks far away for a floor. */
    private static void guardsAreBounded(ServerLevel level) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        JsonElement written = Structure.DIRECT_CODEC.encodeStart(ops, ChaosTemple.holder(level).value()).result().orElseThrow();
        QaContext.check(Structure.DIRECT_CODEC.parse(ops, written).result().isPresent(), "the temple cannot be read again: " + written);
        for (String corner : List.of("[17,5,2]", "[17,17,18]", "[64,5,18]", "[17,0,18]", "[17,2000000000,18]")) {
            JsonObject changed = written.deepCopy().getAsJsonObject();
            changed.getAsJsonObject("guards").add("to", JsonParser.parseString(corner));
            QaContext.check(Structure.DIRECT_CODEC.parse(ops, changed).result().isEmpty(), "guards may appear up to " + corner);
        }
    }

    /**
     * The template and its copy come from the same file, so {@link #isWhole} cannot tell whether the game understood everything in that. These are the
     * blocks that have changed their names or how they are stored.
     */
    private static void hasDetails(ServerLevel level, ChaosTemple temple) {
        int chains = 0;
        int banners = 0;
        BoundingBox box = temple.box();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (state.is(CHAIN)) {
                chains++;
                QaContext.equal(state.getValue(BlockStateProperties.AXIS), Direction.Axis.Y, "how the chain at " + pos.toShortString() + " hangs");
            }
            if (state.is(Blocks.RED_WALL_BANNER)) {
                banners++;
                QaContext.equal(state.getValue(HorizontalDirectionalBlock.FACING), temple.rotation().rotate(Direction.SOUTH), "where a banner faces");
                QaContext.check(level.getBlockEntity(pos) instanceof BannerBlockEntity, "a banner without its cloth at " + pos.toShortString());
                QaContext.equal(level.getBlockEntity(pos) instanceof BannerBlockEntity banner ? QaCompat.patterns(banner) : List.of(), CLOTH, "a banner");
            }
        }
        QaContext.equal(chains, CHAINS, "chains in the temple at " + temple.spot());
        QaContext.equal(banners, BANNERS, "banners in the temple at " + temple.spot());
    }

    /** Compares it with its template: nothing of the land has dug into it, and nothing has grown in it. */
    private static void isWhole(QaContext q, ServerLevel level, ChaosTemple temple) {
        StructureTemplate template = level.getStructureManager().getOrCreate(WildycraftMod.id("chaos_temple/nave"));
        ServerLevel elsewhere = q.level();
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(temple.rotation());
        template.placeInWorld(elsewhere, COPY, COPY, settings, RandomSource.create(1), QUIET);
        BlockPos shift = temple.at(0, 0, 0).subtract(StructureTemplate.transform(new BlockPos(11, 0, 10), Mirror.NONE,
                temple.rotation(), BlockPos.ZERO).offset(COPY));
        Map<String, Integer> wrong = new TreeMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(-6, 2, -8, 6, 15, 8)) {
            BlockPos here = temple.at(pos.getX(), pos.getY(), pos.getZ());
            BlockState found = level.getBlockState(here);
            // Close to a cold land snow falls in through the roof.
            boolean filled = elsewhere.getBlockState(here.subtract(shift)).isAir() && !found.isAir() && !found.is(Blocks.SNOW);
            QaContext.check(!filled, QaContext.id(level.getBlockState(here)) + " in the nave at " + pos.toShortString());
        }
        int count = 0;
        BoundingBox box = temple.box();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockPos copied = pos.subtract(shift);
            BlockState wanted = elsewhere.getBlockState(copied);
            elsewhere.setBlock(copied, Blocks.AIR.defaultBlockState(), QUIET);
            if (wanted.isAir() || wanted.is(Blocks.JIGSAW)) {
                continue;
            }
            count++;
            if (!level.getBlockState(pos).is(wanted.getBlock())) {
                wrong.merge(QaContext.id(wanted) + " is " + QaContext.id(level.getBlockState(pos)), 1, Integer::sum);
            }
        }
        QaContext.check(count > 1000, "the template has only " + count + " blocks");
        QaContext.check(wrong.isEmpty(), "the temple at " + temple.spot() + " is not whole: " + wrong);
    }

    private static void standsOnGround(QaContext q, ServerLevel level, ChaosTemple temple) {
        BoundingBox box = temple.box();
        int floor = box.minY();
        int higher = 0;
        int lower = 0;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX() - AROUND, floor, box.minZ() - AROUND, box.maxX() + AROUND, floor, box.maxZ() + AROUND)) {
            if (box.isInside(pos)) {
                boolean hangs = GroundBlocks.isSolid(level.getBlockState(pos)) && !GroundBlocks.isSolid(level.getBlockState(pos.below()));
                QaContext.check(!hangs, "the temple at " + temple.spot() + " hangs in the air at " + pos.toShortString());
                continue;
            }
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) - 1;
            BlockState ground = level.getBlockState(new BlockPos(pos.getX(), top, pos.getZ()));
            QaContext.check(!ground.is(BlockTags.LOGS) && !ground.is(Blocks.BONE_BLOCK) && !ground.is(Blocks.LAVA),
                    QaContext.id(ground) + " beside the temple at " + pos.toShortString());
            higher += top > floor + 2 ? 1 : 0;
            lower += top < floor - 2 ? 1 : 0;
        }
        q.note("at " + temple.spot() + " Y " + floor + ", " + higher + " columns around it are higher by more than 2 and " + lower + " lower");
        QaContext.check(higher + lower < 100, "the ground around the temple at " + temple.spot() + " is too uneven: " + higher + " and " + lower);
    }

    /** It faces the door and can be seen from the nave. */
    private static void hasAltar(ServerLevel level, ChaosTemple temple) {
        BlockPos pos = temple.at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ());
        BlockState altar = level.getBlockState(pos);
        QaContext.equal(QaContext.id(altar), "wildycraft:dark_prayer_altar", "the altar");
        QaContext.equal(altar.getValue(HorizontalDirectionalBlock.FACING), temple.rotation().rotate(Direction.SOUTH), "where the altar faces");
        QaContext.check(altar.getBlock().getExplosionResistance() >= Blocks.OBSIDIAN.getExplosionResistance(), "a blast can destroy the altar");
        QaContext.equal(QaContext.id(level.getBlockState(pos.below())), "wildycraft:smouldering_chiseled_forinthry_stone", "below the altar");
        for (int z = -4; z <= 3; z++) {
            for (double y = 3; y < 5; y += 0.5) {
                BlockPos between = temple.at(0, (int) y, z);
                QaContext.check(z < -3 || y < 4 || level.getBlockState(between).isAir(), "something hides the altar at " + between.toShortString());
            }
        }
    }

    private static void holdsLoot(QaContext q, ServerLevel level, ChaosTemple temple) throws ReflectiveOperationException {
        BlockPos pos = temple.at(CHEST.getX(), CHEST.getY(), CHEST.getZ());
        QaContext.check(level.getBlockEntity(pos) instanceof ChestBlockEntity, "no chest at " + pos.toShortString());
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            // Looking into it fills it.
            QaContext.equal(QaCompat.lootTable(chest), "wildycraft:chests/chaos_temple", "the loot of the chest");
            int stacks = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack stack = chest.getItem(i);
                stacks += stack.isEmpty() ? 0 : 1;
            }
            q.note(stacks + " stacks in its chest");
            QaContext.check(stacks >= 4, "only " + stacks + " stacks in the chest");
        }
    }

    /** From the path outside one gets to the altar and to the chest. */
    private static void canBeWalked(ServerLevel level, ChaosTemple temple) {
        Set<BlockPos> seen = reached(level, temple.box(), temple.at(0, 1, 13));
        QaContext.check(seen.contains(temple.at(0, 3, -4)) || seen.contains(temple.at(0, 4, -5)), "no way to the altar of " + temple.spot());
        QaContext.check(seen.contains(temple.at(5, 2, -6)), "no way to the chest of " + temple.spot());
    }

    /** Where one gets to in a structure from a place in it, by walking and jumping. */
    static Set<BlockPos> reached(ServerLevel level, BoundingBox box, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>();
        Queue<BlockPos> next = new ArrayDeque<>(List.of(start));
        for (int i = 0; i < 4000 && !next.isEmpty(); i++) {
            BlockPos from = next.remove();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -2; up--) {
                    BlockPos to = from.relative(side).above(up);
                    if (box.isInside(to) && canStand(level, to) && seen.add(to)) {
                        next.add(to);
                    }
                }
            }
        }
        return seen;
    }

    private static boolean canStand(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty() && level.noCollision(
                new AABB(pos.getX() + 0.2, pos.getY() + 0.51, pos.getZ() + 0.2, pos.getX() + 0.8, pos.getY() + 1.8, pos.getZ() + 0.8));
    }

    private static void pictures(QaContext q, ChaosTemple temple) {
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.SPECTATOR);
            q.view(CameraType.FIRST_PERSON, true);
            shot(q, visit, temple, "chaos_temple-exterior.png", new Vec3(19, 10, 25), new Vec3(0.5, 6, -1));
            if (q.pictures()) {
                shot(q, visit, temple, "chaos_temple-behind.png", new Vec3(17, 9, -27), new Vec3(0.5, 6.5, -3));
                shot(q, visit, temple, "chaos_temple-doorway.png", new Vec3(0.5, 3.12, 10.4), new Vec3(0.5, 4, -8));
                shot(q, visit, temple, "chaos_temple-nave.png", new Vec3(0.5, 3.62, 3.3), new Vec3(0.5, 3.4, -8));
                shot(q, visit, temple, "chaos_temple-altar.png", new Vec3(-0.6, 5.5, -1.7), new Vec3(1.2, 4.5, -7.2));
                shot(q, visit, temple, "chaos_temple-chest.png", new Vec3(4.6, 3.7, -2.2), new Vec3(5.5, 2.4, -7));
                shot(q, visit, temple, "chaos_temple-above.png", new Vec3(2, 40, 34), new Vec3(0.5, 0, 0));
            }
        }
    }

    private static void shot(QaContext q, GielinorVisit visit, ChaosTemple temple, String name, Vec3 eye, Vec3 target) {
        look(temple, visit, eye, target);
        q.ticks(20);
        q.screenshot(name);
    }

    // ---- Guards ----

    static void guards(QaContext q) {
        withGuards(q, (visit, temple) -> {
            look(temple, visit, OUTSIDE, new Vec3(0.5, 4, 0));
            EquipmentTests.difficulty(q, Difficulty.NORMAL);
            q.unattended(() -> q.ticks(ARRIVAL));
            QaContext.equal(alive(q, temple), 0, "guards while the game rule keeps mobs away");
            arrive(q, temple);
            look(temple, visit, new Vec3(0.5, 3.62, 9), new Vec3(0.5, 3.4, -8));
            q.view(CameraType.FIRST_PERSON, true);
            q.screenshot("chaos_temple-guards.png");
            look(temple, visit, new Vec3(19, 10, 25), new Vec3(0.5, 6, -1));
            q.screenshot("chaos_temple-guards_exterior.png");
            look(temple, visit, INSIDE, ALTAR_SIDE);
            comeBack(q, visit, temple);
            stayInBounds(q, temple);
            keepAway(q, temple);
        });
    }

    /**
     * Guards that are saved in chunks which are not loaded, or not yet, are not replaced: there are never more than there should be. Some have strayed
     * to the north. A player who sees little of the land opens the world in the south, where the nave is alive but those are not loaded.
     *
     * <p><b>Warning: of doubtful worth, as it is unreliable.</b> Now and then more guards are loaded than the setup expects, so it fails before it has
     * tested anything. A failure here does not by itself show a fault in the game, and a pass is weak evidence: run it again on its own.
     */
    static void guardsReturn(QaContext q) {
        withGuards(q, (visit, temple) -> {
            look(temple, visit, OUTSIDE, new Vec3(0.5, 4, 0));
            arrive(q, temple);
            BoundingBox box = temple.box();
            BlockPos strayed = new BlockPos(box.getCenter().getX(), 0, box.minZ() - STRAY);
            Set<UUID> before = q.server(() -> stray(q, temple, strayed));
            GielinorVisit.see(q, GielinorVisit.USUAL_VIEW);
            q.cmd(String.format(Locale.ROOT, "tp @s %d %d %d", box.getCenter().getX(), box.minY() + 5, box.maxZ() + SOUTH));
            QaSuite.reopenWorld(q);
            QaContext.equal(q.server(() -> q.level().getDifficulty()), Difficulty.NORMAL, "the difficulty of the world that was opened again");
            onlyThose(q, temple, before);
            isHalfLoaded(q, temple, strayed);
            GielinorVisit.see(q, VIEW);
            look(temple, visit, INSIDE, ALTAR_SIDE);
            onlyThose(q, temple, before);
            QaContext.equal(guards(q, temple, before), before, "the guards once all of them are loaded");
            kill(q, temple);
            q.unattended(() -> q.waitServer("a new guard in the world that was opened again", 3 * RESPAWN, () -> !found(q, temple).isEmpty()));
        });
    }

    /** Moves some guards away, and lets none move or be taken away by the game any more. */
    private static Set<UUID> stray(QaContext q, ChaosTemple temple, BlockPos to) {
        List<? extends Entity> guards = found(q, temple);
        guards.forEach(guard -> {
            if (guard instanceof Mob mob) {
                mob.setPersistenceRequired();
                mob.setNoAi(true);
            }
        });
        int y = GielinorMap.level(q).getHeight(Heightmap.Types.MOTION_BLOCKING, to.getX(), to.getZ());
        guards.subList(0, STRAYS).forEach(guard -> guard.teleportTo(to.getX() + 0.5, y, to.getZ() + 0.5));
        return ids(q, temple);
    }

    /** Otherwise the test would show nothing: new guards could appear in the nave, and those who strayed do not count yet. */
    private static void isHalfLoaded(QaContext q, ChaosTemple temple, BlockPos strayed) {
        int loaded = alive(q, temple);
        q.note(loaded + " guards are loaded from the south");
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            QaContext.check(level.isPositionEntityTicking(new BlockPos(temple.box().getCenter().getX(), temple.box().minY() + 2,
                    temple.box().maxZ() - NAVE)), "the nave is too far away for new guards");
            QaContext.check(level.getChunkSource().getChunkNow(strayed.getX() >> 4, strayed.getZ() >> 4) == null, "the guards who strayed are loaded");
        });
        QaContext.check(loaded > 0 && loaded <= StructureGuards.ALIVE - STRAYS,
                loaded + " guards are loaded from the south (setup check of an unreliable test: run it again on its own)");
    }

    /** Runs a test at the temple closest to the origin and puts everything back. */
    private static void withGuards(QaContext q, BiConsumer<GielinorVisit, ChaosTemple> test) {
        ChaosTemple temple = q.server(() -> ChaosTemple.closest(GielinorMap.level(q)));
        Difficulty original = q.server(() -> q.level().getDifficulty());
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            q.gameMode(GameType.CREATIVE);
            test.accept(visit, temple);
        } finally {
            GielinorVisit.see(q, GielinorVisit.USUAL_VIEW);
            q.gameRule("doMobSpawning", false);
            EquipmentTests.difficulty(q, original);
        }
    }

    private static void arrive(QaContext q, ChaosTemple temple) {
        q.gameRule("doMobSpawning", true);
        // The game only looks at the rule for its own monsters when this changes.
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        long began = now(q);
        q.unattended(() -> q.waitServer("the guards", ARRIVAL, () -> found(q, temple).size() >= StructureGuards.ALIVE));
        q.note("all " + StructureGuards.ALIVE + " there after " + (now(q) - began) + " ticks");
    }

    /** With a player inside, one after the other. Once the player has left, soon all of them. */
    private static void comeBack(QaContext q, GielinorVisit visit, ChaosTemple temple) {
        kill(q, temple);
        QaContext.equal(alive(q, temple), 0, "guards after all have been killed");
        q.unattended(() -> q.ticks(6 * RESPAWN));
        int back = alive(q, temple);
        q.note(back + " came back in " + 6 * RESPAWN + " ticks with a player inside");
        QaContext.check(back >= 5 && back <= 7, back + " guards came back");
        look(temple, visit, OUTSIDE, new Vec3(0.5, 4, 0));
        q.unattended(() -> q.waitServer("all guards again after the player has left", 3 * RESPAWN, () -> found(q, temple).size() >= StructureGuards.ALIVE));
        look(temple, visit, INSIDE, ALTAR_SIDE);
        q.unattended(() -> q.ticks(4 * RESPAWN));
    }

    /** Looks at every tick for long enough that some would have been replaced. */
    private static void onlyThose(QaContext q, ChaosTemple temple, Set<UUID> guards) {
        q.unattended(() -> {
            for (int i = 0; i < 3 * RESPAWN; i++) {
                q.ticks(1);
                Set<UUID> now = guards(q, temple, guards);
                QaContext.check(guards.containsAll(now), "after " + i + " ticks, " + now.stream().filter(id -> !guards.contains(id)).count()
                        + " guards are new among " + now.size());
            }
        });
    }

    /** Those that are known already, and all others in the temple, where new ones appear. The Wilderness has some of its own in the caves around it. */
    private static Set<UUID> guards(QaContext q, ChaosTemple temple, Set<UUID> known) {
        return q.server(() -> found(q, temple).stream().filter(each -> known.contains(each.getUUID()) || temple.box().isInside(each.blockPosition()))
                .map(Entity::getUUID).collect(Collectors.toSet()));
    }

    private static Set<UUID> ids(QaContext q, ChaosTemple temple) {
        return q.server(() -> found(q, temple).stream().map(Entity::getUUID).collect(Collectors.toSet()));
    }

    private static void stayInBounds(QaContext q, ChaosTemple temple) {
        List<String> others = q.server(() -> GielinorMap.level(q).getEntities((Entity) null, AABB.of(temple.box()),
                entity -> entity instanceof Enemy && entity.getType() != EntityType.WITHER_SKELETON).stream().map(entity -> entity.getType().toString()).toList());
        QaContext.check(others.isEmpty(), "other monsters in the temple: " + others);
        QaContext.check(q.server(() -> GielinorMap.level(q).getChunkSource().getGenerator().getMobsAt(GielinorMap.level(q).getBiome(temple.at(0, 2, 0)),
                GielinorMap.level(q).structureManager(), MobCategory.MONSTER, temple.at(0, 2, 0)).isEmpty()), "monsters of the Wilderness may appear in the temple");
        QaContext.equal(alive(q, temple), StructureGuards.ALIVE, "guards after a while");
        long inside = q.server(() -> found(q, temple).stream().filter(each -> temple.box().isInside(each.blockPosition())).count());
        q.note(inside + " of them inside after a while");
        QaContext.check(inside >= StructureGuards.ALIVE / 2, "only " + inside + " guards are inside");
    }

    private static void keepAway(QaContext q, ChaosTemple temple) {
        EquipmentTests.difficulty(q, Difficulty.PEACEFUL);
        q.unattended(() -> q.ticks(3 * RESPAWN));
        QaContext.equal(alive(q, temple), 0, "guards in a peaceful world");
    }

    private static void kill(QaContext q, ChaosTemple temple) {
        q.server(() -> found(q, temple).forEach(Entity::discard));
        q.ticks(1);
    }

    private static long now(QaContext q) {
        return q.server(() -> GielinorMap.level(q).getGameTime());
    }

    private static int alive(QaContext q, ChaosTemple temple) {
        return q.server(() -> found(q, temple).size());
    }

    private static List<? extends Entity> found(QaContext q, ChaosTemple temple) {
        return GielinorMap.level(q).getEntities(EntityType.WITHER_SKELETON, AABB.of(temple.box().inflatedBy(24)), Entity::isAlive);
    }

    /** Looks from the eyes of someone at one point of a temple to another. */
    private static void look(ChaosTemple temple, GielinorVisit visit, Vec3 eye, Vec3 target) {
        Vec3 from = temple.point(eye.x, eye.y, eye.z);
        Vec3 way = temple.point(target.x, target.y, target.z).subtract(from);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        double pitch = -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        visit.go(from.x, from.y - 1.62, from.z, (float) yaw, (float) pitch);
    }
}
