package io.github.heatwaveqc.tmm.worldgen;

import java.util.Map;
import static io.github.heatwaveqc.tmm.worldgen.SafeSpawnSearch.*;

public final class NoiseColumnOracleTest {
    private static void expect(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }

    public static void main(String[] args) {
        var o = new NoiseColumnOracle((x,y,z) -> x==-1 && y==-2 && z==1 ? 1500 : 0,
            -8, 8, 0, 1500, 1000, 100);
        expect(o.coarseExclusionRadius(0,0)==0, "coarse can miss a vertical layer");
        expect(o.exclusionRadius(0,0)==1500, "dense catches negative Y and jitter neighbor");
        long before = o.samples();
        expect(o.exclusionRadius(0,0)==1500 && o.samples()==before, "cached repeated exclusion");

        var clear = new NoiseColumnOracle((x,y,z)->0, -8,8,0,1500,1000,100);
        expect(clear.exclusionRadius(0,0)==0 && clear.samples()==36, "9 columns x 4 quart levels");
        expect(clear.exclusionRadius(1,0)==0 && clear.samples()==48, "overlapping tile uses cache");

        var radii = new NoiseColumnOracle((x,y,z)->x==-1 ? 100 : x==1 ? 200 : 0,
            0,4,0,300,100,100);
        expect(radii.exclusionRadius(0,0)==200,"maximum of configured unequal radii");
        var unknown = new NoiseColumnOracle((x,y,z)->-1,0,4,0,1500,100,100);
        expect(unknown.exclusionRadius(0,0)==-1,"unknown classification");
        var disabled = new NoiseColumnOracle((x,y,z)->{throw new AssertionError();},
            0,4,0,0,100,100);
        expect(disabled.exclusionRadius(0,0)==0 && disabled.samples()==0,"disabled skips source");

        var settings = new Settings(Map.of("minecraft:frozen_ocean",16),0,16,1000);
        var budget = new NoiseColumnOracle((x,y,z)->0,0,8,0,16,1,100);
        var result = find(new Point(0,0),42,settings,budget,p->true,p->true);
        expect(result.status()==Status.PROBE_BUDGET_EXHAUSTED && result.position().isEmpty(),
            "raw sample budget fails closed");
        var cacheBudget = new NoiseColumnOracle((x,y,z)->0,0,8,0,16,1000,1);
        result = find(new Point(0,0),42,settings,cacheBudget,p->true,p->true);
        expect(result.status()==Status.PROBE_BUDGET_EXHAUSTED && result.position().isEmpty(),
            "cache budget fails closed");
        var hidden = new NoiseColumnOracle((x,y,z)->x==0 && z==0 && y==1 ? 16 : 0,
            0,8,0,16,10000,1000);
        result = find(new Point(0,0),42,settings,hidden,p->true,p->true);
        expect(result.status()==Status.NO_CANDIDATE,"coarse result cannot certify spawn");
        // Costly full-height raw oracle: stop inside a tile, not after millions of samples.
        var time = new java.util.concurrent.atomic.AtomicLong();
        var deadline = new Deadline(10,time::get);
        var costly = new NoiseColumnOracle((x,y,z)->{
            deadline.check();
            time.addAndGet(1_000_000);
            deadline.check();
            return 0;
        },-64,320,62,1500,60000000,700000);
        // Force coarse success to reproduce the observed dense-scan bottleneck.
        TileOracle denseOnly = new TileOracle() {
            public int coarseExclusionRadius(int x, int z) { return 0; }
            public int exclusionRadius(int x, int z) { return costly.exclusionRadius(x,z); }
        };
        var expired = find(new Point(0,0),42,Settings.defaults(),denseOnly,p->true,
            p->{throw new AssertionError("terrain after incomplete scan");},p->false,deadline::check);
        expect(expired.status()==Status.TIME_BUDGET_EXHAUSTED && expired.position().isEmpty(),
            "costly oracle cannot certify incomplete scan");
        expect(costly.samples()==10 && costly.cachedColumns()==0,
            "deadline stops inside first full-height column before caching partial results");
        var surface = new TerrainSurfaceOracle((x,y,z)->y<0?16:0,
            (x,z)->80,-128,320,16,1000,100,()->{});
        expect(surface.exclusionRadius(0,0)==0,"underground-only target ignored in terrain-surface mode");
        var elevated = new TerrainSurfaceOracle((x,y,z)->y==20?16:0,
            (x,z)->80,-128,320,16,1000,100,()->{});
        expect(elevated.exclusionRadius(0,0)==16,"arbitrary exposed high-altitude target detected");
        var jitter = new TerrainSurfaceOracle((x,y,z)->x==-1&&z==-1&&y==19?16:0,
            (x,z)->80,-128,320,16,1000,100,()->{});
        expect(jitter.exclusionRadius(0,0)==16,"surface zoom corner included");
        var empty = new TerrainSurfaceOracle((x,y,z)->0,
            (x,z)->-128,-128,320,16,1000,100,()->{});
        expect(empty.exclusionRadius(0,0)<0,"unknown surface fails closed");
        System.out.println("NoiseColumnOracle regression checks passed");
    }
}
