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
 * One of the terrain's noises, or its height offset, as the lands of Gielinor have it. {@code noise} is the function that this starts from.
 * {@code climate} decides which land is where, and {@code borders} makes edges ragged and gives the lands their seed. Both have to be the
 * same in every function of a dimension.
 *
 * @param lands the world's lands, or null in the function that the data files describe, which belongs to no world yet
 */
record GielinorLandform(Channel channel, DensityFunction noise, LandNoises climate, NoiseHolder borders,
                        @Nullable GielinorLands lands) implements DensityFunction {
    private static final double BOUND = 4;
    private static final MapCodec<GielinorLandform> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Channel.CODEC.fieldOf("channel").forGetter(GielinorLandform::channel),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("noise").forGetter(GielinorLandform::noise),
            LandNoises.CODEC.fieldOf("climate").forGetter(GielinorLandform::climate),
            NoiseHolder.CODEC.fieldOf("borders").forGetter(GielinorLandform::borders)
    ).apply(instance, (channel, noise, climate, borders) -> new GielinorLandform(channel, noise, climate, borders, null)));
    static final KeyDispatchDataCodec<GielinorLandform> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    enum Channel implements StringRepresentable {
        /** These four look at the climate's noises and not at their own. */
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
        TERRACES;

        private static final Codec<Channel> CODEC = StringRepresentable.fromEnum(Channel::values);

        /** Whether the land has nothing of this here whatever the noise is, so that nobody has to ask for that. */
        private boolean isNowhere(GielinorLands lands, LandPlace place) {
            return switch (this) {
                case DUNES -> place.share(GielinorRegion.DESERT) <= 0;
                case MESAS -> place.share(GielinorRegion.DESERT) + place.share(GielinorRegion.VARLAMORE) <= 0;
                case MOUNDS -> place.share(GielinorRegion.FOSSIL_ISLAND) <= 0;
                case TAR -> place.get(LandPlace.Measure.TAR) <= 0;
                case TERRACES -> place.share(GielinorRegion.TROLL_COUNTRY) <= 0;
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
        if (lands == null) {
            // The game asks for no terrain before it has seeded the noises, and until then they are all zero.
            return channel == Channel.LEEWAY ? LumbridgeSite.FREE : noise.compute(context);
        }
        int x = context.blockX();
        int z = context.blockZ();
        if (LandsInquiry.isAbout(x)) {
            LandsInquiry.answer(lands);
            return noise.compute(context);
        }
        if (channel == Channel.LEEWAY) {
            return lands.leeway(x, z, noise, context);
        }
        if (channel == Channel.LUMBRIDGE) {
            return lands.levelled(x, z, noise, context);
        }
        LandPlace place = lands.at(x, z);
        return channel.isNowhere(lands, place) ? 0 : compute(place, context);
    }

    private double compute(LandPlace place, FunctionContext context) {
        GielinorGround ground = lands.ground();
        return switch (channel) {
            case CONTINENTS -> place.get(LandPlace.Measure.MAPPED_CONTINENTS);
            case EROSION -> lands.erosion(place);
            case RIDGES -> lands.ridges(place);
            case CRESTS -> lands.crests(place);
            case OFFSET -> lands.offset(place, noise.compute(context));
            case DUNES -> ground.dunes(place, noise.compute(context));
            case MESAS -> ground.mesas(place, noise.compute(context));
            case MOUNDS -> ground.mounds(place, noise.compute(context));
            case TAR -> ground.tar(place, noise.compute(context));
            case OASES -> lands.hollows(place, noise.compute(context));
            case TERRACES -> ground.terraces(place, noise.compute(context));
            case LUMBRIDGE, LEEWAY -> throw new IllegalStateException("handled above");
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
        DensityFunction own = noise.mapAll(visitor);
        if (lands != null) {
            // The game seeds the noises once per world and copies the functions for every chunk, but the lands need no copies.
            return visitor.apply(new GielinorLandform(channel, own, climate, borders, lands));
        }
        NoiseHolder seeded = visitor.visitNoise(borders);
        if (seeded.noise() == null) {
            return visitor.apply(new GielinorLandform(channel, own, climate.mapAll(visitor), seeded, null));
        }
        LandNoises noises = climate.mapAll(visitor);
        return visitor.apply(new GielinorLandform(channel, own, noises, seeded, shared(visitor, new GielinorLands(noises, seeded.noise()))));
    }

    /**
     * The first lands for the same seed that this visitor saw. The game's own keeps one of each kind of equal functions, so all
     * of a dimension's functions get the same lands, and what one has measured the others know. With any other visitor each has its own.
     */
    private static GielinorLands shared(Visitor visitor, GielinorLands lands) {
        return visitor.apply(new Sheet(lands)) instanceof Sheet sheet ? sheet.lands() : lands;
    }

    /** Carries lands past a visitor, and is part of no terrain. */
    private record Sheet(GielinorLands lands) implements SimpleFunction {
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
            throw new UnsupportedOperationException("the lands of a world are never saved");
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
