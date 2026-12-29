package io.github.ike2117.wildycraft.world;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.jetbrains.annotations.Nullable;

/**
 * The copies that one visitor has made of this mod's functions. The game copies the terrain's functions for every chunk, and goes
 * through a function again wherever another refers to it. Gielinor's height refers to itself so often that this took longer than
 * the noise, so each function is only copied where it comes up first.
 *
 * <p>A visitor that keeps one of each kind of equal functions, as all of the game's do, also keeps the first of these that it sees, as
 * they are all equal. Its copies of equal functions are the same object already, so nothing changes but the time. With any other
 * visitor every function is copied each time, as usual.
 */
final class TerrainCopies implements DensityFunction.SimpleFunction {
    /** Only for the one that the visitor keeps. The others are made just to ask for that one. */
    @Nullable
    private Map<DensityFunction, DensityFunction> copies;

    private TerrainCopies() {
    }

    /** What {@code copy} made of a function when this visitor first came to it. */
    static DensityFunction of(DensityFunction original, DensityFunction.Visitor visitor, Supplier<DensityFunction> copy) {
        if (!(visitor.apply(new TerrainCopies()) instanceof TerrainCopies known)) {
            return copy.get();
        }
        Map<DensityFunction, DensityFunction> copies = known.copies;
        if (copies == null) {
            copies = new IdentityHashMap<>();
            known.copies = copies;
        }
        DensityFunction first = copies.get(original);
        if (first == null) {
            first = copy.get();
            copies.put(original, first);
        }
        return first;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TerrainCopies;
    }

    @Override
    public int hashCode() {
        return TerrainCopies.class.hashCode();
    }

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
        throw new UnsupportedOperationException("copies of terrain are never saved");
    }
}
