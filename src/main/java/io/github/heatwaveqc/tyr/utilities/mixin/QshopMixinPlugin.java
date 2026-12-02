package io.github.heatwaveqc.tyr.utilities.mixin;
import java.util.Map;
public final class QshopMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String,Map<String,String>> requirements() {
        return Map.ofEntries(
            Map.entry("QShopRegistryCodecMixin", Map.of("qshop", "1.8.5"))
        );
    }
}
