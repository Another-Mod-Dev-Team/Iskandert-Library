package net.unfamily.iskalib.claim;

public enum AdminClaimShape {
    CHUNK,
    BOX,
    CUBIC;

    public static AdminClaimShape byName(String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw.trim().toLowerCase()) {
            case "chunk", "chunks" -> CHUNK;
            case "box" -> BOX;
            case "cubic" -> CUBIC;
            default -> null;
        };
    }
}
