package net.unfamily.iskalib.claim;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;

/**
 * One admin-only internal claim. Player claims do not exist.
 */
public final class AdminClaim {
    private final String id;
    private final Identifier dimension;
    private final AdminClaimShape shape;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    private boolean protectVanillaExplosions;
    private boolean protectLibraryExplosions;
    private boolean chunkloaded;
    private boolean chunkloadable;
    /** Another Stages lock-rule id bound by command. Empty = no command bind. */
    private String stageRule = "";
    /** Explicit overlay color. {@code null} = historical id-hash color. */
    private Integer color;

    public AdminClaim(
            String id,
            Identifier dimension,
            AdminClaimShape shape,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            boolean protectVanillaExplosions,
            boolean protectLibraryExplosions,
            boolean chunkloaded,
            boolean chunkloadable) {
        this.id = id;
        this.dimension = dimension;
        this.shape = shape;
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
        this.protectVanillaExplosions = protectVanillaExplosions;
        this.protectLibraryExplosions = protectLibraryExplosions;
        this.chunkloaded = chunkloaded;
        this.chunkloadable = chunkloadable;
    }

    public String id() {
        return id;
    }

    public Identifier dimension() {
        return dimension;
    }

    public AdminClaimShape shape() {
        return shape;
    }

    public int minX() {
        return minX;
    }

    public int minY() {
        return minY;
    }

    public int minZ() {
        return minZ;
    }

    public int maxX() {
        return maxX;
    }

    public int maxY() {
        return maxY;
    }

    public int maxZ() {
        return maxZ;
    }

    public boolean protectVanillaExplosions() {
        return protectVanillaExplosions;
    }

    public boolean protectLibraryExplosions() {
        return protectLibraryExplosions;
    }

    public boolean chunkloaded() {
        return chunkloaded;
    }

    public boolean chunkloadable() {
        return chunkloadable;
    }

    public void setProtectVanillaExplosions(boolean value) {
        this.protectVanillaExplosions = value;
    }

    public void setProtectLibraryExplosions(boolean value) {
        this.protectLibraryExplosions = value;
    }

    public void setChunkloaded(boolean value) {
        this.chunkloaded = value;
    }

    public void setChunkloadable(boolean value) {
        this.chunkloadable = value;
    }

    public String stageRule() {
        return stageRule == null ? "" : stageRule;
    }

    public void setStageRule(String value) {
        this.stageRule = value == null ? "" : value.trim();
    }

    public int color() {
        return color != null ? color : ClaimColors.hashColor(id);
    }

    public boolean hasCustomColor() {
        return color != null;
    }

    public void setColor(Integer value) {
        this.color = value;
    }

    public boolean contains(Identifier dim, BlockPos pos) {
        if (dim == null || pos == null || !dimension.equals(dim)) {
            return false;
        }
        return switch (shape) {
            case CHUNK -> {
                ChunkPos chunk = ChunkPos.containing(pos);
                int cMinX = Math.min(minX, maxX);
                int cMaxX = Math.max(minX, maxX);
                int cMinZ = Math.min(minZ, maxZ);
                int cMaxZ = Math.max(minZ, maxZ);
                yield chunk.x() >= cMinX && chunk.x() <= cMaxX && chunk.z() >= cMinZ && chunk.z() <= cMaxZ;
            }
            case BOX -> pos.getX() >= minX && pos.getX() <= maxX
                    && pos.getY() >= minY && pos.getY() <= maxY
                    && pos.getZ() >= minZ && pos.getZ() <= maxZ;
            case CUBIC -> {
                int cx = pos.getX() >> 4;
                int cy = pos.getY() >> 4;
                int cz = pos.getZ() >> 4;
                yield cx >= minX && cx <= maxX && cy >= minY && cy <= maxY && cz >= minZ && cz <= maxZ;
            }
        };
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("dimension", dimension.toString());
        tag.putString("shape", shape.name());
        tag.putInt("minX", minX);
        tag.putInt("minY", minY);
        tag.putInt("minZ", minZ);
        tag.putInt("maxX", maxX);
        tag.putInt("maxY", maxY);
        tag.putInt("maxZ", maxZ);
        tag.putBoolean("protectVanillaExplosions", protectVanillaExplosions);
        tag.putBoolean("protectLibraryExplosions", protectLibraryExplosions);
        tag.putBoolean("chunkloaded", chunkloaded);
        tag.putBoolean("chunkloadable", chunkloadable);
        if (stageRule != null && !stageRule.isBlank()) {
            tag.putString("stageRule", stageRule);
        }
        if (color != null) {
            tag.putInt("color", color);
        }
        return tag;
    }

    public static AdminClaim fromTag(CompoundTag tag) {
        AdminClaimShape shape = AdminClaimShape.byName(tag.getString("shape").orElse("BOX"));
        if (shape == null) {
            shape = AdminClaimShape.BOX;
        }
        Identifier dim = Identifier.parse(tag.getString("dimension").orElse("minecraft:overworld"));
        AdminClaim claim = new AdminClaim(
                tag.getString("id").orElse(""),
                dim,
                shape,
                tag.getInt("minX").orElse(0),
                tag.getInt("minY").orElse(0),
                tag.getInt("minZ").orElse(0),
                tag.getInt("maxX").orElse(0),
                tag.getInt("maxY").orElse(0),
                tag.getInt("maxZ").orElse(0),
                tag.getBoolean("protectVanillaExplosions").orElse(true),
                tag.getBoolean("protectLibraryExplosions").orElse(true),
                tag.getBoolean("chunkloaded").orElse(false),
                tag.getBoolean("chunkloadable").orElse(true));
        claim.setStageRule(tag.getString("stageRule").orElse(""));
        tag.getInt("color").ifPresent(claim::setColor);
        return claim;
    }
}
