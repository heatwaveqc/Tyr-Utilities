package io.github.heatwaveqc.tyr.utilities.shop;

import net.minecraft.core.RegistryAccess;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Use the live server registry for server-thread ItemStack persistence.
 * Remote client/no-server contexts retain Q Shop's original access. */
public final class ShopRegistryAccess {
    private ShopRegistryAccess() {}
    public static RegistryAccess forCodec(RegistryAccess fallback) {
        var server = ServerLifecycleHooks.getCurrentServer();
        return io.github.heatwaveqc.tyr.utilities.CompatibilityConfig.qshopCodec() && server != null && server.isSameThread() ? server.registryAccess() : fallback;
    }
}
