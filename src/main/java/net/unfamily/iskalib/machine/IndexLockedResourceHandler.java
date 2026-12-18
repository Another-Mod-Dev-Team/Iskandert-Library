package net.unfamily.iskalib.machine;

import java.util.Objects;
import java.util.function.IntPredicate;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Blocks insert/extract on individual indices when {@code locked.test(index)} is true.
 * Used for machine slot-lock overlays (distinct from {@link RoleLockedResourceHandler}).
 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class IndexLockedResourceHandler<T extends Resource> extends DelegatingResourceHandler<T> {
    private final IntPredicate locked;

    public IndexLockedResourceHandler(ResourceHandler<T> delegate, IntPredicate locked) {
        super(delegate);
        this.locked = Objects.requireNonNull(locked, "locked");
    }

    public static <T extends Resource> ResourceHandler<T> wrap(ResourceHandler<T> delegate, IntPredicate locked) {
        if (locked == null) {
            return delegate;
        }
        return new IndexLockedResourceHandler<>(delegate, locked);
    }

    private boolean isLocked(int index) {
        return locked.test(index);
    }

    @Override
    public boolean isValid(int index, T resource) {
        if (isLocked(index)) {
            // Empty probes stay valid; non-empty inserts are rejected.
            return resource == null || resource.isEmpty();
        }
        return super.isValid(index, resource);
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        // Must not advertise free space on locked indices (hoppers/pipes trust capacity).
        if (isLocked(index)) {
            return 0L;
        }
        return super.getCapacityAsLong(index, resource);
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        if (isLocked(index)) {
            return 0;
        }
        return super.insert(index, resource, amount, transaction);
    }

    @Override
    public int insert(T resource, int amount, TransactionContext transaction) {
        // Skip locked indices by inserting per-slot.
        int inserted = 0;
        int left = amount;
        for (int i = 0; i < size() && left > 0; i++) {
            if (isLocked(i)) {
                continue;
            }
            int got = super.insert(i, resource, left, transaction);
            inserted += got;
            left -= got;
        }
        return inserted;
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        if (isLocked(index)) {
            return 0;
        }
        return super.extract(index, resource, amount, transaction);
    }

    @Override
    public int extract(T resource, int amount, TransactionContext transaction) {
        int extracted = 0;
        int left = amount;
        for (int i = 0; i < size() && left > 0; i++) {
            if (isLocked(i)) {
                continue;
            }
            int got = super.extract(i, resource, left, transaction);
            extracted += got;
            left -= got;
        }
        return extracted;
    }
}
