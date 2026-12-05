package io.github.heatwaveqc.tyr.utilities.compatgate;
import java.util.Map;
public final class FlasksMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String,Map<String,String>> requirements() {
        return Map.ofEntries(
            Map.entry("IronsAlchemistFlaskSafetyMixin", Map.of("irons_spellbooks", "1.21.1-3.16.4", "neovitae", "1.1.54")),
            Map.entry("OccultismPartnerFlaskSafetyMixin", Map.of("occultism", "1.227.0", "neovitae", "1.1.54"))
        );
    }
}
