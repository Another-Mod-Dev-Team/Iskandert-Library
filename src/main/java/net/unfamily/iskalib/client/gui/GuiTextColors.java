package net.unfamily.iskalib.client.gui;

/**
 * Opaque ARGB colors for {@link net.minecraft.client.gui.GuiGraphicsExtractor#text} in Minecraft 26+.
 * 24-bit values like {@code 0x404040} are interpreted as ARGB with alpha 0 and render invisible.
 */
public final class GuiTextColors {
    /** Dark label on light GUI panels (title, inventory, energy, lane). */
    public static final int TITLE = 0xFF404040;
    public static final int BODY = 0xFF404040;
    /** Unknown Flux acronym color ({@code #21497B}). */
    public static final int UF = 0xFF21497B;
    /** Light label on the dark Sides config panel header. */
    public static final int PANEL_LIGHT = 0xFFE0E0E0;
    public static final int WHITE = 0xFFFFFFFF;

    private GuiTextColors() {}
}
