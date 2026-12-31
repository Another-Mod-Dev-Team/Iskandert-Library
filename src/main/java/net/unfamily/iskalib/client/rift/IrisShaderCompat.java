package net.unfamily.iskalib.client.rift;

import java.lang.reflect.Method;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.neoforged.fml.ModList;

/**
 * Optional Iris hook. Reflection keeps the library loadable without Iris.
 */
public final class IrisShaderCompat {
    private static boolean initialized;
    private static Object irisApi;
    private static Method isShaderPackInUse;

    private IrisShaderCompat() {}

    /**
     * POSITION_COLOR quads that Iris can shade. Debug pipelines are not in Iris override lists.
     */
    public static RenderType overlayQuads() {
        return isShaderPackInUse() ? RenderTypes.lightning() : RenderTypes.debugQuads();
    }

    public static boolean isShaderPackInUse() {
        initialize();
        if (irisApi == null || isShaderPackInUse == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(isShaderPackInUse.invoke(irisApi));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    private static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (!ModList.get().isLoaded("iris")) {
            return;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            irisApi = apiClass.getMethod("getInstance").invoke(null);
            isShaderPackInUse = apiClass.getMethod("isShaderPackInUse");
        } catch (ReflectiveOperationException | LinkageError ignored) {
            irisApi = null;
            isShaderPackInUse = null;
        }
    }
}
