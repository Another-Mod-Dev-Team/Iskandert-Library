package net.unfamily.iskalib.integration.yawp;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.util.List;
import java.util.Optional;

/**
 * Light YAWP adapter: a position inside a <em>local</em> region counts as claimed.
 * Dimensional / global regions are ignored so a tracked dimension is not treated as fully claimed.
 * The Library does not create, edit, or delete YAWP regions.
 */
public final class YawpClaimsBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "yawp";
    private static final String CLS_MANAGER = "de.z0rdak.yawp.api.core.RegionManager";

    private YawpClaimsBridge() {}

    public static boolean isAvailable() {
        try {
            if (!ModList.get().isLoaded(MOD_ID)) {
                return false;
            }
            Class.forName(CLS_MANAGER, false, YawpClaimsBridge.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isClaimed(ServerLevel level, BlockPos pos) {
        return localRegionAt(level, pos) != null;
    }

    public static Optional<String> ownerKey(ServerLevel level, BlockPos pos) {
        Object region = localRegionAt(level, pos);
        if (region == null) {
            return Optional.empty();
        }
        try {
            Object name = region.getClass().getMethod("getName").invoke(region);
            if (name != null) {
                return Optional.of(name.toString());
            }
        } catch (Throwable t) {
            LOGGER.debug("YAWP owner key failed: {}", t.getMessage());
        }
        return Optional.of("yawp");
    }

    private static Object localRegionAt(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null || !isAvailable()) {
            return null;
        }
        try {
            Class<?> managerClass = Class.forName(CLS_MANAGER);
            Object manager = managerClass.getMethod("get").invoke(null);
            ResourceKey<Level> dim = level.dimension();
            Object apiOpt = manager.getClass().getMethod("getDimRegionApi", ResourceKey.class).invoke(manager, dim);
            if (!(apiOpt instanceof Optional<?> optional) || optional.isEmpty()) {
                return null;
            }
            Object api = optional.get();
            Object has = api.getClass().getMethod("hasRegionAt", BlockPos.class).invoke(api, pos);
            if (!(has instanceof Boolean claimed) || !claimed) {
                return null;
            }
            Object regions = api.getClass().getMethod("getRegionsAt", BlockPos.class).invoke(api, pos);
            if (regions instanceof List<?> list && !list.isEmpty()) {
                return list.getFirst();
            }
            return api;
        } catch (Throwable t) {
            LOGGER.debug("YAWP region lookup failed: {}", t.getMessage());
            return null;
        }
    }
}
