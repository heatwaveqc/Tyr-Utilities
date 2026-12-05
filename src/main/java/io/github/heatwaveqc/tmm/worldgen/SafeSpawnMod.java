package io.github.heatwaveqc.tmm.worldgen;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

/** Safe spawn module; same identity is used for isolated registry tests. */
@Mod("tmm_safe_spawn")
public final class SafeSpawnMod {
    public SafeSpawnMod(ModContainer container, net.neoforged.bus.api.IEventBus bus) {
        container.registerConfig(ModConfig.Type.COMMON, io.github.heatwaveqc.tyr.utilities.CompatibilityConfig.SPEC, "tyr-utilities-compatibility.toml");
        container.registerConfig(ModConfig.Type.SERVER,SafeSpawnConfig.SPEC,"tmm-safe-spawn-server.toml");
        if (net.neoforged.fml.ModList.get().getModContainerById("goety")
                .map(mod -> "3.2.3".equals(mod.getModInfo().getVersion().toString())).orElse(false)) {
            io.github.heatwaveqc.tyr.utilities.compat.GoetySoulAbsorberCapability.register(bus);
        }
        bus.addListener(EventPriority.LOWEST, io.github.heatwaveqc.tyr.utilities.worldgen.InfinityRouterPack::onAddPackFinders);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,SafeSpawnHandler::onCreateSpawn);
    }
}
