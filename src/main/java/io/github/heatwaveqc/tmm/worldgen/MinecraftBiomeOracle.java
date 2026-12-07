package io.github.heatwaveqc.tmm.worldgen;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

/** Minecraft 1.21.1 Mojang-mapped adapter; no chunk or block access. */
public final class MinecraftBiomeOracle {
    private MinecraftBiomeOracle() {}

    /** Backward-compatible full-height entry point. */
    public static SafeSpawnSearch.Result find(ServerLevel level, SafeSpawnSearch.Point origin,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns,
            java.util.function.Predicate<SafeSpawnSearch.Point> cheapLand,
            java.util.function.Predicate<SafeSpawnSearch.Point> verifiedLand) {
        return find(level, origin, settings, maxSamples, maxColumns, false, cheapLand, verifiedLand);
    }

    public static boolean optimizedMode(ServerLevel level, SafeSpawnSearch.Settings settings,
                                         boolean requested) {
        var generator=level.getChunkSource().getGenerator();
        boolean compatible=generator instanceof NoiseBasedChunkGenerator
            && generator.getBiomeSource() instanceof MultiNoiseBiomeSource
            && waterBandFits(level.getMinBuildHeight(),level.getMaxBuildHeight(),generator.getSeaLevel());
        return SafeSpawnPolicy.useOceanBand(settings.exclusions(),requested,compatible);
    }

    public static boolean waterBandFits(int minY,int maxY,int seaLevel) {
        int low=Math.floorDiv(seaLevel-3,4), high=low+1;
        return low>=Math.floorDiv(minY,4) && high<=Math.floorDiv(maxY-1,4);
    }

    public static SafeSpawnSearch.Result find(ServerLevel level, SafeSpawnSearch.Point origin,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns, boolean optimized,
            java.util.function.Predicate<SafeSpawnSearch.Point> cheapLand,
            java.util.function.Predicate<SafeSpawnSearch.Point> verifiedLand) {
        var oracle = createForSearch(level,settings,maxSamples,maxColumns,optimized,() -> {});
        var locator = new MinecraftBiomeLocator(level, settings);
        return SafeSpawnSearch.find(origin, level.getSeed(), settings, oracle,
            cheapLand, verifiedLand, locator);
    }

    public static NoiseColumnOracle create(ServerLevel level, SafeSpawnSearch.Settings settings,
                                           long maxSamples, int maxColumns) {
        return createForHeightRange(level, settings, maxSamples, maxColumns,
            level.getMinBuildHeight(), level.getMaxBuildHeight(), () -> {});
    }

    /**
     * Effective biome at the water surface
     * (sea level - 1), allowing every vertical corner of biome zoom.
     * Restricted to approved ocean-only mode in find(); not a proof about other heights.
     */
    public static NoiseColumnOracle createSeaSurfaceDiagnostic(ServerLevel level,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns) {
        return createSeaSurfaceDiagnostic(level,settings,maxSamples,maxColumns,() -> {});
    }

    public static NoiseColumnOracle createForSearch(ServerLevel level,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns,
            boolean optimized, Runnable checkpoint) {
        return optimizedMode(level,settings,optimized)
            ? createSeaSurfaceDiagnostic(level,settings,maxSamples,maxColumns,checkpoint)
            : createForHeightRange(level,settings,maxSamples,maxColumns,
                level.getMinBuildHeight(),level.getMaxBuildHeight(),checkpoint);
    }

    private static NoiseColumnOracle createSeaSurfaceDiagnostic(ServerLevel level,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns, Runnable checkpoint) {
        var chunks=level.getChunkSource();
        var generator=chunks.getGenerator();
        return createWaterSurface(generator.getBiomeSource(),chunks.randomState().sampler(),
            settings,maxSamples,maxColumns,level.getMinBuildHeight(),level.getMaxBuildHeight(),
            generator.getSeaLevel(),checkpoint);
    }

