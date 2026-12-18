package net.unfamily.iskalib.machine.gui;

import java.util.List;
import net.unfamily.iskalib.machine.SlotRole;
import org.jetbrains.annotations.Nullable;

/**
 * Consumer-supplied GUI geometry and style hints for shared machine screens
 * (slot overlay targets, tank rects, progress style, typed sectors).
  * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public interface MachineGuiDescriptor {
    /** Absolute GUI rects used for side-config slot overlays. */
    List<SlotOverlayTarget> slotOverlayTargets();

    /** Tank fill rects for fluid rendering (may be empty). */
    default List<TankRect> tankRects() {
        return List.of();
    }

    record SlotOverlayTarget(
            String blockId, @Nullable SlotRole viewAs, int x, int y, int w, int h) {}

    record TankRect(String blockId, int index, int x, int y, int w, int h) {}
}
