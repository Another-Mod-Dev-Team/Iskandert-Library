package net.unfamily.iskalib.machine.lock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Per-template item marks for {@code item_input} (shared across parallel lanes).
 * Pattern-Crafter style: count forced to 1, match via {@link ItemStack#isSameItem}.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class InputMarks {
    /** Default capacity covers typical multi-input machines (e.g. 6). */
    public static final int DEFAULT_MAX_TEMPLATES = 6;

    private final ItemStack[] filters;
    private final int maxTemplates;

    public InputMarks() {
        this(DEFAULT_MAX_TEMPLATES);
    }

    public InputMarks(int maxTemplates) {
        this.maxTemplates = Math.max(1, maxTemplates);
        this.filters = new ItemStack[this.maxTemplates];
        for (int i = 0; i < this.maxTemplates; i++) {
            filters[i] = ItemStack.EMPTY;
        }
    }

    public int maxTemplates() {
        return maxTemplates;
    }

    public ItemStack filter(int template) {
        if (template < 0 || template >= maxTemplates) {
            return ItemStack.EMPTY;
        }
        return filters[template];
    }

    public boolean isMarked(int template) {
        return !filter(template).isEmpty();
    }

    public void set(int template, ItemStack stack) {
        if (template < 0 || template >= maxTemplates) {
            return;
        }
        filters[template] = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    public void clear(int template) {
        set(template, ItemStack.EMPTY);
    }

    public void clearAll() {
        for (int i = 0; i < maxTemplates; i++) {
            filters[i] = ItemStack.EMPTY;
        }
    }

    /** True when unmarked, or {@code stack} matches the mark ({@link ItemStack#isSameItem}). */
    public boolean accepts(int template, ItemStack stack) {
        ItemStack filter = filter(template);
        if (filter.isEmpty()) {
            return true;
        }
        return stack != null && !stack.isEmpty() && ItemStack.isSameItem(stack, filter);
    }

    /** Copy non-empty stacks from the shown lane into marks (empty slots leave existing marks). */
    public void markFromHandler(IItemHandler input, int viewLane, int perLane) {
        if (input == null || perLane <= 0) {
            return;
        }
        int lane = Math.max(0, viewLane);
        int templates = Math.min(maxTemplates, perLane);
        for (int t = 0; t < templates; t++) {
            int idx = lane * perLane + t;
            if (idx < 0 || idx >= input.getSlots()) {
                continue;
            }
            ItemStack stack = input.getStackInSlot(idx);
            if (stack.isEmpty()) {
                continue;
            }
            filters[t] = stack.copyWithCount(1);
        }
    }

    /** Clear marks where the shown-lane slot is empty or no longer matches the mark. */
    public void clearEmptyOrMismatch(IItemHandler input, int viewLane, int perLane) {
        if (input == null || perLane <= 0) {
            clearAll();
            return;
        }
        int lane = Math.max(0, viewLane);
        int templates = Math.min(maxTemplates, perLane);
        for (int t = 0; t < templates; t++) {
            if (filters[t].isEmpty()) {
                continue;
            }
            int idx = lane * perLane + t;
            if (idx < 0 || idx >= input.getSlots()) {
                filters[t] = ItemStack.EMPTY;
                continue;
            }
            ItemStack current = input.getStackInSlot(idx);
            if (current.isEmpty()) {
                filters[t] = ItemStack.EMPTY;
                continue;
            }
            if (!ItemStack.isSameItem(current, filters[t])) {
                filters[t] = ItemStack.EMPTY;
            }
        }
        for (int t = templates; t < maxTemplates; t++) {
            filters[t] = ItemStack.EMPTY;
        }
    }

    public void save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (int i = 0; i < maxTemplates; i++) {
            if (filters[i].isEmpty()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(filters[i].getItem());
            CompoundTag child = new CompoundTag();
            child.putInt("slot", i);
            child.putString("id", id.toString());
            list.add(child);
        }
        tag.put("inputMarks", list);
    }

    public void load(CompoundTag tag) {
        clearAll();
        ListTag list = tag.getList("inputMarks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag child = list.getCompound(i);
            int slot = child.contains("slot") ? child.getInt("slot") : -1;
            if (slot < 0 || slot >= maxTemplates) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(child.getString("id"));
            if (id == null) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            filters[slot] = item == null ? ItemStack.EMPTY : new ItemStack(item);
        }
    }
}
