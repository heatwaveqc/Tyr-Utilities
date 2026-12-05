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
    @Test void reviewedNeoVersionsDistinguishOrdinaryDolorisFromForeman() {
        for (String version : new String[] {"1.1.53", "1.1.54", "1.1.55"}) {
            assertFalse(CaptureInstancePolicy.denyReviewedForeman(version, () -> false), version);
            assertTrue(CaptureInstancePolicy.denyReviewedForeman(version, () -> true), version);
            assertTrue(CaptureInstancePolicy.denyReviewedForeman(version, () -> null), version);
            assertTrue(CaptureInstancePolicy.denyReviewedForeman(version, () -> "false"), version);
        }
    }
    @Test void unknownOrBrokenForemanDiscriminatorFailsClosed() {
        for (String version : new String[] {null, "1.1.52", "1.1.56", "1.1.55-beta"}) {
            assertTrue(CaptureInstancePolicy.denyReviewedForeman(version, () -> {
                fail("Unreviewed version must not invoke native discriminator");
                return false;
            }));
        }
        assertTrue(CaptureInstancePolicy.denyReviewedForeman("1.1.55", () -> { throw new NoSuchMethodException(); }));
        assertTrue(CaptureInstancePolicy.denyReviewedForeman("1.1.55", () -> { throw new LinkageError(); }));
        assertTrue(CaptureInstancePolicy.denyReviewedForeman("1.1.55", () -> { throw new IllegalStateException(); }));
    }
}
