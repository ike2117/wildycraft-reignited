package io.github.ike2117.wildycraft.world;

import java.lang.ref.WeakReference;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.jetbrains.annotations.Nullable;

/**
 * Asks a terrain whose lands it has by having it compute a value at a position outside of any world. The {@link GielinorLandform}
 * that this comes to answers with its lands.
 *
 * <p>Another mod may wrap the terrain's functions or compile them into its own, so nobody can look for that function in there. But
 * whatever it made of them still has to call it for its values.
 */
final class LandsInquiry {
    /** Worlds end long before this X. */
    private static final int NOWHERE = 1 << 30;
    private static final int CHUNK_BITS = 4;
    private static final int LAST_TURN = (1 << 26) - 1;
    private static final ThreadLocal<LandsInquiry> OWN = ThreadLocal.withInitial(LandsInquiry::new);
    /**
     * Every question is about another position, as functions may remember values, also those that another thread asked for. Counting
     * for all worlds together is on purpose: it only tells questions apart and says nothing about a world.
     */
    @SuppressWarnings("checkstyle:r6static")
    private static final AtomicInteger TURN = new AtomicInteger();

    /** The last sampler that this thread asked, and its answer, or null if it had none. Weak, so that no closed world is kept. */
    private WeakReference<Climate.Sampler> asked = new WeakReference<>(null);
    private @Nullable WeakReference<GielinorLands> known;
    /** Only while a question is open. */
    private @Nullable GielinorLands heard;

    private LandsInquiry() {
    }

    /** Whether a function is asked for its lands and not for its value. */
    static boolean isAbout(int blockX) {
        return blockX >= NOWHERE;
    }

    static void answer(GielinorLands lands) {
        OWN.get().heard = lands;
    }

    /** The lands that a sampler's functions follow, or null if there is none of Gielinor's behind them. */
    static @Nullable GielinorLands ask(Climate.Sampler sampler) {
        LandsInquiry own = OWN.get();
        if (own.asked.refersTo(sampler)) {
            GielinorLands lands = own.known == null ? null : own.known.get();
            if (own.known == null || lands != null) {
                return lands;
            }
        }
        GielinorLands lands = own.ask(sampler.continentalness());
        if (lands == null) {
            lands = own.ask(sampler.erosion());
        }
        if (lands == null) {
            lands = own.ask(sampler.weirdness());
        }
        own.asked = new WeakReference<>(sampler);
        own.known = lands == null ? null : new WeakReference<>(lands);
        return lands;
    }

    private @Nullable GielinorLands ask(DensityFunction function) {
        heard = null;
        function.compute(new DensityFunction.SinglePointContext(NOWHERE, 0, (TURN.getAndIncrement() & LAST_TURN) << CHUNK_BITS));
        GielinorLands lands = heard;
        heard = null;
        return lands;
    }
}
