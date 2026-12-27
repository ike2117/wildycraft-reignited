package io.github.ike2117.wildycraft.world;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.jetbrains.annotations.Nullable;

/**
 * Asks a terrain which map it follows by having it compute a value at a position outside of any world. The {@link GielinorLandform}
 * that this comes to answers with its map.
 *
 * <p>Another mod may wrap the terrain's functions or compile them into its own, so nobody can look for that function in there. But
 * whatever it made of them still has to call it for its values.
 */
final class AtlasInquiry {
    /** Worlds end long before this X. */
    private static final int NOWHERE = 1 << 30;
    private static final int CHUNK_BITS = 4;
    private static final int LAST_TURN = (1 << 26) - 1;
    private static final ThreadLocal<AtlasInquiry> OWN = ThreadLocal.withInitial(AtlasInquiry::new);
    /**
     * Every question is about another position, as functions may remember values, also those that another thread asked for. Counting
     * for all worlds together is on purpose: it only tells questions apart and says nothing about a world.
     */
    @SuppressWarnings("checkstyle:r6static")
    private static final AtomicInteger TURN = new AtomicInteger();

    /** The last sampler that this thread asked, and its answer, or null if it had none. Weak, so that no closed world is kept. */
    private WeakReference<Climate.Sampler> asked = new WeakReference<>(null);
    private @Nullable WeakReference<GielinorAtlasSource> known;
    /** Only while a question is open. */
    private @Nullable GielinorAtlasSource heard;

    private AtlasInquiry() {
    }

    /** Whether a function is asked for its map and not for its value. */
    static boolean isAbout(int blockX) {
        return blockX >= NOWHERE;
    }

    static void answer(GielinorAtlasSource source) {
        OWN.get().heard = source;
    }

    /** The map that a sampler's functions follow, or null if there is none of Gielinor's behind them. */
    static @Nullable GielinorAtlasSource ask(Climate.Sampler sampler) {
        AtlasInquiry own = OWN.get();
        if (own.asked.refersTo(sampler)) {
            GielinorAtlasSource source = own.known == null ? null : own.known.get();
            if (own.known == null || source != null) {
                return source;
            }
        }
        GielinorAtlasSource source = own.ask(sampler.continentalness());
        if (source == null) {
            source = own.ask(sampler.erosion());
        }
        if (source == null) {
            source = own.ask(sampler.weirdness());
        }
        own.asked = new WeakReference<>(sampler);
        own.known = source == null ? null : new WeakReference<>(source);
        return source;
    }

    private @Nullable GielinorAtlasSource ask(DensityFunction function) {
        heard = null;
        function.compute(new DensityFunction.SinglePointContext(NOWHERE, 0, (TURN.getAndIncrement() & LAST_TURN) << CHUNK_BITS));
        GielinorAtlasSource source = heard;
        heard = null;
        return source;
    }
}
