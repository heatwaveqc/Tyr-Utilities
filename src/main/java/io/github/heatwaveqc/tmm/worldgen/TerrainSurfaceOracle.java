package io.github.heatwaveqc.tmm.worldgen;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntBinaryOperator;

/** Conservative zoom corners at each predicted exposed surface, not underground layers.
 * Uses base terrain height rather than generated feature/structure height; no chunks loaded.
 */
final class TerrainSurfaceOracle implements SafeSpawnSearch.MeasuredOracle {
    private final NoiseColumnOracle.QuartRadius source;
    private final IntBinaryOperator height;
    private final int minY,maxY,maxRadius,maxTiles;
    private final long maxSamples;
    private final Runnable checkpoint;
    private final Map<Long,Integer> tiles=new HashMap<>();
    private long samples;
    TerrainSurfaceOracle(NoiseColumnOracle.QuartRadius source,IntBinaryOperator height,
            int minY,int maxY,int maxRadius,long maxSamples,int maxTiles,Runnable checkpoint) {
        this.source=source;this.height=height;this.minY=minY;this.maxY=maxY;
        this.maxRadius=maxRadius;this.maxSamples=maxSamples;this.maxTiles=maxTiles;this.checkpoint=checkpoint;
    }
    public long samples(){return samples;}
    public int cachedColumns(){return tiles.size();}
    @Override public int coarseExclusionRadius(int x,int z){return 0;} // no false rejection from sea-plane lookup
    @Override public int exclusionRadius(int x,int z) {
        if(maxRadius==0)return 0;
        long key=((long)x<<32)|(z&0xffffffffL);
        Integer cached=tiles.get(key);
        if(cached!=null)return cached;
        if(tiles.size()>=maxTiles)throw new SafeSpawnSearch.OracleBudgetExceeded("Surface tile cache limit");
        int largest=0;
        for(int dx=0;dx<4;dx++)for(int dz=0;dz<4;dz++){
            checkpoint.run();
            int bx=x*4+dx,bz=z*4+dz;
            int y=height.applyAsInt(bx,bz);
            checkpoint.run();
            if(y<=minY||y>maxY)return -1;
            // Include both the top solid/fluid block and the space immediately above it.
            int qx=Math.floorDiv(bx-2,4),qz=Math.floorDiv(bz-2,4);
            int low=Math.floorDiv(y-3,4),high=Math.floorDiv(y-2,4)+1;
            int minQuart=Math.floorDiv(minY,4),maxQuart=Math.floorDiv(maxY-1,4);
            for(int qy=Math.max(low,minQuart);qy<=Math.min(high,maxQuart);qy++)
                for(int i=0;i<2;i++)for(int j=0;j<2;j++){
                    checkpoint.run();
                    if(samples>=maxSamples)throw new SafeSpawnSearch.OracleBudgetExceeded("Raw surface biome sample limit");
                    samples++;
                    int radius=source.sample(qx+i,qy,qz+j);
                    checkpoint.run();
                    if(radius<0||radius>maxRadius)return -1;
                    largest=Math.max(largest,radius);
                    if(largest==maxRadius){tiles.put(key,largest);return largest;}
                }
        }
        tiles.put(key,largest);return largest;
    }
}
