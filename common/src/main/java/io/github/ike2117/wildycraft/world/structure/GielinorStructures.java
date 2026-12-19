package io.github.ike2117.wildycraft.world.structure;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.world.LegacyTerrain;
import io.github.ike2117.wildycraft.world.structure.GielinorStructurePlanner.Placement;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.Direction;
//? if >=26.1 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
//?}

/**
 * The structures of 1.7.10 WorldGenHandler in Gielinor: Wilderness ruins, the Black Knights' Fortress, the Fremennik
 * village, the Dark Wizards' circle and tower, the lighthouse with its Dagannoth caves, the desert pyramid, the Slayer
 * Tower, volcanoes and Lunar Isle. {@link #decorateChunk} builds the part of every planned structure that falls in the
 * chunk under generation; {@link #placeDirect} builds a whole structure in a loaded level.
 */
public final class GielinorStructures {
    private static final int[] TOWER_X = {4, 10, 7, 1, 2, 2, 9, 9, 2, 2, 9, 9, 3, 3, 8, 8, 3, 3, 8, 8};
    private static final int[] TOWER_Y = {1, 1, 1, 1, 2, 2, 2, 2, 5, 5, 5, 5, 8, 8, 8, 8, 11, 11, 11, 11};
    private static final int[] TOWER_Z = {1, 7, 10, 4, 2, 9, 2, 9, 2, 9, 2, 9, 3, 8, 3, 8, 3, 8, 3, 8};

    private GielinorStructures() {
    }

    /**
     * Builds the parts of the structures planned around {@code chunk} that fall inside it. Every write stays inside
     * the chunk, so WorldGenRegion never sees a far-chunk write.
     */
    public static void decorateChunk(WorldGenLevel level, LegacyTerrain terrain, ChunkPos chunk) {
        GielinorStructurePlanner planner = GielinorStructurePlanner.forSeed(terrain.seed);
        int minX = chunk.getMinBlockX(), minZ = chunk.getMinBlockZ();
        StructureWriter writer = null;
        int fromX = Math.floorDiv(minX - GielinorStructurePlanner.REACH_MAX, 16);
        int toX = Math.floorDiv(minX + 15 - GielinorStructurePlanner.REACH_MIN, 16);
        int fromZ = Math.floorDiv(minZ - GielinorStructurePlanner.REACH_MAX, 16);
        int toZ = Math.floorDiv(minZ + 15 - GielinorStructurePlanner.REACH_MIN, 16);
        for (int ox = fromX; ox <= toX; ox++) {
            for (int oz = fromZ; oz <= toZ; oz++) {
                for (Placement placement : planner.plan(terrain, ox, oz)) {
                    if (!placement.intersects(minX, minZ, minX + 15, minZ + 15)) continue;
                    if (writer == null) writer = StructureWriter.clipped(level, chunk);
                    build(placement, writer);
                }
            }
        }
        if (writer != null) writer.finish();
    }

    /** Builds a whole structure at {@code origin} in a loaded level, unclipped (QA and testing). */
    public static void placeDirect(ServerLevel level, StructureKind kind, BlockPos origin, long seed) {
        StructureWriter writer = StructureWriter.direct(level);
        int size = kind == StructureKind.WILDERNESS_RUINS ? 3 + new Random(seed).nextInt(4) : 0;
        build(new Placement(kind, origin.getX(), origin.getY(), origin.getZ(), size, seed), writer);
        writer.finish();
    }

