package io.github.ike2117.wildycraft.world;

import java.util.Random;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import org.jetbrains.annotations.Nullable;

/**
 * Where a {@link WildernessPlacement} has its structures. Each square of a grid tries places all over it, in an order that the seed gives, and takes the first
 * on good ground that is not close to the site of a square beside it. For that, squares take turns by {@link #turn}: one only looks at those beside
 * it that came before, which look at others in the same way, up to three squares away in all. So every chunk gets the same answer in whatever order the
 * chunks are made. For one thread, which works out each square once.
 */
final class WildernessSites {
    /** The places to try are in the middle of a grid so many chunks wide, give or take a chunk. */
    static final int STEP = 3;
    private static final int TURNS = 4;
    private static final int BESIDE = 9;

    /** The chunk that a structure starts in. */
    record Site(int chunkX, int chunkZ) {
        private boolean isWithin(int chunks, int x, int z) {
            int awayX = chunkX - x;
            int awayZ = chunkZ - z;
            return awayX * awayX + awayZ * awayZ < chunks * chunks;
        }
    }

    private final WildernessPlacement placement;
    private final GielinorLands lands;
    private final ChunkGeneratorStructureState state;
    private final StructureSites ground;
    private final LandCells<Site> squares = new LandCells<>(this::choose);

    WildernessSites(WildernessPlacement placement, GielinorLands lands, ChunkGeneratorStructureState state) {
        this.placement = placement;
        this.lands = lands;
        this.state = state;
        this.ground = StructureSites.planned(state, placement.room());
    }

    boolean isFor(WildernessPlacement other, ChunkGeneratorStructureState otherState) {
        return placement == other && state == otherState;
    }

    /** The site of a square, or null if it has none. */
    @Nullable Site at(int squareX, int squareZ) {
        return squares.at(squareX, squareZ);
    }

    /** No two squares side by side have the same, nor two that meet at a corner. */
    private static int turn(int squareX, int squareZ) {
        boolean isOddX = (squareX & 1) != 0;
        boolean isOddZ = (squareZ & 1) != 0;
        if (isOddX == isOddZ) {
            return isOddX ? 1 : 0;
        }
        return isOddX ? 2 : TURNS - 1;
    }

    private @Nullable Site choose(int squareX, int squareZ) {
        Site[] close = new Site[BESIDE];
        int turn = turn(squareX, squareZ);
        for (int i = 0; i < BESIDE; i++) {
            int x = squareX + i % 3 - 1;
            int z = squareZ + i / 3 - 1;
            close[i] = turn(x, z) < turn ? squares.at(x, z) : null;
        }
        Random random = new Random(LandCells.hash(state.getLevelSeed() ^ placement.salt(), squareX, squareZ));
        int side = placement.spacing() / STEP;
        int[] order = shuffled(side * side, random);
        for (int place : order) {
            int chunkX = squareX * placement.spacing() + place % side * STEP + random.nextInt(STEP);
            int chunkZ = squareZ * placement.spacing() + place / side * STEP + random.nextInt(STEP);
            if (!isTaken(close, chunkX, chunkZ) && isGood(chunkX, chunkZ)) {
                return new Site(chunkX, chunkZ);
            }
        }
        return null;
    }

    private static int[] shuffled(int count, Random random) {
        int[] order = new int[count];
        for (int i = 0; i < count; i++) {
            int other = random.nextInt(i + 1);
            order[i] = order[other];
            order[other] = i;
        }
        return order;
    }

    private boolean isTaken(@Nullable Site[] close, int chunkX, int chunkZ) {
        for (Site site : close) {
            if (site != null && site.isWithin(placement.apart(), chunkX, chunkZ)) {
                return true;
            }
        }
        return false;
    }

    /** The cheapest questions come first: most squares are in other lands. */
    private boolean isGood(int chunkX, int chunkZ) {
        int middleX = SectionPos.sectionToBlockCoord(chunkX, 8);
        int middleZ = SectionPos.sectionToBlockCoord(chunkZ, 8);
        return lands.climateRegion(lands.probe(middleX, middleZ)) == GielinorRegion.WILDERNESS && !placement.isByOthers(state, chunkX, chunkZ)
                && ground.find(middleX, middleZ) != null;
    }
}
