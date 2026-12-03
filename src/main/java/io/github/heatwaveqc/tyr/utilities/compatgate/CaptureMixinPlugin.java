package io.github.heatwaveqc.tyr.utilities.compatgate;
import java.util.Map;
public final class CaptureMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String,Map<String,String>> requirements() {
        return Map.ofEntries(
            Map.entry("EvilCraftVengeanceSpiritMixin", Map.of("evilcraft", "1.2.102")),
            Map.entry("EvilCraftRandomSpiritMixin", Map.of("evilcraft", "1.2.102")),
            Map.entry("EvilCraftSpiritFurnaceMixin", Map.of("evilcraft", "1.2.102")),
            Map.entry("EvilCraftSpiritReanimatorMixin", Map.of("evilcraft", "1.2.102")),
            Map.entry("ReliquaryCaptureMixin", Map.of("reliquary", "2.0.85.1599")),
            Map.entry("ReliquaryFragmentEggMixin", Map.of("reliquary", "2.0.85.1599"))
        );
    }
}
