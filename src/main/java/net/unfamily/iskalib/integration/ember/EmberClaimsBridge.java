package net.unfamily.iskalib.integration.ember;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.UUID;

/**
 * Optional Ember's Teams and Claims claim bridge. No hard references to Ember types.
 */
public final class EmberClaimsBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "embersteamsandclaims";
    private static final String CLS_STORE = "dev.tysontheember.embersteamsandclaims.claim.ClaimStore";

    private EmberClaimsBridge() {}

    public static boolean isAvailable() {
        try {
            if (!ModList.get().isLoaded(MOD_ID)) {
                return false;
            }
            Class.forName(CLS_STORE, false, EmberClaimsBridge.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isClaimed(ServerLevel level, BlockPos pos) {
        return claimAt(level, pos) != null;
    }

    public static Optional<String> ownerKey(ServerLevel level, BlockPos pos) {
        Object claim = claimAt(level, pos);
        if (claim == null) {
            return Optional.empty();
        }
        try {
            Object team = claim.getClass().getMethod("team").invoke(claim);
            if (team instanceof UUID uuid) {
                return Optional.of(uuid.toString());
            }
            if (team != null) {
                return Optional.of(team.toString());
            }
        } catch (Throwable t) {
            LOGGER.debug("Ember claim owner key failed: {}", t.getMessage());
        }
        return Optional.of("embersteamsandclaims");
    }

    private static Object claimAt(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null || !isAvailable()) {
            return null;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return null;
        }
        try {
            Class<?> storeClass = Class.forName(CLS_STORE);
            Object store = storeClass.getMethod("get", MinecraftServer.class).invoke(null, server);
            ResourceLocation dim = level.dimension().location();
            ChunkPos chunk = new ChunkPos(pos);
            return store.getClass().getMethod("get", ResourceLocation.class, ChunkPos.class).invoke(store, dim, chunk);
        } catch (Throwable t) {
            LOGGER.debug("Ember claim lookup failed: {}", t.getMessage());
            return null;
        }
    }
}
