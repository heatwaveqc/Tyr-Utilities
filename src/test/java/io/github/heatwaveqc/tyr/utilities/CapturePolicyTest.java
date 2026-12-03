package io.github.heatwaveqc.tyr.utilities;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CapturePolicyTest {
    @Test void unknownEntityIdFailsClosedInNativeTagPolicy() {
        assertTrue(CapturingPolicy.blocked(ResourceLocation.fromNamespaceAndPath("tyr_utilities", "unregistered_fixture")));
    }
    @Test void missingOptionalProviderAndUnloadedConfigDoNotActivateCapture() {
        assertFalse(CompatibilityConfig.reliquaryCapture());
        assertFalse(CompatibilityConfig.evilcraftCapture());
        assertFalse(CaptureInstancePolicy.denyFragmentEgg(ResourceLocation.fromNamespaceAndPath("tyr_utilities", "unregistered_fixture")));
        assertFalse(EvilCraftReplicationPolicy.blocked(null));
    }
}
