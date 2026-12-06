package net.unfamily.iskalib.client.gui.machine;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Multi-color oblique fill + border for side-config slot activation overlays.
 * Colors are RGB (no alpha); alpha for fills is passed separately.
 */
public final class SideConfigSlotOverlay {
    private SideConfigSlotOverlay() {}

    /** Full-rect wash with oblique multi-color bands ({@code alpha} in high byte, e.g. {@code 0x66}). */
    public static void blitObliqueFill(
            GuiGraphicsExtractor graphics, int x, int y, int w, int h, int[] colors, int alpha) {
        if (colors == null || colors.length == 0 || w <= 0 || h <= 0) {
            return;
        }
        int n = colors.length;
        int maxDiag = Math.max(1, w + h - 2);
        int a = (alpha & 0xFF) << 24;
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int rgb = colors[obliqueBand(px, py, w, h, n, maxDiag)] & 0xFFFFFF;
                graphics.fill(x + px, y + py, x + px + 1, y + py + 1, a | rgb);
            }
        }
    }

    /** Border with oblique color bands when multiple sides influence the same slot. */
    public static void blitObliqueBorder(
            GuiGraphicsExtractor graphics, int x, int y, int w, int h, int[] colors, int thickness) {
        if (colors == null || colors.length == 0 || w <= 0 || h <= 0) {
            return;
        }
        int n = colors.length;
        int maxDiag = Math.max(1, w + h - 2);
        for (int t = 0; t < thickness; t++) {
            for (int i = t; i < w - t; i++) {
                int topColor = colors[obliqueBand(i, t, w, h, n, maxDiag)];
                int botColor = colors[obliqueBand(i, h - 1 - t, w, h, n, maxDiag)];
                graphics.fill(x + i, y + t, x + i + 1, y + t + 1, 0xFF000000 | topColor);
                graphics.fill(x + i, y + h - 1 - t, x + i + 1, y + h - t, 0xFF000000 | botColor);
            }
            for (int j = t; j < h - t; j++) {
                int leftColor = colors[obliqueBand(t, j, w, h, n, maxDiag)];
                int rightColor = colors[obliqueBand(w - 1 - t, j, w, h, n, maxDiag)];
                graphics.fill(x + t, y + j, x + t + 1, y + j + 1, 0xFF000000 | leftColor);
                graphics.fill(x + w - 1 - t, y + j, x + w - t, y + j + 1, 0xFF000000 | rightColor);
            }
        }
    }

    public static int obliqueBand(int px, int py, int w, int h, int n, int maxDiag) {
        int diag = Math.min(maxDiag, Math.max(0, px + py));
        return Math.min(n - 1, diag * n / (maxDiag + 1));
    }
}
