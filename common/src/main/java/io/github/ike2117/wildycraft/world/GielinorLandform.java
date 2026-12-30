package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.jetbrains.annotations.Nullable;

/**
 * Bends one of the terrain's noises, or its height offset, to the map of Gielinor. {@code noise} is the function it
 * starts from. {@code layout} gives the map its seed and {@code borders} makes its borders ragged, so they have to be the
 * same in every function of a dimension.
 *
 * @param source the world's map, or null in the function that the data files describe, which belongs to no world yet
 */
record GielinorLandform(Channel channel, DensityFunction noise, NoiseHolder layout, NoiseHolder borders,
                        @Nullable GielinorAtlasSource source) implements DensityFunction {
    private static final double BOUND = 4;
    private static final MapCodec<GielinorLandform> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Channel.CODEC.fieldOf("channel").forGetter(GielinorLandform::channel),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("noise").forGetter(GielinorLandform::noise),
            NoiseHolder.CODEC.fieldOf("layout").forGetter(GielinorLandform::layout),
            NoiseHolder.CODEC.fieldOf("borders").forGetter(GielinorLandform::borders)
    ).apply(instance, (channel, noise, layout, borders) -> new GielinorLandform(channel, noise, layout, borders, null)));
    static final KeyDispatchDataCodec<GielinorLandform> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    enum Channel implements StringRepresentable {
        CONTINENTS,
        EROSION,
        RIDGES,
        /** Ridges without a jump where their sign changes. */
        CRESTS,
        /** The terrain's height offset. */
        OFFSET,
        /** What dunes and tables of rock add to that offset. */
        DUNES,
        MESAS,
        /** And what small mounds add to it. */
        MOUNDS,
        /** What the pools and runs of the tar swamp take away from it. */
        TAR,
        /** What the hollows of oases add to it. This one looks at the offset itself, too. */
        OASES,
        /** What the ground for Lumbridge Castle adds to it. This one looks at the offset itself, too. */
        LUMBRIDGE,
        /** How far the 3D noise may move the ground from its planned height, in units of the offset. It is free but for that place. */
        LEEWAY,
        /** What the steps of Trollheim add to it, or take away. This one looks at the offset itself and not at a noise. */
        TERRACES,
        /** 1 around the origin, 0 elsewhere. */
        HEART;

        private static final Codec<Channel> CODEC = StringRepresentable.fromEnum(Channel::values);

        /** Whether this is something that the map adds to the land, so that there is none beyond the map. */
        private boolean isAdded() {
            return this == DUNES || this == MESAS || this == MOUNDS || this == TAR || this == OASES || this == LUMBRIDGE || this == TERRACES;
        }

        /** Whether the map adds nothing here whatever the noise is, so that nobody has to ask for that. */
        private boolean isNowhere(GielinorAtlas atlas, double wx, double wz) {
            return switch (this) {
                case DUNES -> atlas.isWithoutDunes(wx, wz);
                case MESAS -> atlas.isWithoutMesas(wx, wz);
                case MOUNDS -> atlas.isWithoutMounds(wx, wz);
                case TAR -> atlas.isWithoutTar(wx, wz);
                default -> false;
            };
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    @Override
    public double compute(FunctionContext context) {
        double x = context.blockX();
        double z = context.blockZ();
        if (channel == Channel.HEART) {
            return GielinorAtlas.heart(x, z);
        }
        if (source == null) {
            // The game asks for no terrain before it has seeded the noises, and until then they are all zero.
            return channel == Channel.LEEWAY ? LumbridgeSite.FREE : noise.compute(context);
        }
        if (AtlasInquiry.isAbout(context.blockX())) {
            AtlasInquiry.answer(source);
            return noise.compute(context);
        }
        GielinorAtlas atlas = source.get();
        if (channel == Channel.LEEWAY) {
            return atlas.leeway(x, z, noise, context);
        }
        if (atlas.offTheMap(x, z)) {
            return channel.isAdded() ? 0 : noise.compute(context);
        }
        if (channel == Channel.OASES) {
            return atlas.hollows(x, z, noise.compute(context));
        }
        if (channel == Channel.LUMBRIDGE) {
            return atlas.levelled(x, z, noise, context);
        }
        double wx = atlas.warpX(x, z);
        double wz = atlas.warpZ(x, z);
        if (channel.isNowhere(atlas, wx, wz)) {
            return 0;
        }
        double value = noise.compute(context);
        return switch (channel) {
            case CONTINENTS -> atlas.continents(x, z, wx, wz, value);
            case EROSION -> atlas.erosion(x, z, wx, wz, value);
            case RIDGES -> atlas.ridges(x, z, wx, wz, value);
            case CRESTS -> atlas.crests(x, z, wx, wz, value);
            case OFFSET -> atlas.offset(wx, wz, value);
            case DUNES -> atlas.dunes(wx, wz, value);
            case MESAS -> atlas.mesas(wx, wz, value);
            case MOUNDS -> atlas.mounds(wx, wz, value);
            case TAR -> atlas.tar(wx, wz, value);
            case TERRACES -> atlas.terraces(wx, wz, value);
            case HEART, OASES, LUMBRIDGE, LEEWAY -> throw new IllegalStateException("handled above");
        };
    }

    @Override
    public void fillArray(double[] values, ContextProvider contexts) {
        contexts.fillAllDirectly(values, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return TerrainCopies.of(this, visitor, () -> copy(visitor));
    }

    private DensityFunction copy(Visitor visitor) {
        NoiseHolder seeds = visitor.visitNoise(layout);
        NoiseHolder bends = visitor.visitNoise(borders);
        // The game seeds the noises once per world and copies the functions for every chunk, so the seed is read once.
        GielinorAtlasSource map = source;
        if (map == null && seeds.noise() != null && bends.noise() != null) {
            map = shared(visitor, GielinorAtlas.source(seeds.noise(), bends.noise()));
        }
        return visitor.apply(new GielinorLandform(channel, noise.mapAll(visitor), seeds, bends, map));
    }

    /**
     * The first map for the same seed that this visitor saw. The game's own keeps one of each kind of equal functions, so all
     * of a dimension's functions get the same map and it is only drawn once. With any other visitor each draws its own.
     */
    private static GielinorAtlasSource shared(Visitor visitor, GielinorAtlasSource source) {
        return visitor.apply(new Sheet(source)) instanceof Sheet sheet ? sheet.source() : source;
    }

    /** Carries a map past a visitor, and is part of no terrain. */
    private record Sheet(GielinorAtlasSource source) implements SimpleFunction {
        @Override
        public double compute(FunctionContext context) {
            return 0;
        }

        @Override
        public double minValue() {
            return 0;
        }

        @Override
        public double maxValue() {
            return 0;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            throw new UnsupportedOperationException("a map of Gielinor is never saved");
        }
    }

    /**
     * Only as much as tells the terrain's few functions of this kind apart. The game looks up every copy of each for every chunk, and the
     * usual hash of a record would go through all of the noises and other functions below it each time.
     */
    @Override
    public int hashCode() {
        return 31 * channel.hashCode() + noise.getClass().hashCode();
    }

    @Override
    public double minValue() {
        return -BOUND;
    }

    @Override
    public double maxValue() {
        return BOUND;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
