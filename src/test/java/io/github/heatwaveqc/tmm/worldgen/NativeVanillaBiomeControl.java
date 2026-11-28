package io.github.heatwaveqc.tmm.worldgen;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import java.util.Set;
import java.util.HashSet;

/** Real vanilla Minecraft noise control, NOT Tectonic or a server boot. */
public final class NativeVanillaBiomeControl {
    private static final String[] IDS={"minecraft:frozen_ocean","minecraft:deep_frozen_ocean"};
    private static final long[] SEEDS={424242,42,0,-1,8675309};
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var registries=VanillaRegistries.createLookup();
        var noise=registries.lookupOrThrow(Registries.NOISE_SETTINGS)
            .getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
        var source=MultiNoiseBiomeSource.createFromPreset(
            registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
            .getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var seen=new HashSet<String>();
        for(long seed:SEEDS) {
            var sampler=RandomState.create(registries.asGetterLookup(),
                NoiseGeneratorSettings.OVERWORLD,seed).sampler();
            int water=noise.seaLevel()-1, low=Math.floorDiv(water-2,4), high=low+1;
            int min=Math.floorDiv(noise.noiseSettings().minY(),4);
            int max=Math.floorDiv(noise.noiseSettings().minY()+noise.noiseSettings().height()-1,4);
            for(String id:IDS) {
                // Targeted positive control. Locator miss is inconclusive.
                var hit=source.findBiomeHorizontal(0,water,0,12000,32,
                    h->h.unwrapKey().map(k->k.location().toString().equals(id)).orElse(false),
                    RandomSource.create(seed),true,sampler);
                if(hit==null) {
                    System.out.println("NATIVE_VANILLA_CONTROL seed="+seed+" id="+id+" no_target_found");
                    continue;
                }
                var p=hit.getFirst();
                int cx=Math.floorDiv(p.getX(),4),cz=Math.floorDiv(p.getZ(),4);
                long bandColumns=0,fullColumns=0,missed=0,columns=0;
                String first="";
                long start=System.nanoTime();
                for(int dx=-368;dx<=368;dx+=16) for(int dz=-368;dz<=368;dz+=16) {
                    if(dx*dx+dz*dz>375*375) continue;
                    boolean band=false,full=false;
                    for(int y=min;y<=max;y++) {
                        var key=source.getNoiseBiome(cx+dx,y,cz+dz,sampler).unwrapKey().orElseThrow();
                        if(key.location().toString().equals(id)) {
                            full=true;
                            if(y>=low&&y<=high)band=true;
                        }
                    }
                    columns++;
                    if(band)bandColumns++;
                    if(full)fullColumns++;
                    if(full&&!band) {
                        missed++;
                        if(first.isEmpty())first=(cx+dx)+","+(cz+dz);
                    }
                }
                if(fullColumns>0)seen.add(id);
                System.out.println("NATIVE_VANILLA_CONTROL seed="+seed+" id="+id+
                    " center="+p.getX()+","+p.getZ()+" sampledColumns="+columns+
                    " full="+fullColumns+" band="+bandColumns+" missed="+missed+
                    " firstMissQuart="+first+" elapsedMs="+(System.nanoTime()-start)/1000000);
            }
        }
        if(!seen.containsAll(Set.of(IDS)))throw new AssertionError("Inconclusive: missing positive controls "+seen);
    }
}
