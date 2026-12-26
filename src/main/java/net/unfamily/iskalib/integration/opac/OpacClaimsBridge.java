package net.unfamily.iskalib.integration.opac;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.UUID;

/**
 * Optional Open Parties and Claims claim bridge. No hard references to OPAC types.
 */
public final class OpacClaimsBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "openpartiesandclaims";
    private static final String CLS_API = "xaero.pac.common.server.api.OpenPACServerAPI";

    private OpacClaimsBridge() {}

    public static boolean isAvailable() {
        try {
            if (!ModList.get().isLoaded(MOD_ID)) {
                return false;
            }
            Class.forName(CLS_API, false, OpacClaimsBridge.class.getClassLoader());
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
            Object id = claim.getClass().getMethod("getPlayerId").invoke(claim);
            if (id instanceof UUID uuid) {
                return Optional.of(uuid.toString());
            }
            if (id != null) {
                return Optional.of(id.toString());
            }
        } catch (Throwable t) {
            LOGGER.debug("OPAC owner key failed: {}", t.getMessage());
        }
        return Optional.of("openpartiesandclaims");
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
            Class<?> apiClass = Class.forName(CLS_API);
            Object api = apiClass.getMethod("get", MinecraftServer.class).invoke(null, server);
            Object manager = api.getClass().getMethod("getServerClaimsManager").invoke(api);
            ResourceLocation dim = level.dimension().location();
            return manager.getClass()
                    .getMethod("get", ResourceLocation.class, BlockPos.class)
                    .invoke(manager, dim, pos);
        } catch (Throwable t) {
            LOGGER.debug("OPAC claim lookup failed: {}", t.getMessage());
            return null;
        }
    }
}