    /** Builds a planned structure through a writer. */
    public static void build(Placement p, StructureWriter w) {
        Random rand = new Random(p.seed());
        int x = p.x(), y = p.y(), z = p.z();
        switch (p.kind()) {
            case WILDERNESS_RUINS -> ruins(w, rand, x, y, z, p.param(), p.seed());
            case BLACK_KNIGHTS_FORTRESS -> schematic(w, "black_knights_fortress", x, y, z, p.seed());
            case FREMENNIK_VILLAGE -> FremennikVillage.generate(w, rand, x, y, z, p.seed());
            case DARK_WIZARDS_CIRCLE -> darkWizardsCircle(w, rand, x, y, z, p.seed());
            case DARK_WIZARDS_TOWER -> darkWizardsTower(w, rand, x, y, z, p.seed());
            case LIGHTHOUSE -> lighthouse(w, x, y, z, p.seed());
            case DESERT_PYRAMID -> pyramid(w, x, y, z, p.seed());
            case SLAYER_TOWER -> slayerTower(w, x, y, z, p.seed());
            case VOLCANO -> volcano(w, rand, x, y, z);
            case LUNAR_ISLE -> lunarIsle(w, rand, x, y, z, p.seed());
        }
    }

    // ---- WorldGenHandler.generateSurface: the Wilderness ruins -------------------------------------------------

    private static void ruins(StructureWriter w, Random random, int posX, int posY, int posZ, int size, long seed) {
        Block ash = ModBlocks.ASH.get();
        for (int j = 0; j < 7; j++) {
            int height = 2 + random.nextInt(4);
            for (int k = 0; k < height; k++) w.set(posX + j, posY + k, posZ, rubble(random));
            int spawnfix = 0;
            while (w.isAir(posX + j, posY - spawnfix, posZ)) w.set(posX + j, posY - spawnfix++, posZ, ash);
        }
        for (int j = 0; j < 7; j++) {
            int k = 1 + random.nextInt(4);
            for (int jj = 1; jj < k; jj++) w.set(posX + j, posY + jj, posZ + size, rubble(random));
            int spawnfix = 0;
            while (w.isAir(posX + j, posY - spawnfix, posZ + size)) w.set(posX + j, posY - spawnfix++, posZ + size, ash);
        }
        for (int j = 0; j < size + 1; j++) {
            int k = 1 + random.nextInt(4);
            for (int jj = 1; jj < k; jj++) w.set(posX, posY + jj, posZ + j, rubble(random));
            int spawnfix = 0;
            while (w.isAir(posX, posY - spawnfix, posZ + j)) w.set(posX, posY - spawnfix++, posZ + j, ash);
        }
        for (int j = 0; j < size + 1; j++) {
            int k = 2 + random.nextInt(4);
            for (int jj = 1; jj < k; jj++) w.set(posX + 7, posY + jj, posZ + j, rubble(random));
            int spawnfix = 0;
            while (w.isAir(posX + 7, posY - spawnfix, posZ + j)) w.set(posX + 7, posY - spawnfix++, posZ + j, ash);
        }
        for (int j = 0; j < size + 1; j++) {
            for (int k = 0; k < 8; k++) {
                w.set(posX + k, posY, posZ + j, rubble(random));
                int spawnfix = 1;
                while (w.isAir(posX + k, posY - spawnfix, posZ + j)) w.set(posX + k, posY - spawnfix++, posZ + j, ash);
            }
        }
        chest(w, posX + 1, posY + 1, posZ + 1, Blocks.CHEST.defaultBlockState(), StructureLoot.RUINS, seed);
    }

    private static Block rubble(Random random) {
        return random.nextInt(4) > 2 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE;
    }

    // ---- DarkWizardsCircle, DarkWizardsTower ------------------------------------------------------------------

    private static void darkWizardsCircle(StructureWriter w, Random rand, int i, int j, int k, long seed) {
        schematic(w, "dark_wizards_circle", i, j, k, seed);
        Block soil = ModBlocks.GIELINOR_SOIL.get();
        for (int x = 0; x < 20; x++) {
            for (int z = 0; z < 20; z++) {
                int counter = 1;
                while (w.isAir(x + i, j - counter, z + k)) w.set(x + i, j - counter++, z + k, soil);
            }
        }
        for (int in = 0; in <= 9; in++) {
            int xLoc = rand.nextInt(18) + 2;
            int zLoc = rand.nextInt(18) + 2;
            if (w.isAir(i + xLoc, j + 1, k + zLoc) && w.isAir(i + xLoc, j + 2, k + zLoc)) {
                w.spawn(ModEntities.DARK_WIZARD.get(), i + xLoc + 0.5, j + 0.5, k + zLoc + 0.5, 0, true, e -> {});
            }
        }
    }

