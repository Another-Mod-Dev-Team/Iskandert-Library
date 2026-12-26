package net.unfamily.iskalib.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.claim.AdminClaim;
import net.unfamily.iskalib.claim.AdminClaimShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Full snapshot of Library admin claims for client map overlays.
 */
public record AdminClaimSyncS2CPayload(List<Entry> claims) implements CustomPacketPayload {
    public static final Type<AdminClaimSyncS2CPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(IskaLib.MOD_ID, "admin_claim_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AdminClaimSyncS2CPayload> STREAM_CODEC =
            StreamCodec.composite(
                    Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
                    AdminClaimSyncS2CPayload::claims,
                    AdminClaimSyncS2CPayload::new);

    public static AdminClaimSyncS2CPayload fromClaims(Iterable<AdminClaim> claims) {
        List<Entry> entries = new ArrayList<>();
        for (AdminClaim claim : claims) {
            entries.add(Entry.fromClaim(claim));
        }
        return new AdminClaimSyncS2CPayload(List.copyOf(entries));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Entry(
            String id,
            String dimension,
            String shape,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.of(
                (buf, entry) -> {
                    buf.writeUtf(entry.id());
                    buf.writeUtf(entry.dimension());
                    buf.writeUtf(entry.shape());
                    buf.writeVarInt(entry.minX());
                    buf.writeVarInt(entry.minY());
                    buf.writeVarInt(entry.minZ());
                    buf.writeVarInt(entry.maxX());
                    buf.writeVarInt(entry.maxY());
                    buf.writeVarInt(entry.maxZ());
                },
                buf -> new Entry(
                        buf.readUtf(),
                        buf.readUtf(),
                        buf.readUtf(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt()));

        public static Entry fromClaim(AdminClaim claim) {
            return new Entry(
                    claim.id(),
                    claim.dimension().toString(),
                    claim.shape().name(),
                    claim.minX(),
                    claim.minY(),
                    claim.minZ(),
                    claim.maxX(),
                    claim.maxY(),
                    claim.maxZ());
        }

        public AdminClaimShape shapeEnum() {
            AdminClaimShape parsed = AdminClaimShape.byName(shape);
            return parsed != null ? parsed : AdminClaimShape.BOX;
        }

        public int color() {
            int hash = id.hashCode();
            int r = 80 + (hash & 0x7F);
            int g = 80 + ((hash >> 8) & 0x7F);
            int b = 80 + ((hash >> 16) & 0x7F);
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }

        public boolean coversChunk(int chunkX, int chunkZ) {
            AdminClaimShape parsed = shapeEnum();
            if (parsed == AdminClaimShape.BOX) {
                int minCx = minX >> 4;
                int maxCx = maxX >> 4;
                int minCz = minZ >> 4;
                int maxCz = maxZ >> 4;
                return chunkX >= minCx && chunkX <= maxCx && chunkZ >= minCz && chunkZ <= maxCz;
            }
            return chunkX >= minX && chunkX <= maxX && chunkZ >= minZ && chunkZ <= maxZ;
        }

        public int blockMinX() {
            return shapeEnum() == AdminClaimShape.BOX ? minX : minX << 4;
        }

        public int blockMaxX() {
            return shapeEnum() == AdminClaimShape.BOX ? maxX : (maxX << 4) + 15;
        }

        public int blockMinZ() {
            return shapeEnum() == AdminClaimShape.BOX ? minZ : minZ << 4;
        }

        public int blockMaxZ() {
            return shapeEnum() == AdminClaimShape.BOX ? maxZ : (maxZ << 4) + 15;
        }
    }
}
