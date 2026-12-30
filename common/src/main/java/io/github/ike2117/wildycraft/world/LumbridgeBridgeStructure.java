package io.github.ike2117.wildycraft.world;

//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.jetbrains.annotations.Nullable;

/**
 * The way from {@link LumbridgeCastleStructure Lumbridge Castle} over the Lum: a timber bridge, or a dock where the river is too wide for one or has no other
 * bank to go to. It asks the terrain how wide the river is before there is any chunk, so all its pieces agree.
 */
public final class LumbridgeBridgeStructure extends Structure {
    //? if >=1.21 {
    private static final MapCodec<LumbridgeBridgeStructure> CODEC = simpleCodec(LumbridgeBridgeStructure::new);
    //?} else {
    /*private static final com.mojang.serialization.Codec<LumbridgeBridgeStructure> CODEC = simpleCodec(LumbridgeBridgeStructure::new);
    *///?}
    static final StructureType<LumbridgeBridgeStructure> TYPE = () -> CODEC;

    private static final int MID = LumbridgeBridgeLayout.MID;
    /** The rows of the bridge, to each side of its middle. */
    private static final int HALF = 3;
    /** Wider rivers get a dock. */
    public static final int WIDEST = 80;
    /** The river begins somewhere between these, and is over where so many columns in a row are dry. */
    private static final int SHORE_FROM = 16;
    private static final int SHORE_TO = 48;
    private static final int DRY = 16;
    /** The spans' least, best and greatest width. Their number is even, so that a pier with the house stands in the middle. */
    private static final int LEAST_SPAN = 8;
    private static final int BEST_SPAN = 11;
    private static final int MOST_SPAN = 13;
    private static final int MOST_SPANS = 8;
    /** The far path goes no lower and no higher. */
    private static final int LOWEST_BANK = -5;
    private static final int HIGHEST_BANK = 8;
    /** As at the castle. */
    private static final int AROUND = 12;

