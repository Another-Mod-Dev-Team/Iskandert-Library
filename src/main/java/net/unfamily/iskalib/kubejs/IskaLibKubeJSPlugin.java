package net.unfamily.iskalib.kubejs;

import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingRegistry;

/** Soft KubeJS plugin: registers {@code IskaLib} only when KubeJS is present. */
public final class IskaLibKubeJSPlugin implements KubeJSPlugin {
    @Override
    public void registerBindings(BindingRegistry bindings) {
        bindings.add("IskaLib", IskaLibBinding.INSTANCE);
    }
}
