package io.github.heatwaveqc.tyr.utilities.compatgate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
/** Product-local bootstrap gate; never resolves optional provider classes. */
public abstract class ExactProviderMixinPlugin implements IMixinConfigPlugin {
    protected abstract Map<String, Map<String,String>> requirements();
    static boolean supports(Map<String,String> required, Map<String,String> installed) {
        return required.entrySet().stream().allMatch(e -> e.getValue().equals(installed.get(e.getKey())));
    }
    @Override public final boolean shouldApplyMixin(String target, String mixin) {
        var required = requirements().get(mixin.substring(mixin.lastIndexOf('.') + 1));
        if (required == null) return false;
        if (required.isEmpty()) return true;
        var list = LoadingModList.get();
        if (list == null) return false;
        var installed = new java.util.HashMap<String,String>();
        for (var mod : list.getMods()) installed.put(mod.getModId(), mod.getVersion().toString());
        return supports(required, installed);
    }
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