    private static void darkWizardsTower(StructureWriter w, Random rand, int i, int j, int k, long seed) {
        schematic(w, "dark_wizards_tower", i, j, k, seed);
        for (int c = 0; c < 20; c++) {
            float yaw = Mth.wrapDegrees(rand.nextFloat() * 360.0F);
            w.spawn(ModEntities.DARK_WIZARD.get(), i + TOWER_X[c] + 0.5, j + TOWER_Y[c] + 0.5, k + TOWER_Z[c] + 0.5, yaw, true,
                    e -> {});
        }
    }

    // ---- LighthouseComplex ------------------------------------------------------------------------------------

    private static void lighthouse(StructureWriter w, int i, int j, int k, long seed) {
        schematic(w, "lighthouse", i, j, k, seed);
        w.spawn(ModEntities.FREMENNIK_VILLAGER.get(), i + 8 + 0.5, j + 8 + 0.5, k + 5 + 0.5, 0, false, e -> {});
        BlockState ladder = LegacyBlockPalette.resolve("Blocks.ladder", 2);
        for (int counter = j - 1; counter > 30; counter--) {
            w.set(i + 4, counter, k + 9, Blocks.STONE);
            w.set(i + 4, counter, k + 8, ladder);
        }
        schematic(w, "lighthouse_underground", i - 3, 20, k - 14, seed + 1);
    }

    // ---- WorldGenHandler's pyramid site and Pyramid ------------------------------------------------------------

    private static void pyramid(StructureWriter w, int x, int y, int z, long seed) {
        for (int in = 0; in < 60; in++) {
            for (int kn = 0; kn < 60; kn++) {
                if (!w.inside(x + in, z + kn)) continue;
                for (int jn = 0; jn < 40; jn++) w.set(x + in, y + jn, z + kn, Blocks.AIR);
            }
        }
        Block sand = ModBlocks.GIELINOR_SAND.get();
        for (int in = 0; in < 60; in++) {
            for (int kn = 0; kn < 60; kn++) {
                int counter = 1;
                while (w.isAir(x + in, y - counter, z + kn)) w.set(x + in, y - counter++, z + kn, sand);
            }
        }
        schematic(w, "pyramid", x, y, z, seed);
    }

    // ---- WorldGenHandler's Slayer Tower site and SlayerTower ---------------------------------------------------

    /** {@code posY} already includes upstream's {@code posY + 5}. */
    private static void slayerTower(StructureWriter w, int posX, int posY, int posZ, long seed) {
        for (int in = 0; in < 48; in++) {
            for (int kn = 0; kn < 46; kn++) {
                if (!w.inside(posX + in, posZ + kn)) continue;
                for (int jn = 0; jn < 30; jn++) w.set(posX + in, posY + jn, posZ + kn, Blocks.AIR);
            }
        }
        Block tainted = ModBlocks.TAINTED_EARTH.get(), dense = ModBlocks.DENSE_STONE.get();
        for (int jn = 1; jn < 15; jn++) {
            for (int in = -jn; in < 48 + jn; in++) {
                for (int kn = -jn; kn < 46 + jn; kn++) {
                    if (!w.isAir(posX + in, posY - jn, posZ + kn)) continue;
                    Block block;
                    if (in == -jn || in == 48 + jn - 1 || kn == -jn || kn == 46 + jn - 1 || jn == 1) {
                        block = tainted;
                    } else if (in > -jn && in < 48 + jn - 1 && kn > -jn && kn < -jn + 4) {
                        block = dense;
                    } else if (in > -jn && in < 48 && kn > 46 + jn - 4 && kn < 46 + jn - 1) {
                        block = dense;
                    } else if (in > -jn && in < -jn + 4 && kn > -jn && kn < 46) {
                        block = dense;
                    } else if (in > 48 + jn - 4 && in < 48 + jn - 1 && kn > -jn && kn < 46) {
                        block = dense;
                    } else {
                        block = Blocks.STONE;
                    }
                    w.set(posX + in, posY - jn, posZ + kn, block);
                }
            }
        }
        schematic(w, "slayer_tower", posX, posY, posZ, seed);
    }

