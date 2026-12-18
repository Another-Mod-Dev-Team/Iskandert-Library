package net.unfamily.iskalib.machine;

import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Capability-facing wrapper that applies {@link SlotRole} insert/extract locks for automation
 * (pipes, hoppers, push/pull). Raw {@link MachineStorage} handlers stay unrestricted so the
 * machine's own process loop can still move items into output slots.
 *
 * <ul>
 *   <li>{@link SlotRole#INPUT} — insert OK, extract blocked (player GUI uses the raw handler)
 *   <li>{@link SlotRole#OUTPUT} — extract OK, insert blocked for everyone via capability / GUI
 *   <li>{@link SlotRole#BOTH} — no wrap
 * </ul>
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class RoleLockedResourceHandler<T extends Resource> extends DelegatingResourceHandler<T> {
    private final boolean allowInsert;
    private final boolean allowExtract;

    public RoleLockedResourceHandler(ResourceHandler<T> delegate, boolean allowInsert, boolean allowExtract) {
        super(delegate);
        this.allowInsert = allowInsert;
        this.allowExtract = allowExtract;
    }

    /** Wrap for side/capability exposure according to slot-block role. */
    public static <T extends Resource> ResourceHandler<T> forAutomation(
            ResourceHandler<T> delegate, SlotRole role) {
        return switch (role) {
            case INPUT -> new RoleLockedResourceHandler<>(delegate, true, false);
            case OUTPUT -> new RoleLockedResourceHandler<>(delegate, false, true);
            case BOTH -> delegate;
        };
    }

    @Override
    public boolean isValid(int index, T resource) {
        // Empty resource is a capacity/probe query — keep true so getCapacityAsLong estimates work.
        if (resource == null || resource.isEmpty()) {
            return true;
        }
        return allowInsert && super.isValid(index, resource);
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        // Leaf StacksResourceHandler only checks its own isValid; without this, OUTPUT / filtered
        // slots still advertise free space and extract-first pipes can void on failed insert.
        if (resource != null && !resource.isEmpty() && !allowInsert) {
            return 0L;
        }
        return super.getCapacityAsLong(index, resource);
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext transaction) {
        if (!allowInsert) {
            return 0;
        }
        return super.insert(index, resource, amount, transaction);
    }

    @Override
    public int insert(T resource, int amount, TransactionContext transaction) {
        if (!allowInsert) {
            return 0;
        }
        return super.insert(resource, amount, transaction);
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext transaction) {
        if (!allowExtract) {
            return 0;
        }
        return super.extract(index, resource, amount, transaction);
    }

    @Override
    public int extract(T resource, int amount, TransactionContext transaction) {
        if (!allowExtract) {
            return 0;
        }
        return super.extract(resource, amount, transaction);
    }
}
