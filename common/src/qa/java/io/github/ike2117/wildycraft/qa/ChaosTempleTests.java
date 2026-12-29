package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.StructureGuards;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The ruined chaos temples of the Wilderness: where they stand, that the land leaves them whole, and who guards them. */
final class ChaosTempleTests {
    private static final int VIEW = 8;
    /** So many temples are looked at block by block. */
    private static final int VISITED = 3;
    /** Of the places that chance picks inside the Wilderness, at least one in so many has to have ground for a temple. */
    private static final int ONE_IN = 2;
    /** Where a second copy is put to compare with, far above the Overworld's test arena. */
    private static final BlockPos COPY = new BlockPos(64, 120, 64);
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int AROUND = 4;
    private static final BlockPos ALTAR = new BlockPos(0, 4, -6);
    private static final BlockPos CHEST = new BlockPos(5, 2, -7);
    /** Longer than all guards need to come while nobody is inside, and than one needs to come back to somebody who is. */
    private static final int ARRIVAL = 10 * StructureGuards.PULSE;
    private static final int RESPAWN = StructureGuards.PULSE * StructureGuards.PULSES_PER_RESPAWN;

    private ChaosTempleTests() {
    }

    static void generates(QaContext q) {
        List<ChaosTemple> temples = q.server(() -> ChaosTemple.all(GielinorMap.level(q)));
        int chosen = q.server(() -> inWilderness(GielinorMap.level(q)));
        q.note(temples.size() + " temples at " + chosen + " places in the Wilderness: " + temples.stream().map(each -> each.spot() + " "
                + each.rotation()).toList());
        QaContext.check(temples.size() >= VISITED && temples.size() * ONE_IN >= chosen, "only " + temples.size() + " temples at " + chosen + " places");
        for (ChaosTemple temple : temples.subList(0, VISITED)) {
            try (GielinorChunks land = GielinorChunks.finished(q, temple.spot(), 40)) {
                q.server(() -> {
                    isWhole(q, GielinorMap.level(q), temple);
                    standsOnGround(q, GielinorMap.level(q), temple);
                    hasAltar(GielinorMap.level(q), temple);
                    holdsLoot(q, GielinorMap.level(q), temple);
                    canBeWalked(GielinorMap.level(q), temple);
                });
            }
        }
        pictures(q, temples.get(0));
    }

    private static int inWilderness(ServerLevel level) {
        int count = 0;
        for (ChunkPos chunk : ChaosTemple.chosen(level)) {
            count += level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(chunk.getMiddleBlockX()), 16,
                    QuartPos.fromBlock(chunk.getMiddleBlockZ()), level.getChunkSource().randomState().sampler()).is(GielinorBiome.WILDERNESS.key()) ? 1 : 0;
        }
        return count;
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
            boolean filled = elsewhere.getBlockState(here.subtract(shift)).isAir() && !level.getBlockState(here).isAir();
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

    private static void holdsLoot(QaContext q, ServerLevel level, ChaosTemple temple) {
        BlockPos pos = temple.at(CHEST.getX(), CHEST.getY(), CHEST.getZ());
        QaContext.check(level.getBlockEntity(pos) instanceof ChestBlockEntity, "no chest at " + pos.toShortString());
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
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
        Set<BlockPos> seen = new HashSet<>();
        Queue<BlockPos> next = new ArrayDeque<>(List.of(temple.at(0, 1, 13)));
        for (int i = 0; i < 4000 && !next.isEmpty(); i++) {
            BlockPos from = next.remove();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -2; up--) {
                    BlockPos to = from.relative(side).above(up);
                    if (temple.box().isInside(to) && canStand(level, to) && seen.add(to)) {
                        next.add(to);
                    }
                }
            }
        }
        QaContext.check(seen.contains(temple.at(0, 3, -4)) || seen.contains(temple.at(0, 4, -5)), "no way to the altar of " + temple.spot());
        QaContext.check(seen.contains(temple.at(5, 2, -6)), "no way to the chest of " + temple.spot());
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
            if (q.spec.pictures()) {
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
        temple.look(visit, eye, target);
        q.ticks(20);
        q.screenshot(name);
    }

    // ---- Guards ----

    static void guards(QaContext q) {
        ChaosTemple temple = q.server(() -> ChaosTemple.closest(GielinorMap.level(q)));
        Difficulty original = q.server(() -> q.level().getDifficulty());
        try (GielinorVisit visit = new GielinorVisit(q, VIEW)) {
            temple.look(visit, new Vec3(0.5, 4, 40), new Vec3(0.5, 4, 0));
            EquipmentTests.difficulty(q, Difficulty.NORMAL);
            q.ticks(ARRIVAL);
            QaContext.equal(alive(q, temple), 0, "guards while the game rule keeps mobs away");
            q.gameRule("doMobSpawning", true);
            // The game only looks at the rule for its own monsters when this changes.
            EquipmentTests.difficulty(q, Difficulty.NORMAL);
            long began = now(q);
            q.waitServer("the guards", ARRIVAL, () -> found(q, temple).size() >= StructureGuards.ALIVE);
            q.note("all " + StructureGuards.ALIVE + " there after " + (now(q) - began) + " ticks");
            temple.look(visit, new Vec3(0.5, 3.62, 9), new Vec3(0.5, 3.4, -8));
            q.view(CameraType.FIRST_PERSON, true);
            q.screenshot("chaos_temple-guards.png");
            temple.look(visit, new Vec3(19, 10, 25), new Vec3(0.5, 6, -1));
            q.screenshot("chaos_temple-guards_exterior.png");
            temple.look(visit, new Vec3(0.5, 3.62, 3), new Vec3(0.5, 3.4, -8));
            comeBack(q, visit, temple);
            stayInBounds(q, temple);
            keepAway(q, temple);
            QaSuite.reopenWorld(q);
            EquipmentTests.difficulty(q, Difficulty.NORMAL);
            kill(q, temple);
            q.waitServer("a guard in the world that was opened again", 3 * RESPAWN, () -> !found(q, temple).isEmpty());
        } finally {
            q.gameRule("doMobSpawning", false);
            EquipmentTests.difficulty(q, original);
        }
    }

    /** With a player inside, one after the other. Once the player has left, soon all of them. */
    private static void comeBack(QaContext q, GielinorVisit visit, ChaosTemple temple) {
        kill(q, temple);
        QaContext.equal(alive(q, temple), 0, "guards after all have been killed");
        q.ticks(6 * RESPAWN);
        int back = alive(q, temple);
        q.note(back + " came back in " + 6 * RESPAWN + " ticks with a player inside");
        QaContext.check(back >= 5 && back <= 7, back + " guards came back");
        temple.look(visit, new Vec3(0.5, 4, 40), new Vec3(0.5, 4, 0));
        q.waitServer("all guards again after the player has left", 3 * RESPAWN, () -> found(q, temple).size() >= StructureGuards.ALIVE);
        temple.look(visit, new Vec3(0.5, 3.62, 3), new Vec3(0.5, 3.4, -8));
        q.ticks(4 * RESPAWN);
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
        q.ticks(3 * RESPAWN);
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
}
