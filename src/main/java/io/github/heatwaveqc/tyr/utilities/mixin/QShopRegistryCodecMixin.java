package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.shop.ShopRegistryAccess;
import net.minecraft.core.RegistryAccess;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Q Shop 1.8.5 uses built-in-only registry access for persisted ItemStacks;
 * enchanted gear needs dynamic enchantment registry holders. Server thread
 * only; do not replace the global field or change transaction matching. */
@Mixin(targets = "com.qshop.shop.ShopJson", remap = false)
public abstract class QShopRegistryCodecMixin {
    @Shadow @Final private static RegistryAccess REGISTRY_ACCESS;

    @Redirect(method = {"stackToBase64", "stackFromBase64"},
        at = @At(value = "FIELD", target = "Lcom/qshop/shop/ShopJson;REGISTRY_ACCESS:Lnet/minecraft/core/RegistryAccess;",
            opcode = Opcodes.GETSTATIC, remap = false), remap = false, require = 2)
    private static RegistryAccess tmm$liveRegistryAccess() {
        return ShopRegistryAccess.forCodec(REGISTRY_ACCESS);
    }
}
