package net.unfamily.iskalib.client.gui;

import net.minecraft.resources.Identifier;
import net.unfamily.iskalib.IskaLib;

/**
 * Shared machine GUI chrome texture IDs under {@code iska_lib}.
 *
 * <h2>Where GUI assets live</h2>
 *
 * <p><strong>Default: put shared GUI art in this library</strong> ({@code assets/iska_lib/textures/gui/}),
 * then expose an {@link Identifier} here. Consumer mods (Another Industrialization, etc.) should
 * reference these constants — do <em>not</em> ship duplicate push/pull/lock/progress/tank bars in the
 * mod jar.
 *
 * <p><strong>Exceptions (stay in the consumer mod):</strong>
 * <ul>
 *   <li>Truly machine-unique art that will never be reused (rare);
 *   <li>JEI category backgrounds / recipe overlays specific to one mod;
 *   <li>Block/item models and world textures (not GUI chrome).
 * </ul>
 *
 * <p><strong>Do not add custom bucket overlays</strong> ({@code bucket_base} / {@code bucket_liquid}).
 * Delivery toggles and fluid hints should use the real item icon ({@code Items.BUCKET}, molten
 * bucket item, etc.) or the item texture from Another Resources — {@link ItemIconButton#item}.
 *
 * <p>Folder layout under {@code textures/gui/}: {@code buttons/}, {@code components/},
 * {@code progress/}, plus panel chrome at the root ({@code main_back}, {@code config_panel}, …).
 */
public final class MachineGuiTextures {
    public static final Identifier MAIN_BACK = gui("main_back.png");
    public static final Identifier CONFIG_PANEL = gui("config_panel.png");
    public static final Identifier MODULE_PANEL = gui("module_panel.png");
    public static final Identifier SCROLLER = gui("scroller.png");
    public static final Identifier REDSTONE_GUI = gui("redstone_gui.png");

    // --- components ---
    public static final Identifier SINGLE_SLOT = gui("components/single_slot.png");
    /** Fluid tank frame (20×40 typical); fill with still fluid sprite in the consumer screen. */
    public static final Identifier FLUID_TANK = gui("components/fluid_tank.png");
    /** Gas tank frame (same footprint family as {@link #FLUID_TANK}). */
    public static final Identifier GAS_TANK = gui("components/gas_tank.png");
    /**
     * FE / RF bar atlas 40×40: left 20×40 empty, right 20×40 full (blit half width).
     */
    public static final Identifier RED_FLUX_BAR = gui("components/red_flux_bar.png");
    /** Unknown-flux bar atlas (same layout as {@link #RED_FLUX_BAR}). */
    public static final Identifier UNK_FLUX_BAR = gui("components/unk_flux_bar.png");

    // --- progress (generic arrow) ---
    public static final Identifier PROGRESS_EMPTY = gui("progress/arrow_progress_empty.png");
    public static final Identifier PROGRESS_FILL = gui("progress/arrow_progress_fill.png");
    public static final Identifier PROGRESS_FILLED = gui("progress/arrow_progress_filled.png");

    /** Crusher-style break arrow empty. */
    public static final Identifier BREAK_ARROW_PROGRESS_EMPTY =
            gui("progress/break_arrow_progess_empty.png");
    /** Crusher-style break arrow filled. */
    public static final Identifier BREAK_ARROW_PROGRESS_FILLED =
            gui("progress/break_arrow_progess_filled.png");

    /** Heavy press progress empty plate. */
    public static final Identifier PRESS_PROGRESS_EMPTY = gui("progress/press_progess_empty.png");
    /**
     * Heavy press filling strip (18×180 = 10 frames × 18px). Filename keeps historical
     * {@code progess} spelling.
     */
    public static final Identifier PRESS_PROGRESS_FILLING = gui("progress/press_progess_filling.png");
    /** Alternate press filling strip (same frame layout as {@link #PRESS_PROGRESS_FILLING}). */
    public static final Identifier PRESS_PROGRESS_FILLING_VARIANT =
            gui("progress/press_progess_filling_variant.png");

    public static final Identifier BUBBLE_PROGRESS_EMPTY = gui("progress/bubble_progress_empty.png");
    public static final Identifier BUBBLE_PROGRESS_FILLED = gui("progress/bubble_progress_filled.png");
    public static final Identifier ROUND_PROGRESS_EMPTY = gui("progress/round_progess_empty.png");
    public static final Identifier ROUND_PROGRESS_FILLED = gui("progress/round_progess_filled.png");

    /**
     * Fluid injector cone progress (18×18). Filename keeps workspace {@code progess} spelling.
     */
    public static final Identifier CONE_PROGRESS_EMPTY = gui("progress/cone_progess_empty.png");
    public static final Identifier CONE_PROGRESS_FILLED = gui("progress/cone_progess_filled.png");

    /** Flux charger lightning-bolt progress empty silhouette (18×18). */
    public static final Identifier CHARGING_PROGRESS_EMPTY = gui("progress/charging_progress_empty.png");
    /**
     * Flux charger lightning-bolt progress filled (18×18). Non-rectangular shape: render by
     * clipping this texture horizontally left→right over the empty silhouette.
     */
    public static final Identifier CHARGING_PROGRESS_FILLED = gui("progress/charging_progress_filled.png");

    // --- buttons ---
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
    /** Eject locked / mark-mismatch stacks from machine slots. */
    public static final Identifier EJECT = gui("buttons/eject.png");
    /** Fluid Injector precise-injection mode button icon. */
    public static final Identifier PREC_INJECTOR = gui("buttons/prec_injector.png");
    /** Select stonecutter output (sawmill stonecutter-mode picker open button). */
    public static final Identifier SELECT = gui("buttons/select.png");

    private MachineGuiTextures() {}

    private static Identifier gui(String path) {
        return Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "textures/gui/" + path);
    }
}
