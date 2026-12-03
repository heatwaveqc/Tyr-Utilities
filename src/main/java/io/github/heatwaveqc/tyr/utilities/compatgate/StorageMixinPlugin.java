package io.github.heatwaveqc.tyr.utilities.compatgate;
import java.util.Map;
public final class StorageMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String,Map<String,String>> requirements() {
        return Map.ofEntries(
            Map.entry("PortableStorageBundleInsertionMixin", Map.of()),
            Map.entry("PortableStorageShulkerSlotMixin", Map.of()),
            Map.entry("PortableStorageShulkerHopperMixin", Map.of()),
            Map.entry("PortableStorageMalumPouchMixin", Map.of("malum", "1.8.2")),
            Map.entry("PortableStorageOccultismSatchelMixin", Map.of("occultism", "1.227.0")),
            Map.entry("PortableStorageBotaniaBackedInventoryMixin", Map.of("botania", "2.0.2", "extrabotany", "1.0.4")),
            Map.entry("PortableStorageMiniHandbagMenuMixin", Map.of("botania", "2.0.2", "extrabotany", "1.0.4"))
        );
    }
}
