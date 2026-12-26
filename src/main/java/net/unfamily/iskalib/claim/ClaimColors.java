package net.unfamily.iskalib.claim;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.DyeColor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Parses admin-claim overlay colors from hex or vanilla names.
 * Unset claims keep the historical id-hash color.
 */
public final class ClaimColors {
    private ClaimColors() {}

    public static int hashColor(String id) {
        int hash = id == null ? 0 : id.hashCode();
        int r = 80 + (hash & 0x7F);
        int g = 80 + ((hash >> 8) & 0x7F);
        int b = 80 + ((hash >> 16) & 0x7F);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static String formatHex(int argb) {
        return String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
    }

    /**
     * @return ARGB with opaque alpha when the input omitted alpha
     * @throws IllegalArgumentException when the value is not a known name or hex color
     */
    public static int parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("empty");
        }
        String value = raw.trim();
        Integer hex = parseHex(value);
        if (hex != null) {
            return hex;
        }
        String name = normalizeName(value);
        if ("dar_red".equals(name)) {
            name = "dark_red";
        }
        ChatFormatting formatting = ChatFormatting.getByName(name);
        if (formatting != null && formatting.getColor() != null) {
            return 0xFF000000 | (formatting.getColor() & 0xFFFFFF);
        }
        DyeColor dye = DyeColor.byName(name, null);
        if (dye == null) {
            dye = DyeColor.byName(name.replace('_', ' '), null);
        }
        if (dye != null) {
            return 0xFF000000 | (dye.getTextureDiffuseColor() & 0xFFFFFF);
        }
        throw new IllegalArgumentException(raw);
    }

    public static List<String> suggestions() {
        Set<String> names = new LinkedHashSet<>();
        for (ChatFormatting formatting : ChatFormatting.values()) {
            if (formatting.getColor() != null && formatting.getName() != null) {
                names.add(formatting.getName());
            }
        }
        for (DyeColor dye : DyeColor.values()) {
            names.add(dye.getSerializedName());
        }
        names.add("#FF0000");
        names.add("#3A7BD5");
        return new ArrayList<>(names);
    }

    private static String normalizeName(String raw) {
        return raw.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
    }

    private static Integer parseHex(String raw) {
        String hex = raw;
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        } else if (hex.regionMatches(true, 0, "0x", 0, 2)) {
            hex = hex.substring(2);
        } else if (!hex.chars().allMatch(c -> Character.digit(c, 16) >= 0)) {
            return null;
        } else if (hex.length() != 6 && hex.length() != 8) {
            return null;
        }
        if (hex.length() != 6 && hex.length() != 8) {
            return null;
        }
        try {
            long parsed = Long.parseLong(hex, 16);
            if (hex.length() == 6) {
                return 0xFF000000 | (int) parsed;
            }
            return (int) parsed;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
