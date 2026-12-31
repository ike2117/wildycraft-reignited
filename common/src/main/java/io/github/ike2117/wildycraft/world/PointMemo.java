package io.github.ike2117.wildycraft.world;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

/**
 * One of the terrain's functions with the last value it had, for one thread.
 *
 * <p>The game takes all caches out of a world's own sampler, which it asks for biomes outside of a chunk's terrain. Gielinor's height
 * refers to itself so often that one such biome took dozens of evaluations of the same function at the same place.
 */
final class PointMemo implements DensityFunction.SimpleFunction {
    private final DensityFunction function;
    private boolean known;
    private int x;
    private int y;
    private int z;
    private double value;

    private PointMemo(DensityFunction function) {
        this.function = function;
    }

    /** Whether a sampler is a world's own, and so has no caches around this mod's functions. */
    static boolean isBare(Climate.Sampler sampler) {
        return sampler.continentalness() instanceof GielinorLandform;
    }

    /** The same sampler for one thread, whose functions remember their last values. */
    static Climate.Sampler remembering(Climate.Sampler sampler) {
        Map<DensityFunction, DensityFunction> made = new HashMap<>();
        DensityFunction.Visitor visitor = function -> made.computeIfAbsent(function,
                any -> any instanceof GielinorLandform ? new PointMemo(any) : any);
        return new Climate.Sampler(sampler.temperature().mapAll(visitor), sampler.humidity().mapAll(visitor),
                sampler.continentalness().mapAll(visitor), sampler.erosion().mapAll(visitor), sampler.depth().mapAll(visitor),
                sampler.weirdness().mapAll(visitor), sampler.spawnTarget());
    }

    /**
     * The same noises for one thread. All five are shifted by the same two others, which the game's caches would remember if there were any here, and to
     * work those out anew for each took as long as the noises themselves.
     */
    static LandNoises remembering(LandNoises noises) {
        Map<DensityFunction, DensityFunction> made = new HashMap<>();
        return noises.mapAll(function -> function instanceof DensityFunctions.MarkerOrMarked marked
                ? made.computeIfAbsent(marked.wrapped(), PointMemo::new) : function);
    }

    DensityFunction function() {
        return function;
    }

    @Override
    public double compute(FunctionContext context) {
        if (known && context.blockX() == x && context.blockY() == y && context.blockZ() == z) {
            return value;
        }
        double computed = function.compute(context);
        x = context.blockX();
        y = context.blockY();
        z = context.blockZ();
        value = computed;
        known = true;
        return computed;
    }

    @Override
    public double minValue() {
        return function.minValue();
    }

    @Override
    public double maxValue() {
        return function.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        throw new UnsupportedOperationException("a thread's own copy of the terrain is never saved");
    }
}
