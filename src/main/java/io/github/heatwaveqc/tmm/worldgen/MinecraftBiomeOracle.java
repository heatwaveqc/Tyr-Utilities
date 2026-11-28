package io.github.heatwaveqc.tmm.worldgen;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Minecraft 1.21.1 Mojang-mapped adapter; no chunk or block access. */
public final class MinecraftBiomeOracle {
    private MinecraftBiomeOracle() {}

    public static NoiseColumnOracle create(ServerLevel level, SafeSpawnSearch.Settings settings,
                                           long maxSamples, int maxColumns) {
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        BiomeSource source = generator.getBiomeSource();
        Climate.Sampler sampler = chunks.randomState().sampler();
        Map<String, Integer> exclusions = settings.exclusions();
        int maxRadius = exclusions.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        // Cache holder-to-radius mapping to avoid allocating a registry ID string
        // for every climate sample. Direct/unkeyed biome holders are unknown.
        Map<Holder<Biome>, Integer> radii = new HashMap<>();
        return new NoiseColumnOracle(
            (x, y, z) -> radii.computeIfAbsent(source.getNoiseBiome(x, y, z, sampler),
                holder -> holder.unwrapKey().map(key ->
                    exclusions.getOrDefault(key.location().toString(), 0)).orElse(-1)),
            level.getMinBuildHeight(), level.getMaxBuildHeight(), generator.getSeaLevel(),
            maxRadius, maxSamples, maxColumns);
    }
}
