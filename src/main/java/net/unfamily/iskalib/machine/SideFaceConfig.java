package net.unfamily.iskalib.machine;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Configuration for one machine face: mode, generic IO, slot-block filter, push/pull flags.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class SideFaceConfig {
    private SideMode mode = SideMode.UNSET;
    private GenericIoMode genericIo = GenericIoMode.BOTH;
    /** Off by default; player enables via Seedes config (X clears when on). */
    private boolean pushEnabled = false;
    private boolean pullEnabled = false;
    /** Slot-block ids allowed on this face when mode is TYPED or when a filter is set. */
    private final LinkedHashSet<String> slotBlockFilter = new LinkedHashSet<>();

    public SideMode mode() {
        return mode;
    }

    public void setMode(SideMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
        if (mode == SideMode.LOCK) {
            slotBlockFilter.clear();
        }
    }

    public GenericIoMode genericIo() {
        return genericIo;
    }

    public void setGenericIo(GenericIoMode genericIo) {
        this.genericIo = Objects.requireNonNull(genericIo, "genericIo");
    }

    public boolean pushEnabled() {
        return pushEnabled;
    }

    public void setPushEnabled(boolean pushEnabled) {
        this.pushEnabled = pushEnabled;
    }

    public boolean pullEnabled() {
        return pullEnabled;
    }

    public void setPullEnabled(boolean pullEnabled) {
        this.pullEnabled = pullEnabled;
    }

    public void togglePush() {
        pushEnabled = !pushEnabled;
    }

    public void togglePull() {
        pullEnabled = !pullEnabled;
    }

    public Set<String> slotBlockFilter() {
        return Collections.unmodifiableSet(slotBlockFilter);
    }

    public void setSlotBlockFilter(@Nullable Set<String> ids) {
        slotBlockFilter.clear();
        if (ids != null) {
            for (String id : ids) {
                if (id != null && !id.isBlank()) {
                    slotBlockFilter.add(id);
                }
            }
        }
    }

    public void addSlotBlockFilter(String id) {
        if (id != null && !id.isBlank()) {
            slotBlockFilter.add(id);
        }
    }

    public boolean isLocked() {
        return mode == SideMode.LOCK;
    }

    /**
     * Whether {@code slotBlockId} may be exposed on this face given mode + filter.
     * Lock always denies. Empty filter means no extra restriction beyond mode.
     */
    public boolean allowsSlotBlock(String slotBlockId) {
        if (mode == SideMode.LOCK) {
            return false;
        }
        if (slotBlockFilter.isEmpty()) {
            return true;
        }
        return slotBlockFilter.contains(slotBlockId);
    }

    public void copyFrom(SideFaceConfig other) {
        Objects.requireNonNull(other, "other");
        this.mode = other.mode;
        this.genericIo = other.genericIo;
        this.pushEnabled = other.pushEnabled;
        this.pullEnabled = other.pullEnabled;
        this.slotBlockFilter.clear();
        this.slotBlockFilter.addAll(other.slotBlockFilter);
    }

    public void saveStub(ValueOutput output) {
        output.putString("mode", mode.name());
        output.putString("genericIo", genericIo.name());
        output.putBoolean("push", pushEnabled);
        output.putBoolean("pull", pullEnabled);
        var list = output.childrenList("filter");
        for (String id : slotBlockFilter) {
            list.addChild().putString("id", id);
        }
    }

    public void loadStub(ValueInput input) {
        mode = parseMode(input.getStringOr("mode", SideMode.UNSET.name()));
        genericIo = parseGeneric(input.getStringOr("genericIo", GenericIoMode.BOTH.name()));
        pushEnabled = input.getBooleanOr("push", false);
        pullEnabled = input.getBooleanOr("pull", false);
        slotBlockFilter.clear();
        input.childrenList("filter").ifPresent(children -> {
            for (ValueInput child : children) {
                String id = child.getStringOr("id", "");
                if (!id.isEmpty()) {
                    slotBlockFilter.add(id);
                }
            }
        });
    }

    private static SideMode parseMode(String raw) {
        try {
            return SideMode.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return SideMode.UNSET;
        }
    }

    private static GenericIoMode parseGeneric(String raw) {
        try {
            return GenericIoMode.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return GenericIoMode.BOTH;
        }
    }
}
