package net.unfamily.iskalib.machine.lock;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.IntPredicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Rejects automation inserts into input indices when the stack fails the mark predicate. 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class MarkedInputFilterHandler extends DelegatingResourceHandler<ItemResource> {
    private final IntPredicate inputIndex;
    private final BiPredicate<Integer, ItemStack> accepts;

    public MarkedInputFilterHandler(
            ResourceHandler<ItemResource> delegate,
            IntPredicate inputIndex,
            BiPredicate<Integer, ItemStack> accepts) {
        super(delegate);
        this.inputIndex = Objects.requireNonNull(inputIndex, "inputIndex");
        this.accepts = Objects.requireNonNull(accepts, "accepts");
    }

    public static ResourceHandler<ItemResource> wrap(
            ResourceHandler<ItemResource> delegate,
            IntPredicate inputIndex,
            BiPredicate<Integer, ItemStack> accepts) {
        if (delegate == null || inputIndex == null || accepts == null) {
            return delegate;
        }
        return new MarkedInputFilterHandler(delegate, inputIndex, accepts);
    }

    private boolean allows(int index, ItemResource resource) {
        if (!inputIndex.test(index)) {
            return true;
        }
        if (resource == null || resource.isEmpty()) {
            return false;
        }
        return accepts.test(index, resource.toStack(1));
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
