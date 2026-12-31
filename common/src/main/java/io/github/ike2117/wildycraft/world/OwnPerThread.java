package io.github.ike2117.wildycraft.world;

import java.lang.ref.WeakReference;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Supplier;
import org.jetbrains.annotations.Nullable;

/**
 * Something of a world that every thread has its own of. The game's threads outlive a world, and a plain {@link ThreadLocal} would keep what it holds, and
 * with that the closed world, for as long as they run. Here the world holds the things, and its threads only know where they are.
 */
final class OwnPerThread<T> {
    private final Supplier<T> maker;
    private final ThreadLocal<WeakReference<T>> own = new ThreadLocal<>();
    /** One for each thread that has asked, of which the game has a fixed number. Only here so that they stay as long as this does. */
    private final Queue<T> kept = new ConcurrentLinkedQueue<>();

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
        kept.add(made);
        own.set(new WeakReference<>(made));
        return made;
    }
}
