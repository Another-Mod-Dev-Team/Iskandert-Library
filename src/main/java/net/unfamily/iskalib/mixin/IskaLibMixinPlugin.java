package net.unfamily.iskalib.mixin;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Skips map overlay mixins when the matching map mod is absent.
 */
public final class IskaLibMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("XaeroWorldMapHighlighterMixin")) {
            return isModLoaded("xaeroworldmap");
        }
        if (mixinClassName.endsWith("XaeroMinimapHighlighterMixin")) {
            return isModLoaded("xaerominimap");
        }
        if (mixinClassName.endsWith("AtlasWorldMapScreenMixin")
                || mixinClassName.endsWith("AtlasClaimsLinkMixin")) {
            return isModLoaded("embersatlas");
        }
        if (mixinClassName.endsWith("FtbRegionMapPanelMixin")
                || mixinClassName.endsWith("FtbChunksClientMinimapMixin")) {
            return isModLoaded("ftbchunks");
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    private static boolean isModLoaded(String modId) {
        try {
            return LoadingModList.get().getModFileById(modId) != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