    // ---- WorldGenHandler's volcano site and Volcano -----------------------------------------------------------

    private static void volcano(StructureWriter w, Random rand, int x, int y, int z) {
        Block basalt = ModBlocks.BASALT.get();
        int heightlimit = rand.nextInt(30) + 30;
        double width = rand.nextDouble() * 0.15;
        for (int i = -20; i < 20; i++) {
            for (int j = -20; j < 20; j++) {
                double height;
                if (i == 0 && j == 0 && width == 0) {
                    height = heightlimit;
                } else {
                    height = (float) Math.sqrt(1.0 / (Math.pow(i / 20.0, 2.0) + Math.pow(j / 20.0, 2.0) + width)) * 15.0;
                    if (height > heightlimit) height = heightlimit;
                }
                for (int k = 0; k < heightlimit; k++) {
                    if (k >= height) continue;
                    if (i == 0 && j == 0) {
                        if (height == heightlimit && k == 0) {
                            w.set(x, (int) (y + height), z, Blocks.LAVA);
                            w.set(x, (int) (y + height + 1), z, Blocks.LAVA);
                        }
                        w.set(x + i, y + k, z + j, Blocks.LAVA);
                    } else {
                        w.set(x + i, y + k, z + j, basalt);
                    }
                }
            }
        }
        for (int counter = 1; y - counter > 20; counter++) w.set(x, y - counter, z, Blocks.LAVA);
        for (int i = -10; i < 10; i++) {
            for (int j = -10; j < 10; j++) {
                for (int k = -10; k < 10; k++) w.set(x + i, 20 + j, z + k, Blocks.LAVA);
            }
        }
    }

    // ---- LunarIsleComplex -------------------------------------------------------------------------------------

    private static void lunarIsle(StructureWriter w, Random rand, int x, int y, int z, long seed) {
        schematic(w, "lunar_isle", x, y, z, seed);
        for (int i = 0; i < 6; i++) {
            int xLoc = rand.nextInt(6) + 86, zLoc = rand.nextInt(4) + 61;
            w.spawn(ModEntities.YAK.get(), x + xLoc, y + 14, z + zLoc, 0, false, e -> {});
        }
        for (int i = 0; i < 6; i++) {
            int xLoc = rand.nextInt(6) + 86, zLoc = rand.nextInt(5) + 66;
            w.spawn(EntityType.PIG, x + xLoc, y + 14, z + zLoc, 0, false, e -> {});
        }
        for (int i = 0; i < 8; i++) {
            int xLoc = rand.nextInt(6) + 86, zLoc = rand.nextInt(4) + 72;
            w.spawn(EntityType.SHEEP, x + xLoc, y + 14, z + zLoc, 0, false, e -> {});
        }
        for (int i = 0; i < 15; i++) {
            int xLoc = rand.nextInt(5) - 2, zLoc = rand.nextInt(8);
            w.spawn(ModEntities.LUNAR_VILLAGER.get(), x + 53.5 + xLoc, y + 14.5, z + 65.5 + zLoc, 0, false, e -> {});
        }
        for (int i = 0; i < 2; i++) {
            int xLoc = rand.nextInt(2), zLoc = rand.nextInt(3);
            w.spawn(ModEntities.FREMENNIK_VILLAGER.get(), x + 14.5 + xLoc, y + 13.5, z + 37.5 + zLoc, 0, false, e -> {});
        }
        w.spawn(ModEntities.CYRISUS.get(), x + 53.5, y + 11.5, z + 35.5, 0, false, e -> {});
    }

