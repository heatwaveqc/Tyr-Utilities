package io.github.heatwaveqc.tyr.utilities;
import net.neoforged.neoforge.common.ModConfigSpec;
/** Opt-in compatibility features; keep client and server common config aligned. */
public final class CompatibilityConfig {
    private CompatibilityConfig() {}
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue FLASK, QSHOP, STORAGE, GOETY;
    static {
        var b = new ModConfigSpec.Builder();
        GOETY = b.comment("Expose Goety's exact supported insertion-only Soul Absorber capability; restart after changing.").define("goetySoulAbsorber", false);
        STORAGE = b.comment("Protect item-embedded storage; pack tags define additional risky items.").define("storageSafety", false);
        FLASK = b.comment("Prevent single-bottle consumers from destroying multi-use Neo Vitae flasks.").define("flaskProtection", false);
        QSHOP = b.comment("Use live server registry access for the exact supported Q Shop codec.").define("qshopRegistryCodec", false);
        SPEC = b.build();
    }
    public static boolean goetySoulAbsorber() { return SPEC.isLoaded() && GOETY.get(); }
    public static boolean storageSafety() { return SPEC.isLoaded() && STORAGE.get(); }
    public static boolean flaskProtection() { return SPEC.isLoaded() && FLASK.get(); }
    public static boolean qshopCodec() { return SPEC.isLoaded() && QSHOP.get(); }
}
