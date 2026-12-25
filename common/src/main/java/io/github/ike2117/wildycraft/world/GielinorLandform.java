package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Bends one of the terrain's noises, or its height offset, to the map of Gielinor. {@code noise} is the function it
 * starts from, and {@code temperature} and {@code humidity} have to be the ones of the dimension's noise router, as the biome source
 * finds its place on the map with those.
 */
record GielinorLandform(Channel channel, DensityFunction noise, DensityFunction temperature, DensityFunction humidity)
        implements DensityFunction {
    private static final double BOUND = 4;
    private static final MapCodec<GielinorLandform> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Channel.CODEC.fieldOf("channel").forGetter(GielinorLandform::channel),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("noise").forGetter(GielinorLandform::noise),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("temperature").forGetter(GielinorLandform::temperature),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("humidity").forGetter(GielinorLandform::humidity)
    ).apply(instance, GielinorLandform::new));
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
        /** 1 around the origin, 0 elsewhere. */
        HEART;

        private static final Codec<Channel> CODEC = StringRepresentable.fromEnum(Channel::values);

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
        if (GielinorAtlas.offTheMap(x, z)) {
            return channel == Channel.DUNES || channel == Channel.MESAS ? 0 : noise.compute(context);
        }
        double wx = GielinorAtlas.warpX(x, z, temperature.compute(context));
        double wz = GielinorAtlas.warpZ(x, z, humidity.compute(context));
        return switch (channel) {
            case CONTINENTS -> GielinorAtlas.continents(x, z, wx, wz, noise.compute(context));
            case EROSION -> GielinorAtlas.erosion(x, z, wx, wz, noise.compute(context));
            case RIDGES -> GielinorAtlas.ridges(x, z, wx, wz, noise.compute(context));
            case CRESTS -> GielinorAtlas.crests(x, z, wx, wz, noise.compute(context));
            case OFFSET -> GielinorAtlas.offset(wx, wz, noise.compute(context));
            case DUNES -> GielinorAtlas.dunes(wx, wz, noise.compute(context));
            case MESAS -> GielinorAtlas.mesas(wx, wz, noise.compute(context));
            case HEART -> throw new IllegalStateException("handled above");
        };
    }

    @Override
    public void fillArray(double[] values, ContextProvider contexts) {
        contexts.fillAllDirectly(values, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new GielinorLandform(channel, noise.mapAll(visitor), temperature.mapAll(visitor),
                humidity.mapAll(visitor)));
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