    // ---- Shared pieces ----------------------------------------------------------------------------------------

    /** Writes a .wstruct schematic at an origin, then configures its spawners and fills its chests. */
    static void schematic(StructureWriter w, String name, int x, int y, int z, long seed) {
        WildySchematic s = WildySchematic.get(name);
        for (int i = 0, n = s.blockCount(); i < n; i++) {
            int bx = x + s.dx(i), bz = z + s.dz(i);
            if (w.inside(bx, bz)) w.set(bx, y + s.dy(i), bz, s.state(i));
        }
        for (WildySchematic.Spawner spawner : s.spawners) spawner(w, x + spawner.dx(), y + spawner.dy(), z + spawner.dz(), spawner);
        for (WildySchematic.Chest chest : s.chests) {
            fill(w, x + chest.dx(), y + chest.dy(), z + chest.dz(), chest.loot(), seed);
        }
    }

    /** Places a chest block and fills it with a loot kind. */
    static void chest(StructureWriter w, int x, int y, int z, BlockState state, int loot, long seed) {
        w.set(x, y, z, state);
        fill(w, x, y, z, loot, seed);
    }

    /** Fills the chest at a position; the random depends only on the structure seed and the position. */
    static void fill(StructureWriter w, int x, int y, int z, int loot, long seed) {
        if (!(w.blockEntity(x, y, z) instanceof Container container)) return;
        StructureLoot.fill(container, loot, at(seed, x, y, z), w.registries());
    }

    static Random at(long seed, int x, int y, int z) {
        return new Random(seed * 6364136223846793005L + BlockPos.asLong(x, y, z));
    }

    /**
     * Configures the spawner at a position as upstream's {@code setEntityName} (vanilla timings) or NBT
     * ({@code Delay}, {@code MinSpawnDelay}, {@code MaxSpawnDelay}, {@code SpawnCount}, {@code MaxNearbyEntities},
     * {@code RequiredPlayerRange}).
     */
    static void spawner(StructureWriter w, int x, int y, int z, WildySchematic.Spawner s) {
        if (!(w.blockEntity(x, y, z) instanceof SpawnerBlockEntity spawner)) return;
        CompoundTag entity = new CompoundTag();
        entity.putString("id", s.entityId());
        CompoundTag data = new CompoundTag();
        data.put("entity", entity);
        CompoundTag tag = new CompoundTag();
        tag.put("SpawnData", data);
        tag.putShort("Delay", (short) (s.delay() < 0 ? 20 : s.delay()));
        if (s.minDelay() >= 0) {
            tag.putShort("MinSpawnDelay", (short) s.minDelay());
            tag.putShort("MaxSpawnDelay", (short) s.maxDelay());
            tag.putShort("SpawnCount", (short) s.spawnCount());
            tag.putShort("MaxNearbyEntities", (short) s.maxNearby());
            tag.putShort("RequiredPlayerRange", (short) s.playerRange());
        }
        load(spawner, tag, w.registries());
    }

    private static void load(BlockEntity blockEntity, CompoundTag tag, RegistryAccess registries) {
        //? if >=26.1 {
        blockEntity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
        //?} elif >=1.21 {
        /*blockEntity.loadWithComponents(tag, registries);
        *///?} else {
        /*blockEntity.load(tag);
        *///?}
        blockEntity.setChanged();
    }

    /** A chest facing a direction, joined to the chest on its clockwise side (LEFT) or counter-clockwise (RIGHT). */
    static BlockState chestState(Block block, Direction facing, net.minecraft.world.level.block.state.properties.ChestType type) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.CHEST_TYPE, type);
    }
}
