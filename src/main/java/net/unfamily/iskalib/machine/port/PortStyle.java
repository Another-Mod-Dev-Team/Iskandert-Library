package net.unfamily.iskalib.machine.port;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.unfamily.iskalib.machine.GenericIoMode;
import net.unfamily.iskalib.machine.MachineBlockEntity;
import net.unfamily.iskalib.machine.MachineLayout;
import net.unfamily.iskalib.machine.SideFaceConfig;
import net.unfamily.iskalib.machine.SideMode;
import net.unfamily.iskalib.machine.SlotBlock;
import net.unfamily.iskalib.machine.SlotResourceKind;
import net.unfamily.iskalib.machine.SlotRole;
import org.jetbrains.annotations.Nullable;

/**
 * Shared presentation rules for configured faces (GUI buttons, world port overlays, look-at HUD).
 *
 * <p>Typed sector colors/names come from {@link PortColorRegistry} (no consumer-mod hardcodes).
 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class PortStyle {
    // --- Globals (Mek-style) ---
    public static final int INPUT_COLOR = 0x105CFF;
    public static final int OUTPUT_COLOR = 0xFF8000;
    public static final int BOTH_COLOR = 0xC908FF;

    // --- Typed INPUT generic (blues) ---
    public static final int TYPED_INPUT_GENERIC_0 = 0x00FFFF;
    public static final int TYPED_INPUT_GENERIC_1 = 0x8080FF;
    public static final int TYPED_INPUT_GENERIC_2 = 0x000080;

    // --- Typed INPUT special (greens) ---
    public static final int TYPED_INPUT_SPECIAL_0 = 0x00AA7F;
    public static final int TYPED_INPUT_SPECIAL_1 = 0x008000;
    public static final int TYPED_INPUT_SPECIAL_2 = 0x80FF80;

    // --- Typed OUTPUT generic (yellow / reds) ---
    public static final int TYPED_OUTPUT_GENERIC_0 = 0xFFD901;
    public static final int TYPED_OUTPUT_GENERIC_1 = 0xFF0000;
    public static final int TYPED_OUTPUT_GENERIC_2 = 0xAA0000;

    // --- Typed OUTPUT special (browns) ---
    public static final int TYPED_OUTPUT_SPECIAL_0 = 0x804000;
    public static final int TYPED_OUTPUT_SPECIAL_1 = 0xAA5500;
    public static final int TYPED_OUTPUT_SPECIAL_2 = 0xD6864D;

    /** Alias: material-input sector. */
    public static final int FOUNDRY_ITEM_INPUT_COLOR = TYPED_INPUT_GENERIC_0;
    /** Alias: electrode sector. */
    public static final int FOUNDRY_ELECTRODE_COLOR = TYPED_INPUT_SPECIAL_0;

    public enum Kind {
        NONE,
        OPEN,
        PLAIN,
        CLOSED
    }

    public record Visual(Kind kind, int rgb) {
        public static final Visual NONE = new Visual(Kind.NONE, 0xFFFFFF);
        public static final Visual PLAIN = new Visual(Kind.PLAIN, 0xA0A0A0);
        public static final Visual CLOSED = new Visual(Kind.CLOSED, 0xFFFFFF);
    }

    private PortStyle() {}

    public static Visual visual(SideFaceConfig cfg, MachineLayout layout) {
        return switch (cfg.mode()) {
            case LOCK -> Visual.CLOSED;
            case PORT_ONLY -> Visual.PLAIN;
            case UNSET -> Visual.NONE;
            case GENERIC_IO -> {
                GenericIoMode role = role(cfg, layout);
                yield role == null ? Visual.NONE : new Visual(Kind.OPEN, colorOf(role));
            }
            case TYPED -> {
                int typed = typedColor(cfg);
                if (typed != 0) {
                    yield new Visual(Kind.OPEN, typed);
                }
                GenericIoMode role = role(cfg, layout);
                yield role == null ? Visual.NONE : new Visual(Kind.OPEN, colorOf(role));
            }
        };
    }

    @Nullable
    public static GenericIoMode role(SideFaceConfig cfg, MachineLayout layout) {
        return switch (cfg.mode()) {
            case UNSET, PORT_ONLY, LOCK -> null;
            case GENERIC_IO -> cfg.genericIo();
            case TYPED -> typedRole(cfg, layout);
        };
    }

    private static GenericIoMode typedRole(SideFaceConfig cfg, MachineLayout layout) {
        boolean anyInput = false;
        boolean anyOutput = false;
        boolean anyBoth = false;
        for (String id : cfg.slotBlockFilter()) {
            SlotBlock block = layout.slotBlock(id).orElse(null);
            if (block == null) {
                continue;
            }
            switch (block.role()) {
                case INPUT -> anyInput = true;
                case OUTPUT -> anyOutput = true;
                case BOTH -> anyBoth = true;
            }
        }
        if (anyBoth || (anyInput && anyOutput) || (!anyInput && !anyOutput)) {
            return GenericIoMode.BOTH;
        }
        return anyInput ? GenericIoMode.INPUT : GenericIoMode.OUTPUT;
    }

    public static int colorOf(GenericIoMode role) {
        return switch (role) {
            case INPUT -> INPUT_COLOR;
            case OUTPUT -> OUTPUT_COLOR;
            case BOTH -> BOTH_COLOR;
        };
    }

    public static boolean exposesBlock(SideFaceConfig cfg, MachineLayout layout, String blockId) {
        return exposesBlock(cfg, layout, blockId, null);
    }

    public static boolean exposesBlock(
            SideFaceConfig cfg, MachineLayout layout, String blockId, @Nullable SlotRole viewAs) {
        if (cfg == null || blockId == null || blockId.isEmpty()) {
            return false;
        }
        return switch (cfg.mode()) {
            case UNSET, PORT_ONLY, LOCK -> false;
            case GENERIC_IO, TYPED -> {
                if (!cfg.allowsSlotBlock(blockId)) {
                    yield false;
                }
                SlotBlock block = layout.slotBlock(blockId).orElse(null);
                if (block == null) {
                    yield false;
                }
                GenericIoMode role = role(cfg, layout);
                if (role == null) {
                    yield false;
                }
                if (role == GenericIoMode.INPUT && block.role() == SlotRole.OUTPUT) {
                    yield false;
                }
                if (role == GenericIoMode.OUTPUT && block.role() == SlotRole.INPUT) {
                    yield false;
                }
                if (viewAs == SlotRole.INPUT && role == GenericIoMode.OUTPUT) {
                    yield false;
                }
                if (viewAs == SlotRole.OUTPUT && role == GenericIoMode.INPUT) {
                    yield false;
                }
                yield true;
            }
        };
    }

    public static int overlayColor(SideFaceConfig cfg, MachineLayout layout) {
        Visual visual = visual(cfg, layout);
        return visual.kind() == Kind.OPEN ? visual.rgb() : 0;
    }

    /** Typed sector color via {@link PortColorRegistry}; mixed / unknown → 0. */
    public static int typedColor(SideFaceConfig cfg) {
        String only = null;
        for (String id : cfg.slotBlockFilter()) {
            if (only != null) {
                return 0;
            }
            only = id;
        }
        if (only == null) {
            return 0;
        }
        return PortColorRegistry.colorOf(only);
    }

    public static Component openStateName(
            SideFaceConfig cfg,
            MachineLayout layout,
            boolean hasSpecificInputs,
            boolean hasSpecificOutputs) {
        String only = null;
        for (String id : cfg.slotBlockFilter()) {
            if (only != null) {
                only = null;
                break;
            }
            only = id;
        }
        if (only != null) {
            Component named = PortColorRegistry.nameOf(only);
            if (named != null && PortColorRegistry.colorOf(only) != 0) {
                return named;
            }
        }
        GenericIoMode role = role(cfg, layout);
        String key = switch (role) {
            case INPUT -> hasSpecificInputs ? "input_all" : "input";
            case OUTPUT -> hasSpecificOutputs ? "output_all" : "output";
            case BOTH -> {
                if (hasSpecificInputs && hasSpecificOutputs) {
                    yield "both_all_io";
                }
                if (hasSpecificInputs) {
                    yield "both_all";
                }
                yield "both";
            }
            case null -> "both";
        };
        return Component.translatable("gui.iska_lib.state." + key);
    }

    public static boolean allowsPush(@Nullable GenericIoMode role) {
        return role == GenericIoMode.OUTPUT || role == GenericIoMode.BOTH;
    }

    public static boolean allowsPull(@Nullable GenericIoMode role) {
        return role == GenericIoMode.INPUT || role == GenericIoMode.BOTH;
    }

    public static void applyDefaultTransferFlags(SideFaceConfig cfg, @Nullable GenericIoMode role) {
        cfg.setPushEnabled(false);
        cfg.setPullEnabled(false);
    }

    public static ItemStack firstItem(MachineBlockEntity machine, SideFaceConfig cfg, int lane) {
        if (cfg.mode() == SideMode.LOCK) {
            return ItemStack.EMPTY;
        }
        for (SlotBlock block : machine.machineLayout().itemBlocksForAutomation()) {
            if (block.kind() != SlotResourceKind.ITEM || !cfg.allowsSlotBlock(block.id())) {
                continue;
            }
            GenericIoMode role = role(cfg, machine.machineLayout());
            if (role == GenericIoMode.INPUT && block.role() == SlotRole.OUTPUT) {
                continue;
            }
            if (role == GenericIoMode.OUTPUT && block.role() == SlotRole.INPUT) {
                continue;
            }
            ItemStacksResourceHandler handler = machine.machineStorage().itemHandler(block.id());
            if (handler == null || handler.size() == 0) {
                continue;
            }
            int from = lane >= 0 ? (lane < handler.size() ? lane : 0) : 0;
            int to = lane >= 0 ? from + 1 : handler.size();
            for (int index = from; index < to; index++) {
                var resource = handler.getResource(index);
                long amount = handler.getAmountAsLong(index);
                if (!resource.isEmpty() && amount > 0L) {
                    return resource.toStack(1);
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
