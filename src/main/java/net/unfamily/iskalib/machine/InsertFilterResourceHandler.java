package net.unfamily.iskalib.machine;

import java.util.Objects;
import java.util.function.BiPredicate;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Rejects automation inserts (and advertises zero capacity) when {@code allowsInsert} is false for
 * that index + resource. Applied per slot-block in {@link MachineSideAccess} so hoppers/pipes see
 * the same validity as Pattern-Crafter-style {@code isItemValid} filters.
 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class InsertFilterResourceHandler extends DelegatingResourceHandler<ItemResource> {
    private final BiPredicate<Integer, ItemResource> allowsInsert;

    public InsertFilterResourceHandler(
            ResourceHandler<ItemResource> delegate, BiPredicate<Integer, ItemResource> allowsInsert) {
        super(delegate);
        this.allowsInsert = Objects.requireNonNull(allowsInsert, "allowsInsert");
    }

    public static ResourceHandler<ItemResource> wrap(
            ResourceHandler<ItemResource> delegate, BiPredicate<Integer, ItemResource> allowsInsert) {
        if (delegate == null || allowsInsert == null) {
            return delegate;
        }
        return new InsertFilterResourceHandler(delegate, allowsInsert);
    }

    private boolean allows(int index, ItemResource resource) {
        if (resource == null || resource.isEmpty()) {
            return true;
        }
        return allowsInsert.test(index, resource);
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return allows(index, resource) && super.isValid(index, resource);
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        if (resource != null && !resource.isEmpty() && !allows(index, resource)) {
            return 0L;
        }
        return super.getCapacityAsLong(index, resource);
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (!allows(index, resource)) {
            return 0;
        }
        return super.insert(index, resource, amount, transaction);
    }

    @Override
    public int insert(ItemResource resource, int amount, TransactionContext transaction) {
        int inserted = 0;
        int left = amount;
        for (int i = 0; i < size() && left > 0; i++) {
            if (!allows(i, resource)) {
                continue;
            }
            int got = super.insert(i, resource, left, transaction);
            inserted += got;
            left -= got;
        }
        return inserted;
    }
}