    /** Shared native adapter for runtime and isolated exact-provider registry tests. */
    public static NoiseColumnOracle createWaterSurface(BiomeSource source, Climate.Sampler sampler,
            SafeSpawnSearch.Settings settings,long maxSamples,int maxColumns,
            int minY,int maxYExclusive,int seaLevel,Runnable checkpoint) {
        if (!waterBandFits(minY,maxYExclusive,seaLevel))
            throw new IllegalArgumentException("Water surface biome band outside world height");
        int low=Math.floorDiv(seaLevel-3,4);
        return createForHeightRange(source,sampler,settings,maxSamples,maxColumns,low*4,(low+2)*4,seaLevel,checkpoint);
    }

    /** Surface policy for arbitrary biome IDs; estimates exposed terrain without loading chunks. */
    public static SafeSpawnSearch.MeasuredOracle createTerrainSurface(ServerLevel level,
            SafeSpawnSearch.Settings settings,long maxSamples,int maxTiles,Runnable checkpoint) {
        var chunks=level.getChunkSource();
        var generator=chunks.getGenerator();
        return new TerrainSurfaceOracle(
            radiusSampler(generator.getBiomeSource(),chunks.randomState().sampler(),settings,checkpoint),
            (x,z)->generator.getBaseHeight(x,z,net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
                level,chunks.randomState()),
            level.getMinBuildHeight(),level.getMaxBuildHeight(),
            settings.exclusions().values().stream().mapToInt(Integer::intValue).max().orElse(0),
            maxSamples,maxTiles,checkpoint);
    }

    public static SafeSpawnSearch.MeasuredOracle createConfigured(ServerLevel level,
            SafeSpawnSearch.Settings settings,long maxSamples,int maxColumns,
            SafeSpawnPolicy.SearchMode mode,Runnable checkpoint) {
        return switch(mode) {
            case WATER_SURFACE -> createSeaSurfaceDiagnostic(level,settings,maxSamples,maxColumns,checkpoint);
            case TERRAIN_SURFACE -> createTerrainSurface(level,settings,maxSamples,maxColumns,checkpoint);
            case FULL_HEIGHT -> createForHeightRange(level,settings,maxSamples,maxColumns,
                level.getMinBuildHeight(),level.getMaxBuildHeight(),checkpoint);
        };
    }

    private static NoiseColumnOracle createForHeightRange(ServerLevel level,
            SafeSpawnSearch.Settings settings, long maxSamples, int maxColumns,
            int minY, int maxYExclusive, Runnable checkpoint) {
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        BiomeSource source = generator.getBiomeSource();
        Climate.Sampler sampler = chunks.randomState().sampler();
        return createForHeightRange(source,sampler,settings,maxSamples,maxColumns,minY,maxYExclusive,
            generator.getSeaLevel(),checkpoint);
    }

    private static NoiseColumnOracle createForHeightRange(BiomeSource source,Climate.Sampler sampler,
            SafeSpawnSearch.Settings settings,long maxSamples,int maxColumns,
            int minY,int maxYExclusive,int seaLevel,Runnable checkpoint) {
        return new NoiseColumnOracle(radiusSampler(source,sampler,settings,checkpoint),
            minY,maxYExclusive,seaLevel,
            settings.exclusions().values().stream().mapToInt(Integer::intValue).max().orElse(0),
            maxSamples,maxColumns);
    }

    private static NoiseColumnOracle.QuartRadius radiusSampler(BiomeSource source,Climate.Sampler sampler,
            SafeSpawnSearch.Settings settings,Runnable checkpoint) {
        Map<String, Integer> exclusions = settings.exclusions();
         // Cache holder-to-radius mapping to avoid allocating a registry ID string
        // for every climate sample. Direct/unkeyed biome holders are unknown.
        Map<Holder<Biome>, Integer> radii = new HashMap<>();
        return (x, y, z) -> {
                checkpoint.run();
                int radius = radii.computeIfAbsent(source.getNoiseBiome(x, y, z, sampler),
                    holder -> holder.unwrapKey().map(key ->
                        exclusions.getOrDefault(key.location().toString(), 0)).orElse(-1));
                checkpoint.run();
                return radius;
            };
    }
}
