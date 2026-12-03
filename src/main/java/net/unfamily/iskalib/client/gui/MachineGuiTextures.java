package net.unfamily.iskalib.client.gui;

import net.minecraft.resources.Identifier;
import net.unfamily.iskalib.IskaLib;

/**
 * Shared machine GUI chrome texture IDs under {@code iska_lib}.
 */
public final class MachineGuiTextures {
    public static final Identifier MAIN_BACK = gui("main_back.png");
    public static final Identifier CONFIG_PANEL = gui("config_panel.png");
    public static final Identifier MODULE_PANEL = gui("module_panel.png");
    public static final Identifier SCROLLER = gui("scroller.png");
    public static final Identifier REDSTONE_GUI = gui("redstone_gui.png");
    public static final Identifier SINGLE_SLOT = gui("components/single_slot.png");

    public static final Identifier PROGRESS_EMPTY = gui("progress/arrow_progress_empty.png");
    public static final Identifier PROGRESS_FILL = gui("progress/arrow_progress_fill.png");
    public static final Identifier PROGRESS_FILLED = gui("progress/arrow_progress_filled.png");

    public static final Identifier PUSH = gui("buttons/push.png");
    public static final Identifier PULL = gui("buttons/pull.png");
    public static final Identifier DISABLED = gui("buttons/disabled.png");
    public static final Identifier AUTO_SPLIT_ON = gui("buttons/auto_split_on.png");
    public static final Identifier AUTO_SPLIT_OFF = gui("buttons/auto_split_off.png");
    public static final Identifier SLOT_LOCK = gui("buttons/slot_lock.png");
    public static final Identifier SLOT_UNLOCK = gui("buttons/slot_unlock.png");
    public static final Identifier SLOT_LOCKED = gui("buttons/slot_locked.png");
    /** Recipe lock toggle (AI / similar machines). */
    public static final Identifier MARK_RECIPE = gui("buttons/mark_recipe.png");
    public static final Identifier MARK_SLOTS = gui("buttons/mark_slots.png");
    public static final Identifier UNMARK_SLOTS = gui("buttons/unmark_slots.png");

    private MachineGuiTextures() {}

    private static Identifier gui(String path) {
        return Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "textures/gui/" + path);
    }
}
