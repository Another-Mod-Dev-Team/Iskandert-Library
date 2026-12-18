package net.unfamily.iskalib.flux;

import java.util.concurrent.atomic.AtomicBoolean;

import net.unfamily.iskalib.IskaLibConfig;

/**
 * Process-wide Unknown Flux presence flag for optional consumers.
 *
 * <p>Defaults to {@code false}. Mods that ship Unknown Flux gameplay (e.g. Another
 * Industrialization) call {@link #markActivelyUsed()} during mod construction / setup.
 * Optional dependents can query {@link #isActivelyUsed()} instead of assuming UF content
 * just because {@code iska_lib} is on the classpath.
 */
public final class UnknownFlux {
    private static final AtomicBoolean ACTIVELY_USED = new AtomicBoolean(false);

    private UnknownFlux() {}

    /**
     * {@code true} when at least one loaded mod has marked Unknown Flux as in use, or when the
     * library config bypass ({@code flux.unknownFluxActivelyUsed}) is enabled.
     */
    public static boolean isActivelyUsed() {
        if (ACTIVELY_USED.get()) {
            return true;
        }
        return IskaLibConfig.resolveUnknownFluxActivelyUsed();
    }

    /**
     * Marks Unknown Flux as actively used in this game instance.
     * Idempotent; once set, stays {@code true} for the process lifetime.
     */
    public static void markActivelyUsed() {
        ACTIVELY_USED.set(true);
    }
}
