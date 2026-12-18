package net.unfamily.iskalib.machine;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Side configs for the six block faces of a single machine.
 *
 * <p>Factory faces (up to 6×9) will reuse {@link SideFaceConfig} with a different key space later.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class SideConfigMap {
    private final EnumMap<Direction, SideFaceConfig> faces = new EnumMap<>(Direction.class);

    public SideConfigMap() {
        for (Direction direction : Direction.values()) {
            faces.put(direction, new SideFaceConfig());
        }
    }

    public SideFaceConfig get(Direction direction) {
        return faces.get(Objects.requireNonNull(direction, "direction"));
    }

    public Map<Direction, SideFaceConfig> asMap() {
        return Map.copyOf(faces);
    }

    /** Stub persist — schema OPEN. */
    public void saveStub(ValueOutput output) {
        for (Direction direction : Direction.values()) {
            faces.get(direction).saveStub(output.child(direction.getSerializedName()));
        }
    }

    /** Stub load — schema OPEN. */
    public void loadStub(ValueInput input) {
        for (Direction direction : Direction.values()) {
            faces.get(direction).loadStub(input.childOrEmpty(direction.getSerializedName()));
        }
    }
}
