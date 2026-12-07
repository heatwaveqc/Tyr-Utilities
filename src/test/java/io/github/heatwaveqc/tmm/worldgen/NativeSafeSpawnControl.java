package io.github.heatwaveqc.tmm.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.ChunkPos;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

/** Runs inside the existing exact five-provider generated-router registry fixture; no server boot. */
public final class NativeSafeSpawnControl {
    // Match the approved production budget for native surface acceptance.
    private static final int DIAGNOSTIC_BUDGET_MS=60000;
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
        var positive=new HashSet<String>();
        var outcomes=new java.util.ArrayList<String>();
        var failures=new java.util.ArrayList<Long>();
        for(long seed:new long[]{42,424242,8675309}) {
            var state=RandomState.create(noise,noises,seed);
            var sampler=state.sampler();
            for(String id:settings.exclusions().keySet().stream().sorted().toList()) {
            if(positive.contains(id))continue;
            var hit=source.findBiomeHorizontal(0,sea-1,0,12000,32,
                b->b.unwrapKey().map(k->id.equals(k.location().toString())).orElse(false),
                RandomSource.create(seed),true,sampler);
            if(hit!=null) {
                var point=hit.getFirst();
                var test=MinecraftBiomeOracle.createWaterSurface(source,sampler,settings,10000,1000,min,max,sea,()->{});
                assertEquals(1500,test.exclusionRadius(Math.floorDiv(point.getX(),4),Math.floorDiv(point.getZ(),4)),
                    "located water-surface frozen ocean must be detected by production oracle");
                positive.add(id);
            }
            }
            var initial=new ChunkPos(sampler.findSpawnPosition());
            var origin=new SafeSpawnSearch.Point(initial.getMiddleBlockX(),initial.getMiddleBlockZ());
            var deadline=new SafeSpawnSearch.Deadline(DIAGNOSTIC_BUDGET_MS);
            var oracle=MinecraftBiomeOracle.createWaterSurface(source,sampler,settings,60000000,700000,min,max,sea,deadline::check);
            var locator=new MinecraftBiomeLocator(source,sampler,sea,seed,settings,deadline::check);
            java.util.function.Predicate<SafeSpawnSearch.Point> land=
                p->generator.getBaseHeight(p.x(),p.z(),Heightmap.Types.WORLD_SURFACE_WG,height,state)>sea;
            var result=SafeSpawnSearch.find(origin,seed,settings,oracle,land,
                p->true,locator,deadline::check);
            assertEquals(result.status()==SafeSpawnSearch.Status.FOUND,result.position().isPresent());
            String outcome="NATIVE_SAFE_SPAWN_C3 seed="+seed+" height=["+min+","+max+") sea="+sea+
                " budgetMs="+DIAGNOSTIC_BUDGET_MS+" status="+result.status()+" point="+result.position()+" candidates="+result.candidatesChecked()+" rawSamples="+oracle.samples()+
                " columns="+oracle.cachedColumns()+" probes="+result.probes()+" locatorCalls="+locator.calls()+" elapsedMs="+deadline.elapsedMillis()+
                " nativeTerrainPrecheckOnly=true";
            System.out.println(outcome);
            outcomes.add(outcome);
            if(result.status()!=SafeSpawnSearch.Status.FOUND)failures.add(seed);
            if(seed==42) {
                var baselineDeadline=new SafeSpawnSearch.Deadline(DIAGNOSTIC_BUDGET_MS);
                var baseline=MinecraftBiomeOracle.createForHeightRange(source,sampler,settings,60000000,700000,min,max,sea,baselineDeadline::check);
                var baselineLocator=new MinecraftBiomeLocator(source,sampler,sea,seed,settings,baselineDeadline::check);
                var old=SafeSpawnSearch.find(origin,seed,settings,baseline,land,p->true,baselineLocator,baselineDeadline::check);
                System.out.println("NATIVE_SAFE_SPAWN_C3_FULL_HEIGHT seed="+seed+" budgetMs="+DIAGNOSTIC_BUDGET_MS+" status="+old.status()+" candidates="+old.candidatesChecked()+
                    " rawSamples="+baseline.samples()+" columns="+baseline.cachedColumns()+
                    " probes="+old.probes()+" elapsedMs="+baselineDeadline.elapsedMillis());
            }
        }
        // Publish only our bounded, numeric/enum diagnostic rows; no workflow changes.
        String summary=System.getenv("GITHUB_STEP_SUMMARY");
        if(summary!=null&&!summary.isBlank()) {
            try {
                java.nio.file.Files.writeString(java.nio.file.Path.of(summary),
                    "\n### Native Safe Spawn C3 (modeled biome/terrain)\n\n```text\n"+String.join("\n",outcomes)+"\n```\n",
                    java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.APPEND);
            } catch(java.io.IOException error) {
                System.out.println("Native Safe Spawn summary unavailable: "+error.getClass().getSimpleName());
            }
        }
        assertEquals(settings.exclusions().keySet(),positive,"native positive controls required for both ocean IDs");
        assertTrue(failures.isEmpty(),"Native surface search did not find a modeled candidate for seeds "+failures);
    }
}