    private LumbridgeBridgeStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        LumbridgeSite site = LumbridgeSite.of(context.randomState().sampler());
        if (site == null || !LumbridgeBridgePlacement.chunk(site).equals(context.chunkPos())) {
            return Optional.empty();
        }
        LumbridgeBridgePlan plan = plan(context.chunkGenerator(), context.randomState(), context.heightAccessor(), site);
        return Optional.of(new GenerationStub(plan.at(plan.near(), 0, MID), builder -> {
            for (BoundingBox box : plan.boxes()) {
                builder.addPiece(new LumbridgeBridgePiece(plan, box));
            }
        }));
    }

    /** What there is, by the bare terrain alone. No chunk has to be there. */
    static LumbridgeBridgePlan plan(ChunkGenerator generator, RandomState state, LevelHeightAccessor world, LumbridgeSite site) {
        Land land = new Land(generator, state, world, site);
        int first = SHORE_TO;
        for (int z = MID - HALF; z <= MID + HALF; z++) {
            first = Math.min(first, land.shore(z));
        }
        if (first >= SHORE_TO) {
            return dock(land, first);
        }
        int last = land.farShore(first);
        LumbridgeBridgePlan bridge = last < 0 ? null : bridge(land, first, last);
        return bridge == null ? dock(land, first) : bridge;
    }

    private static LumbridgeBridgePlan dock(Land land, int first) {
        // Its quay is wider than the bridge, so it has to begin beyond the castle's corner.
        int near = Math.max(first, LumbridgeBridgePlan.CASTLE_EAST + 1);
        return new LumbridgeBridgePlan(land.anchor, land.site.river(), true, first, near, 1, LumbridgeBridgePlan.DOCK, 0,
                land.isRiver(near + 2, near + 12, MID + 10, MID + 14));
    }

    /** Whole spans that fit best, or null if the other bank is no place to go to. */
    private static @Nullable LumbridgeBridgePlan bridge(Land land, int first, int last) {
        int wide = last - first + 1;
        int count = 2;
        int span = BEST_SPAN;
        double least = Double.MAX_VALUE;
        for (int n = 2; n <= MOST_SPANS; n += 2) {
            for (int s = LEAST_SPAN; s <= MOST_SPAN; s++) {
                double misfit = Math.abs(n * s + (n - 1) * LumbridgeBridgePlan.PIER - wide) + 0.35 * Math.abs(s - BEST_SPAN);
                if (misfit < least) {
                    least = misfit;
                    count = n;
                    span = s;
                }
            }
        }
        int length = count * span + (count - 1) * LumbridgeBridgePlan.PIER;
        int near = first + Math.floorDiv(wide - length, 2);
        int bank = land.bank(near + length - 1);
        return bank <= LumbridgeBridgeLayout.WATER ? null : new LumbridgeBridgePlan(land.anchor, land.site.river(), false, first, near, count, span,
                Math.max(LOWEST_BANK, Math.min(HIGHEST_BANK, bank)), true);
    }

    /** The bare terrain, in the castle's frame. No chunk has to be there; each column is sampled once. */
    private static final class Land {
        private static final int UNKNOWN = Integer.MIN_VALUE;

        private final ChunkGenerator generator;
        private final RandomState state;
        private final LumbridgeSite site;
        private final BlockPos anchor;
        private final LevelHeightAccessor heightAccessor;
        private final Long2IntMap heights = new Long2IntOpenHashMap();

        Land(ChunkGenerator generator, RandomState state, LevelHeightAccessor world, LumbridgeSite site) {
            this.generator = generator;
            this.state = state;
            this.site = site;
            this.anchor = LumbridgeCastleStructure.anchor(site);
            this.heightAccessor = LumbridgeCastleStructure.aboveWater(world);
            this.heights.defaultReturnValue(UNKNOWN);
        }

        int height(int x, int z) {
            long key = LumbridgeBridgeLayout.column(x, z);
            int cached = heights.get(key);
            if (cached != UNKNOWN) {
                return cached;
            }
            int found = generator.getFirstOccupiedHeight(anchor.getX() + LumbridgeBridgePlan.worldX(site.river(), x, z),
                    anchor.getZ() + LumbridgeBridgePlan.worldZ(site.river(), x, z), Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor,
                    state) - LumbridgeSite.SURFACE;
            heights.put(key, found);
            return found;
        }

        boolean isWet(int x, int z) {
            return height(x, z) < LumbridgeBridgeLayout.WATER;
        }

        int shore(int z) {
            int x = SHORE_FROM;
            while (x < SHORE_TO && !isWet(x, z)) {
                x++;
            }
            return x;
        }

        /** The last column with water in the bridge's rows, or -1 if that is too far or there is no river at all. */
        int farShore(int first) {
            int last = -1;
            for (int z = MID - HALF; z <= MID + HALF; z++) {
                last = Math.max(last, lastWet(first, z));
                if (last - first >= WIDEST) {
                    return -1;
                }
            }
            return last;
        }

        /**
         * Goes on over small islands, up to where the land stays dry, but no farther than the river may be wide. It is -1 for a row that has no water where
         * the river begins: what comes after that is some pond, and the other rows say how far the river goes.
         */
        private int lastWet(int first, int z) {
            int last = -1;
            for (int x = first; x < first + WIDEST + DRY; x++) {
                if (isWet(x, z)) {
                    last = x;
                    if (last - first >= WIDEST) {
                        return last;
                    }
                } else if (last < 0 ? x >= SHORE_TO : x - last >= DRY) {
                    return last;
                }
            }
            return last;
        }

        /** How high the land is where the far path ends, in the middle of some columns. */
        int bank(int far) {
            int end = far + 7 + LumbridgeBridgePlan.pathFor(0);
            int[] heights = new int[15];
            for (int i = 0; i < heights.length; i++) {
                heights[i] = height(end + i / 3 - 2, MID + 5 + 2 * (i % 3) - 2);
            }
            Arrays.sort(heights);
            return heights[heights.length / 2];
        }

        boolean isRiver(int fromX, int toX, int fromZ, int toZ) {
            for (int x = fromX; x <= toX; x++) {
                for (int z = fromZ; z <= toZ; z++) {
                    if (!isWet(x, z)) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    /** What {@link NearbyStructures} keeps free around each piece. */
    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return super.adjustBoundingBox(box).inflatedBy(AROUND);
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
