package io.github.ike2117.wildycraft.world;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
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
    /**
     * What each thread that still runs has, only here so that it stays as long as this does. Only used with a lock on it. Every use also clears out threads
     * that are gone. The things must not refer to their thread.
     */
    private final Map<Thread, T> kept = new WeakHashMap<>();

    OwnPerThread(Supplier<T> maker) {
        this.maker = maker;
    }

    T get() {
        WeakReference<T> reference = own.get();
        @Nullable T known = reference == null ? null : reference.get();
        return known == null ? make() : known;
    }

    private T make() {
        T made = maker.get();
        synchronized (kept) {
            kept.put(Thread.currentThread(), made);
        }
        own.set(new WeakReference<>(made));
        return made;
    }
}
