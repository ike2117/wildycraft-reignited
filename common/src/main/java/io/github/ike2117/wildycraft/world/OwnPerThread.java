package io.github.ike2117.wildycraft.world;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

/**
 * Something of a world that every thread has its own of. The game's threads outlive a world, and a plain {@link ThreadLocal} would keep what it holds, and
 * with that the closed world, for as long as they run. Here the world holds the things, and its threads only know where they are. The other way round, a
 * world outlives many threads, so it lets go of what belonged to one that has ended.
 */
final class OwnPerThread<T> {
    private final Supplier<T> maker;
    private final ThreadLocal<WeakReference<T>> own = new ThreadLocal<>();
    /** What each thread that still runs has, only here so that it stays as long as this does. The things must not refer to their thread. */
    private final Set<Kept<T>> kept = ConcurrentHashMap.newKeySet();
    /** Those of {@link #kept} whose thread is gone. */
    private final ReferenceQueue<Thread> ended = new ReferenceQueue<>();

    /** What one thread has. It does not keep the thread itself. */
    private static final class Kept<T> extends WeakReference<Thread> {
        /** Only here to be held on to. */
        @SuppressWarnings("unused")
        private final T thing;

        Kept(Thread thread, ReferenceQueue<Thread> ended, T thing) {
            super(thread, ended);
            this.thing = thing;
        }
    }

    OwnPerThread(Supplier<T> maker) {
        this.maker = maker;
    }

    T get() {
        letGo();
        WeakReference<T> reference = own.get();
        @Nullable T known = reference == null ? null : reference.get();
        return known == null ? make() : known;
    }

    /**
     * Drops what one ended thread had, if there is any. Every use does this, as there may be no new threads after many have ended. With none to drop, which
     * is nearly always so, it only reads a field.
     */
    private void letGo() {
        Reference<? extends Thread> gone = ended.poll();
        if (gone != null) {
            kept.remove(gone);
        }
    }

    private T make() {
        T made = maker.get();
        kept.add(new Kept<>(Thread.currentThread(), ended, made));
        own.set(new WeakReference<>(made));
        return made;
    }
}
