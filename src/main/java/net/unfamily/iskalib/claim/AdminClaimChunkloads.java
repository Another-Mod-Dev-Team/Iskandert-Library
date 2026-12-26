package net.unfamily.iskalib.claim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.registries.Registries;
import net.unfamily.iskalib.IskaLibConfig;

import java.util.HashSet;
import java.util.Set;

/**
 * Force-loads admin claim chunks when config allows it. Off by default.
 */
public final class AdminClaimChunkloads {
    private static final Set<String> ACTIVE = new HashSet<>();

    private AdminClaimChunkloads() {}

    public static void refresh(MinecraftServer server) {
        if (server == null) {
            return;
        }
        clear(server);
        if (!chunkloadEnabled() || !AdminClaimApi.enforcementEnabled()) {
            return;
        }
        int cap = maxChunkloads();
        int used = 0;
        for (AdminClaim claim : AdminClaimSavedData.get(server).all()) {
            if (!claim.chunkloaded()) {
                continue;
            }
            ServerLevel level = levelOf(server, claim.dimension());
            if (level == null) {
                continue;
            }
            for (ChunkPos pos : AdminClaimApi.chunkColumns(claim)) {
                if (cap >= 0 && used >= cap) {
                    return;
                }
                String key = claim.dimension() + ":" + pos.x + ":" + pos.z;
                if (ACTIVE.add(key)) {
                    level.setChunkForced(pos.x, pos.z, true);
                    used++;
                }
            }
        }
    }

    public static void clear(MinecraftServer server) {
        if (server == null) {
            ACTIVE.clear();
            return;
        }
        for (String key : Set.copyOf(ACTIVE)) {
            String[] parts = key.split(":");
            if (parts.length < 4) {
                continue;
            }
            ResourceLocation dim = ResourceLocation.fromNamespaceAndPath(parts[0], parts[1]);
            int cx = Integer.parseInt(parts[2]);
            int cz = Integer.parseInt(parts[3]);
            ServerLevel level = levelOf(server, dim);
            if (level != null) {
                level.setChunkForced(cx, cz, false);
            }
        }
        ACTIVE.clear();
    }

    private static ServerLevel levelOf(MinecraftServer server, ResourceLocation dim) {
        ResourceKey<net.minecraft.world.level.Level> key = ResourceKey.create(Registries.DIMENSION, dim);
        return server.getLevel(key);
    }

    private static boolean chunkloadEnabled() {
        if (!IskaLibConfig.SPEC.isLoaded()) {
            return IskaLibConfig.ADMIN_CHUNKLOAD_ENABLED.getDefault();
        }
        return IskaLibConfig.ADMIN_CHUNKLOAD_ENABLED.get();
    }

    private static int maxChunkloads() {
        if (!IskaLibConfig.SPEC.isLoaded()) {
            return IskaLibConfig.MAX_ADMIN_CHUNKLOADS.getDefault();
        }
        return IskaLibConfig.MAX_ADMIN_CHUNKLOADS.get();
    }
}
