package io.github.heatwaveqc.tyr.utilities.compatgate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ExactProviderMixinPluginTest {
    @Test void providerConjunctionFailsClosed() {
        var required = Map.of("occultism", "1.227.0", "neovitae", "1.1.54");
        assertFalse(ExactProviderMixinPlugin.supports(required, Map.of()));
        assertFalse(ExactProviderMixinPlugin.supports(required, Map.of("occultism", "1.227.0")));
        assertFalse(ExactProviderMixinPlugin.supports(required, Map.of("occultism", "1.227.0", "neovitae", "1.1.55")));
        assertTrue(ExactProviderMixinPlugin.supports(required, Map.of("occultism", "1.227.0", "neovitae", "1.1.54", "unrelated", "9")));
        assertTrue(ExactProviderMixinPlugin.supports(Map.of(), Map.of()));
    }
    @Test void independentlyRegisteredFeatureAddsItsOwnPolicy() {
        ExactProviderMixinPlugin extension = new ExactProviderMixinPlugin() {
            @Override protected Map<String,Map<String,String>> requirements() { return Map.of("NewFeatureMixin", Map.of()); }
        };
        assertTrue(extension.shouldApplyMixin("example.Target", "example.NewFeatureMixin"));
        assertFalse(extension.shouldApplyMixin("example.Target", "example.UnknownMixin"));
        assertTrue(new FlasksMixinPlugin().requirements().containsKey("IronsAlchemistFlaskSafetyMixin"));
    }
    @Test void allDeclaredFeatureGatesRejectMissingOrDifferentVersions() {
        for (var plugin : java.util.List.of(new FlasksMixinPlugin(), new QshopMixinPlugin(),
                new StorageMixinPlugin(), new CharmsMixinPlugin(), new CaptureMixinPlugin())) {
            for (var required : plugin.requirements().values()) {
                assertTrue(ExactProviderMixinPlugin.supports(required, required));
                for (String id : required.keySet()) {
                    var missing = new java.util.HashMap<>(required);
                    missing.remove(id);
                    assertFalse(ExactProviderMixinPlugin.supports(required, missing));
                    var wrong = new java.util.HashMap<>(required);
                    wrong.put(id, "unreviewed-version");
                    assertFalse(ExactProviderMixinPlugin.supports(required, wrong));
                }
            }
        }
    }
}
