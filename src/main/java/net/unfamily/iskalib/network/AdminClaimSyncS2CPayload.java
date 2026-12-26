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
            int maxZ,
            int color) {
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
                    buf.writeInt(entry.color());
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
                        buf.readVarInt(),
                        buf.readInt()));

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
                    claim.maxZ(),
                    claim.color());
        }

        public AdminClaimShape shapeEnum() {
            AdminClaimShape parsed = AdminClaimShape.byName(shape);
            return parsed != null ? parsed : AdminClaimShape.BOX;
        }

        public boolean coversChunk(int chunkX, int chunkZ) {
            AdminClaimShape parsed = shapeEnum();
            int x0 = Math.min(minX, maxX);
            int x1 = Math.max(minX, maxX);
            int z0 = Math.min(minZ, maxZ);
            int z1 = Math.max(minZ, maxZ);
            if (parsed == AdminClaimShape.BOX) {
                int minCx = x0 >> 4;
                int maxCx = x1 >> 4;
                int minCz = z0 >> 4;
                int maxCz = z1 >> 4;
                return chunkX >= minCx && chunkX <= maxCx && chunkZ >= minCz && chunkZ <= maxCz;
            }
            return chunkX >= x0 && chunkX <= x1 && chunkZ >= z0 && chunkZ <= z1;
        }

        public boolean overlapsChunkRegion(int regionX, int regionZ, int regionChunks) {
            int size = Math.max(1, regionChunks);
            int minCx = regionX * size;
            int maxCx = minCx + size - 1;
            int minCz = regionZ * size;
            int maxCz = minCz + size - 1;
            for (int cx = minCx; cx <= maxCx; cx++) {
                for (int cz = minCz; cz <= maxCz; cz++) {
                    if (coversChunk(cx, cz)) {
                        return true;
                    }
                }
            }
            return false;
        }

        public int blockMinX() {
            int x0 = Math.min(minX, maxX);
            return shapeEnum() == AdminClaimShape.BOX ? x0 : x0 << 4;
        }

        public int blockMaxX() {
            int x1 = Math.max(minX, maxX);
            return shapeEnum() == AdminClaimShape.BOX ? x1 : (x1 << 4) + 15;
        }

        public int blockMinZ() {
            int z0 = Math.min(minZ, maxZ);
            return shapeEnum() == AdminClaimShape.BOX ? z0 : z0 << 4;
        }

        public int blockMaxZ() {
            int z1 = Math.max(minZ, maxZ);
            return shapeEnum() == AdminClaimShape.BOX ? z1 : (z1 << 4) + 15;
        }
    }
}
