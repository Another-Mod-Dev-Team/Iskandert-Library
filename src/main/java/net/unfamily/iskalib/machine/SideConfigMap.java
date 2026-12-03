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
 * @apiNote <strong>DO NOT USE from public mods yet.</strong> Incomplete machine engine — contracts
 *     may still change (breaking). Private WIP consumers only until the Library marks this ready.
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
