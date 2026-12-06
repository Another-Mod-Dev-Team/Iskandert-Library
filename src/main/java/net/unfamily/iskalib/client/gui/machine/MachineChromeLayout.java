package net.unfamily.iskalib.client.gui.machine;

/**
 * Shared machine GUI chrome: base size, config/modules panels, blue/green zones, face cross,
 * push/pull/reset row. Consumer mods keep their own IO grid constants (foundry/injector/…).
 */
public final class MachineChromeLayout {
    public static final int BASE_WIDTH = 320;
    public static final int BASE_HEIGHT = 256;

    public static final int CONFIG_PANEL_W = 110;
    public static final int CONFIG_PANEL_H = 126;
    public static final int CONFIG_EXTEND_X = 32;
    public static final int OPEN_WIDTH = BASE_WIDTH + CONFIG_EXTEND_X;
    public static final int CONFIG_PANEL_X = OPEN_WIDTH - CONFIG_PANEL_W;
    public static final int CONFIG_PANEL_Y = BASE_HEIGHT - CONFIG_PANEL_H;

    public static final int BLUE_X = 5;
    public static final int BLUE_Y = 19;
    public static final int BLUE_W = BASE_WIDTH - 5 - 5;
    public static final int BLUE_H = 107;

    public static final int MACHINE_SLOT = 18;
    public static final int PROGRESS_W = 18;
    public static final int PROGRESS_H = 18;
    public static final int ENERGY_BAR_W = 20;
    public static final int ENERGY_BAR_H = 40;
    public static final int BLUE_ROW_GAP = 8;
    public static final int MODULES_CONTENT_GAP = 2;
    public static final int MODULES_OVERLAP_RIGHT = CONFIG_PANEL_W - CONFIG_EXTEND_X;
    public static final int BLUE_CONTENT_MIN_X = MODULES_OVERLAP_RIGHT + MODULES_CONTENT_GAP;

    public static final int SLOT_HIT_SIZE = 16;
    public static final int SLOT_HIT_INSET = (MACHINE_SLOT - SLOT_HIT_SIZE) / 2;

    public static final int TITLE_Y = 6;
    public static final int CLOSE_BTN = 12;
    public static final int CLOSE_X = BASE_WIDTH - CLOSE_BTN - 5;
    public static final int CLOSE_Y = 5;

    public static final int GREEN_X = BLUE_CONTENT_MIN_X;
    public static final int GREEN_Y = 130;
    public static final int GREEN_W = CONFIG_PANEL_X - MODULES_CONTENT_GAP - GREEN_X;
    public static final int GREEN_H = 34;
    public static final int GREEN_PAD = 4;

    public static final int ACTION_BTN = 18;

    public static final int TOGGLE_X = 241;
    public static final int TOGGLE_Y = 130;
    public static final int TOGGLE_W = 70;
    public static final int TOGGLE_H = 16;

    public static final int INV_SLOT_X = 80;
    public static final int INV_SLOT_Y = 171;
    public static final int SLOT_SIZE = 18;
    public static final int HOTBAR_GAP = 4;
    public static final int HOTBAR_Y = INV_SLOT_Y + 3 * SLOT_SIZE + HOTBAR_GAP;

    public static final int FACE_BTN = 18;
    public static final int FACE_TOP_X = CONFIG_PANEL_X + 46;
    public static final int FACE_TOP_Y = CONFIG_PANEL_Y + 29;
    public static final int FACE_LEFT_X = CONFIG_PANEL_X + 26;
    public static final int FACE_LEFT_Y = CONFIG_PANEL_Y + 49;
    public static final int FACE_FRONT_X = CONFIG_PANEL_X + 46;
    public static final int FACE_FRONT_Y = CONFIG_PANEL_Y + 49;
    public static final int FACE_RIGHT_X = CONFIG_PANEL_X + 66;
    public static final int FACE_RIGHT_Y = CONFIG_PANEL_Y + 49;
    public static final int FACE_BOTTOM_X = CONFIG_PANEL_X + 46;
    public static final int FACE_BOTTOM_Y = CONFIG_PANEL_Y + 69;
    public static final int FACE_BACK_X = CONFIG_PANEL_X + 66;
    public static final int FACE_BACK_Y = CONFIG_PANEL_Y + 69;

    public static final int PUSH_X = CONFIG_PANEL_X + 26;
    public static final int PULL_X = CONFIG_PANEL_X + 46;
    public static final int RESET_X = CONFIG_PANEL_X + 66;
    public static final int ACTION_Y = CONFIG_PANEL_Y + 91;

    public static final int BACK_W = 12;
    public static final int BACK_H = FACE_BTN;
    public static final int BACK_X = FACE_LEFT_X - BACK_W - 2;
    public static final int BACK_Y = ACTION_Y;

    public static final int LANE_PREV_X = GREEN_X + GREEN_PAD;
    public static final int LANE_LABEL_W = 40;
    public static final int LANE_NEXT_X = LANE_PREV_X + ACTION_BTN + GREEN_PAD + LANE_LABEL_W + GREEN_PAD;
    public static final int LANE_LABEL_CENTER_X = LANE_PREV_X + ACTION_BTN + GREEN_PAD + LANE_LABEL_W / 2;
    public static final int AUTO_SPLIT_X = GREEN_X + GREEN_W - GREEN_PAD - ACTION_BTN;
    public static final int ECHO_LABEL_CENTER_X = (LANE_NEXT_X + ACTION_BTN + AUTO_SPLIT_X) / 2;
    public static final int GREEN_BTN_Y = GREEN_Y + 8;
    public static final int GREEN_OVERFLOW_Y = GREEN_BTN_Y + ACTION_BTN + 2;

    public static final int MODULE_PANEL_W = CONFIG_PANEL_W;
    public static final int MODULE_PANEL_H = CONFIG_PANEL_H;
    public static final int MODULE_EXTEND_X = CONFIG_EXTEND_X;
    public static final int MODULE_PANEL_X = -MODULE_EXTEND_X;
    public static final int MODULE_PANEL_Y = CONFIG_PANEL_Y;

    private MachineChromeLayout() {}
}
