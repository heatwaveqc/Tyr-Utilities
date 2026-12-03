package io.github.heatwaveqc.tyr.utilities.compatgate;
import java.util.Map;
public final class CharmsMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String,Map<String,String>> requirements() {
        return Map.ofEntries(
            Map.entry("ApotheosisPotionCharmRecipeMixin", Map.of("apotheosis", "8.9.0")),
            Map.entry("ApotheosisPotionCharmEligibilityMixin", Map.of("apotheosis", "8.9.0")),
            Map.entry("RepairTalismanCharmMixin", Map.of("projecte", "1.1.0", "apotheosis", "8.9.0"))
        );
    }
}
