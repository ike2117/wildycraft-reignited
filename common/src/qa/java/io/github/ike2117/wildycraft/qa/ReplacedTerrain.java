package io.github.ike2117.wildycraft.qa;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * What another mod may put in the place of a terrain's function: a class that nobody knows, says nothing of what is behind it, passes
 * on only the position and remembers its last value for all threads.
 */
final class ReplacedTerrain implements DensityFunction.SimpleFunction {
    private record Known(int x, int y, int z, double value) {
    }

    private final DensityFunction hidden;
    private volatile Known last = new Known(0, Integer.MIN_VALUE, 0, 0);

    private ReplacedTerrain(DensityFunction hidden) {
        this.hidden = hidden;
    }

    static Climate.Sampler all(Climate.Sampler sampler) {
        return new Climate.Sampler(new ReplacedTerrain(sampler.temperature()), new ReplacedTerrain(sampler.humidity()),
                new ReplacedTerrain(sampler.continentalness()), new ReplacedTerrain(sampler.erosion()),
                new ReplacedTerrain(sampler.depth()), new ReplacedTerrain(sampler.weirdness()), sampler.spawnTarget());
    }

    /** With the same function for everything. */
    static Climate.Sampler only(DensityFunction function, Climate.Sampler sampler) {
        DensityFunction replaced = new ReplacedTerrain(function);
        return new Climate.Sampler(replaced, replaced, replaced, replaced, replaced, replaced, sampler.spawnTarget());
    }

    @Override
    public double compute(FunctionContext context) {
        Known known = last;
        if (known.x != context.blockX() || known.y != context.blockY() || known.z != context.blockZ()) {
            double value = hidden.compute(new DensityFunction.SinglePointContext(context.blockX(), context.blockY(), context.blockZ()));
            known = new Known(context.blockX(), context.blockY(), context.blockZ(), value);
            last = known;
        }
        return known.value;
    }

    @Override
    public double minValue() {
        return hidden.minValue();
    }

    @Override
    public double maxValue() {
        return hidden.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        throw new UnsupportedOperationException("only for a test");
    }
}
