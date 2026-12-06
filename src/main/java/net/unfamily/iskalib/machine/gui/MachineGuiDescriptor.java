package net.unfamily.iskalib.machine.gui;

import java.util.List;
import net.unfamily.iskalib.machine.SlotRole;
import org.jetbrains.annotations.Nullable;

/**
 * Consumer-supplied GUI geometry and style hints for shared machine screens
 * (slot overlay targets, tank rects, progress style, typed sectors).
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
