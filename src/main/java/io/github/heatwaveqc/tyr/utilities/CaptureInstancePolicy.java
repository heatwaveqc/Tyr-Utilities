package io.github.heatwaveqc.tyr.utilities;

import java.util.concurrent.Callable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/** Capture and charm restrictions only; never intercept actual entity spawning, death, or loot generally. */
public final class CaptureInstancePolicy {
    private static final String DOLORIS = "neovitae:daemonium_doloris";
    private static final String NATIVE_CLASS = "com.breakinblocks.neovitae.common.entity.mob.DaemoniumDolorisEntity";
    // Only explicitly audited native ABI versions; unknown releases remain fail-closed.
    private static boolean reviewedNeoVersion(String version) {
        return "1.1.53".equals(version) || "1.1.54".equals(version) || "1.1.55".equals(version);
    }

    private CaptureInstancePolicy() {}

    /** Unknown Foreman discriminator is fail-closed for this exact shared entity type. */
    public static boolean denyForeman(Entity entity) {
        if (!DOLORIS.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString())) return false;
        if (!entity.getClass().getName().equals(NATIVE_CLASS)) return true;
        String version = ModList.get().getModContainerById("neovitae")
                .map(c -> c.getModInfo().getVersion().toString()).orElse(null);
        return denyReviewedForeman(version, () -> entity.getClass().getMethod("isForeman").invoke(entity));
    }

    /** Fail closed for an unknown native version, discriminator failure or non-boolean result. */
    static boolean denyReviewedForeman(String version, Callable<Object> discriminator) {
        if (!reviewedNeoVersion(version)) return true;
        try {
            return !Boolean.FALSE.equals(discriminator.call());
        } catch (Exception | LinkageError ex) {
            return true;
        }
    }

    /** The typed fragment contains a registry ID, not the original entity instance. */
    public static boolean denyFragmentEgg(ResourceLocation id) {
        return CompatibilityConfig.reliquaryCapture() && ModList.get().isLoaded("apothic_spawners") && CapturingPolicy.blocked(id);
    }

    public static boolean denyCharm(Entity entity) {
        return CompatibilityConfig.reliquaryCapture() && (denyForeman(entity) || (ModList.get().isLoaded("apothic_spawners") && CapturingPolicy.blocked(entity.getType())));
    }
}
