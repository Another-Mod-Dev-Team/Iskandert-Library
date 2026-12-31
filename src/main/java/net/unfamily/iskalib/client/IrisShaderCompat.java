package net.unfamily.iskalib.client;

import java.lang.reflect.Method;
import net.minecraft.client.renderer.RenderType;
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
     * Area borders emit {@code LevelRenderer.addChainedFilledBoxVertices}, which is a
     * {@code TRIANGLE_STRIP}. {@code debugFilledBox()} matches that mode and uses
     * {@code POSITION_COLOR}; Iris 1.21.1 already overrides {@code getPositionColorShader()}.
     * Vanilla {@code lightning()} is {@code QUADS}, so the strip vertices become scrambled faces.
     */
    public static RenderType overlayQuads() {
        return RenderType.debugFilledBox();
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
