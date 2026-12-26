package net.unfamily.iskalib.client.claim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.unfamily.iskalib.network.AdminClaimSyncS2CPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Client snapshot of Library admin claims. External claims are never stored here.
 */
public final class ClientAdminClaimCache {
    private static final List<AdminClaimSyncS2CPayload.Entry> CLAIMS = new CopyOnWriteArrayList<>();
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    private ClientAdminClaimCache() {}

    public static void apply(AdminClaimSyncS2CPayload payload) {
        CLAIMS.clear();
        if (payload != null && payload.claims() != null) {
            CLAIMS.addAll(payload.claims());
        }
        for (Runnable listener : LISTENERS) {
            try {
                listener.run();
            } catch (Throwable ignored) {
                // overlay refresh must not break packet handling
            }
        }
    }

    public static void addListener(Runnable listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static List<AdminClaimSyncS2CPayload.Entry> all() {
        return List.copyOf(CLAIMS);
    }

    public static List<AdminClaimSyncS2CPayload.Entry> inDimension(ResourceKey<Level> dimension) {
        if (dimension == null) {
            return List.of();
        }
        ResourceLocation id = dimension.location();
        List<AdminClaimSyncS2CPayload.Entry> out = new ArrayList<>();
        for (AdminClaimSyncS2CPayload.Entry entry : CLAIMS) {
            if (id.toString().equals(entry.dimension())) {
                out.add(entry);
            }
        }
        return out;
    }

    public static AdminClaimSyncS2CPayload.Entry coveringChunk(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        for (AdminClaimSyncS2CPayload.Entry entry : inDimension(dimension)) {
            if (entry.coversChunk(chunkX, chunkZ)) {
                return entry;
            }
        }
        return null;
    }

    public static ResourceKey<Level> dimensionKey(String raw) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(raw));
    }
}
