package io.github.heatwaveqc.tmm.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** Runs inside the existing exact five-provider generated-router registry fixture; no server boot. */
public final class NativeSafeSpawnControl {
    private NativeSafeSpawnControl(){}
    public static void run(BiomeSource source,Holder<NoiseGeneratorSettings> holder,
            HolderGetter<NormalNoise.NoiseParameters> noises) {
        var noise=holder.value();
        var generator=new NoiseBasedChunkGenerator(source,holder);
        int min=noise.noiseSettings().minY(),max=min+noise.noiseSettings().height(),sea=noise.seaLevel();
        assertTrue(source instanceof MultiNoiseBiomeSource);
        assertTrue(MinecraftBiomeOracle.waterBandFits(min,max,sea));
        var height=LevelHeightAccessor.create(min,max-min);
        var settings=SafeSpawnSearch.Settings.defaults();
        boolean positive=false;
        for(long seed:new long[]{42,424242,8675309}) {
            var state=RandomState.create(noise,noises,seed);
            var sampler=state.sampler();
            var hit=source.findBiomeHorizontal(0,sea-1,0,12000,32,
                b->b.unwrapKey().map(k->settings.exclusions().containsKey(k.location().toString())).orElse(false),
                RandomSource.create(seed),true,sampler);
            if(hit!=null) {
                var point=hit.getFirst();
                var test=MinecraftBiomeOracle.createWaterSurface(source,sampler,settings,10000,1000,min,max,sea,()->{});
                assertEquals(1500,test.exclusionRadius(Math.floorDiv(point.getX(),4),Math.floorDiv(point.getZ(),4)),
                    "located water-surface frozen ocean must be detected by production oracle");
                positive=true;
            }
            var initial=sampler.findSpawnPosition();
            var origin=new SafeSpawnSearch.Point(initial.getX(),initial.getZ());
            var deadline=new SafeSpawnSearch.Deadline(30000);
            var oracle=MinecraftBiomeOracle.createWaterSurface(source,sampler,settings,60000000,700000,min,max,sea,deadline::check);
            var result=SafeSpawnSearch.find(origin,seed,settings,oracle,
                p->generator.getBaseHeight(p.x(),p.z(),Heightmap.Types.WORLD_SURFACE_WG,height,state)>sea,
                p->true,p->false,deadline::check);
            assertEquals(result.status()==SafeSpawnSearch.Status.FOUND,result.position().isPresent());
            System.out.println("NATIVE_SAFE_SPAWN_C3 seed="+seed+" height=["+min+","+max+") sea="+sea+
                " status="+result.status()+" point="+result.position()+" rawSamples="+oracle.samples()+
                " columns="+oracle.cachedColumns()+" probes="+result.probes()+" elapsedMs="+deadline.elapsedMillis()+
                " nativeTerrainPrecheckOnly=true");
        }
        assertTrue(positive,"native ocean positive control required");
    }
}
