package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.data.worldgen.TerrainProvider;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

/**
 * One of the three curves that turn the overworld's climate into the shape of its ground, reading other noises. The
 * game makes them itself in {@link TerrainProvider}, so none of Minecraft's data has to be copied into this mod.
 *
 * <p>The curve is made once, when the data files are read. {@link #mapAll} seeds it for a world. The copies of that, which
 * chunks sample, are only the game's own function.
 */
final class TerrainCurve implements DensityFunction {
    private static final MapCodec<TerrainCurve> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Kind.CODEC.fieldOf("curve").forGetter(function -> function.kind),
            DensityFunction.CODEC.fieldOf("continents").forGetter(function -> function.continents),
            DensityFunction.CODEC.fieldOf("erosion").forGetter(function -> function.erosion),
            DensityFunction.CODEC.fieldOf("ridges").forGetter(function -> function.ridges),
            DensityFunction.CODEC.fieldOf("ridges_folded").forGetter(function -> function.ridgesFolded)
    ).apply(instance, TerrainCurve::new));
    static final KeyDispatchDataCodec<TerrainCurve> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    enum Kind implements StringRepresentable {
        /** How far the ground is above or below its usual height. */
        OFFSET,
        /** How little the 3D noise may bend the ground. */
        FACTOR,
        /** How jagged peaks are. */
        JAGGEDNESS;

        private static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Kind kind;
    private final Holder<DensityFunction> continents;
    private final Holder<DensityFunction> erosion;
    private final Holder<DensityFunction> ridges;
    private final Holder<DensityFunction> ridgesFolded;
    private final DensityFunction curve;
    /** Whether the noises behind the curve are those of a world. */
    private final boolean seeded;

    private TerrainCurve(Kind kind, Holder<DensityFunction> continents, Holder<DensityFunction> erosion,
            Holder<DensityFunction> ridges, Holder<DensityFunction> ridgesFolded) {
        this.kind = kind;
        this.continents = continents;
        this.erosion = erosion;
        this.ridges = ridges;
        this.ridgesFolded = ridgesFolded;
        this.curve = curve(kind, new DensityFunctions.Spline.Coordinate(continents),
                new DensityFunctions.Spline.Coordinate(erosion), new DensityFunctions.Spline.Coordinate(ridges),
                new DensityFunctions.Spline.Coordinate(ridgesFolded));
        this.seeded = false;
    }

    private TerrainCurve(TerrainCurve original, DensityFunction curve) {
        this.kind = original.kind;
        this.continents = original.continents;
        this.erosion = original.erosion;
        this.ridges = original.ridges;
        this.ridgesFolded = original.ridgesFolded;
        this.curve = curve;
        this.seeded = true;
    }

    private static DensityFunction curve(Kind kind, DensityFunctions.Spline.Coordinate continents,
            DensityFunctions.Spline.Coordinate erosion, DensityFunctions.Spline.Coordinate ridges,
            DensityFunctions.Spline.Coordinate ridgesFolded) {
        return DensityFunctions.spline(switch (kind) {
            case OFFSET -> TerrainProvider.overworldOffset(continents, erosion, ridgesFolded, false);
            case FACTOR -> TerrainProvider.overworldFactor(continents, erosion, ridges, ridgesFolded, false);
            case JAGGEDNESS -> TerrainProvider.overworldJaggedness(continents, erosion, ridges, ridgesFolded, false);
        });
    }

    @Override
    public double compute(FunctionContext context) {
        return curve.compute(context);
    }

    @Override
    public void fillArray(double[] values, ContextProvider contexts) {
        curve.fillArray(values, contexts);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return TerrainCopies.of(this, visitor, () -> {
            DensityFunction copy = curve.mapAll(visitor);
            return seeded ? copy : new TerrainCurve(this, copy);
        });
    }

    @Override
    public double minValue() {
        return curve.minValue();
    }

    @Override
    public double maxValue() {
        return curve.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
