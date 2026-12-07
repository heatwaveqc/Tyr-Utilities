package io.github.heatwaveqc.tmm.worldgen;

import java.util.*;
import java.util.function.Predicate;
import java.util.function.LongSupplier;

/** Pure search policy. No Minecraft or chunk loading dependencies. */
public final class SafeSpawnSearch {
    private SafeSpawnSearch() {}
    public static final int TILE = 4;
    public static final int STRIDE = 16; // coarse rejection every 64 blocks
    public record Point(int x, int z) {}
    public record Settings(Map<String, Integer> exclusions, int searchRadius,
                           int candidateStep, long maxProbes) {
        public Settings {
            exclusions = Map.copyOf(exclusions);
            if (searchRadius < 0 || searchRadius > 10000 ||
                candidateStep < 16 || candidateStep > 10000 ||
                maxProbes < 1 || maxProbes > 20000000)
                throw new IllegalArgumentException("Invalid search bounds");
            for (var e : exclusions.entrySet()) {
                if (!e.getKey().matches("[a-z0-9_.-]+:[a-z0-9_./-]+") ||
                    e.getValue() < 0 || e.getValue() > 10000)
                    throw new IllegalArgumentException("Invalid biome exclusion: " + e);
            }
        }
        public static Settings defaults() {
            return new Settings(Map.of("minecraft:frozen_ocean", 1500,
                "minecraft:deep_frozen_ocean", 1500), 10000, 256, 8000000);
        }
    }
    /**
     * Return a conservative upper bound on the configured exclusion radius
     * of EVERY possible effective surface biome at block positions in the
     * 4x4 tile [tileX*4, tileX*4+3] x [tileZ*4, tileZ*4+3].
     * Zero means proven no enabled exclusions. Negative means unknown.
     * Implementations must include biome zoom/jitter and relevant surface Y;
     * a single noise-biome sample does NOT satisfy this contract.
     */
    @FunctionalInterface public interface TileOracle {
        int exclusionRadius(int tileX, int tileZ);
        /** Cheap rejection only. Zero here never certifies a tile. */
        default int coarseExclusionRadius(int tileX, int tileZ) {
            return exclusionRadius(tileX, tileZ);
        }
    }
    public interface MeasuredOracle extends TileOracle {
        long samples();
        int cachedColumns();
    }
    /** Positive hits may reject a candidate; a miss never establishes safety. */
    @FunctionalInterface public interface CandidateLocator {
        boolean hasNearbyExcludedBiome(Point candidate);
    }
    /** The underlying oracle has its own hard resource limit. */
    public static final class OracleBudgetExceeded extends RuntimeException {
        public OracleBudgetExceeded(String message) { super(message); }
    }
    /** Shared monotonic budget. Native calls are cooperative, not interruptible. */
    public static final class Deadline {
        private final LongSupplier clock;
        private final long start, limitNanos;
        public Deadline(long millis) { this(millis, System::nanoTime); }
        Deadline(long millis, LongSupplier clock) {
            if (millis < 1) throw new IllegalArgumentException("Invalid elapsed budget");
            this.clock = Objects.requireNonNull(clock);
            limitNanos = Math.multiplyExact(millis, 1_000_000L);
            start = clock.getAsLong();
        }
        public long elapsedMillis() { return (clock.getAsLong() - start) / 1_000_000L; }
        public void check() {
            if (clock.getAsLong() - start >= limitNanos)
                throw new ElapsedBudgetExceeded();
        }
    }
    public static final class ElapsedBudgetExceeded extends RuntimeException {
        public ElapsedBudgetExceeded() { super("Safe spawn elapsed work limit"); }
    }
    public enum Status { FOUND, NO_CANDIDATE, PROBE_BUDGET_EXHAUSTED, TIME_BUDGET_EXHAUSTED }
    public record Result(Status status, Optional<Point> position, long probes,
                         int candidatesChecked) {}
    private enum Check { CLEAR, REJECTED, BUDGET }
    private static final class Budget {
        long used;
        final long max;
        Budget(long max) { this.max = max; }
    }
    /**
     * Both predicates must operate on the same exact candidate x/z.
     * The cheap predicate must not load chunks; the final predicate may
     * verify real terrain only after the entire exclusion disk passes.
     */
    public static Result find(Point origin, long seed, Settings s,
                              TileOracle oracle, Predicate<Point> cheapLand,
                              Predicate<Point> verifiedLand) {
        return find(origin, seed, s, oracle, cheapLand, verifiedLand, p -> false);
    }

    public static Result find(Point origin, long seed, Settings s,
                              TileOracle oracle, Predicate<Point> cheapLand,
                              Predicate<Point> verifiedLand, CandidateLocator locator) {
        return find(origin, seed, s, oracle, cheapLand, verifiedLand, locator, () -> {});
    }

    public static Result find(Point origin, long seed, Settings s,
                              TileOracle oracle, Predicate<Point> cheapLand,
                              Predicate<Point> verifiedLand, CandidateLocator locator,
                              Runnable checkpoint) {
        Objects.requireNonNull(checkpoint);
        Objects.requireNonNull(locator);
        Objects.requireNonNull(origin); Objects.requireNonNull(s);
        Objects.requireNonNull(oracle); Objects.requireNonNull(cheapLand);
        Objects.requireNonNull(verifiedLand);
        int max = s.exclusions().values().stream().mapToInt(Integer::intValue).max().orElse(0);
        Budget budget = new Budget(s.maxProbes());
        int checked = 0;
        try {
            for (Point p : candidates(origin, seed, s, checkpoint)) {
                checkpoint.run();
                boolean land = cheapLand.test(p);
                checkpoint.run();
                if (!land) continue;
                checked++;
                if (max > 0) {
                    // Locator is only a rejection accelerator; every miss still
                    // goes through conservative tile verification.
                    boolean hit = locator.hasNearbyExcludedBiome(p);
                    checkpoint.run();
                    if (hit) continue;
                    Check coarse = scan(p, max, STRIDE, oracle, budget, checkpoint);
                    if (coarse == Check.BUDGET) return result(Status.PROBE_BUDGET_EXHAUSTED, null, budget, checked);
                    if (coarse == Check.REJECTED) continue;
                    Check dense = scan(p, max, 1, oracle, budget, checkpoint);
                    if (dense == Check.BUDGET) return result(Status.PROBE_BUDGET_EXHAUSTED, null, budget, checked);
                    if (dense == Check.REJECTED) continue;
                }
                checkpoint.run();
                boolean verified = verifiedLand.test(p);
                checkpoint.run();
                if (verified) return result(Status.FOUND, p, budget, checked);
            }
            checkpoint.run();
            return result(Status.NO_CANDIDATE, null, budget, checked);
        } catch (ElapsedBudgetExceeded expired) {
            return result(Status.TIME_BUDGET_EXHAUSTED, null, budget, checked);
        }
    }
    private static Result result(Status status, Point p, Budget b, int n) {
        return new Result(status, Optional.ofNullable(p), b.used, n);
    }
    static List<Point> candidates(Point origin, long seed, Settings s) {
        return candidates(origin, seed, s, () -> {});
    }
    private static List<Point> candidates(Point origin, long seed, Settings s, Runnable checkpoint) {
        List<Point> points = new ArrayList<>();
        int n = s.searchRadius() / s.candidateStep();
        long radius2 = square(s.searchRadius());
        for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
            checkpoint.run();
            int dx = i * s.candidateStep(), dz = j * s.candidateStep();
            if (square(dx) + square(dz) <= radius2)
                points.add(new Point(Math.addExact(origin.x(), dx), Math.addExact(origin.z(), dz)));
        }
        Comparator<Point> order = Comparator.<Point>comparingLong(p ->
            square((long)p.x()-origin.x()) + square((long)p.z()-origin.z()))
            .thenComparingLong(p -> mix(seed ^ (((long)p.x()) << 32) ^ (p.z() & 0xffffffffL)))
            .thenComparingInt(Point::x).thenComparingInt(Point::z);
        points.sort((a, b) -> { checkpoint.run(); return order.compare(a,b); });
        checkpoint.run();
        return points;
    }
    private static long mix(long x) {
        x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
        x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
        return x ^ (x >>> 31);
    }
    private static long square(long n) { return n*n; }
    private static long axisDistance(int p, long low, long high) {
        return p < low ? low-p : p > high ? p-high : 0;
    }
    private static Check scan(Point p, int max, int stride, TileOracle oracle, Budget b, Runnable checkpoint) {
        int x0 = (int)Math.floorDiv((long)p.x()-max, TILE);
        int x1 = (int)Math.floorDiv((long)p.x()+max, TILE);
        int z0 = (int)Math.floorDiv((long)p.z()-max, TILE);
        int z1 = (int)Math.floorDiv((long)p.z()+max, TILE);
        long max2 = square(max);
        for (int x = x0; x <= x1; x += stride) {
            long dx = axisDistance(p.x(), (long)x*TILE, (long)x*TILE+TILE-1);
            for (int z = z0; z <= z1; z += stride) {
                long dz = axisDistance(p.z(), (long)z*TILE, (long)z*TILE+TILE-1);
                long distance2 = square(dx)+square(dz);
                if (distance2 > max2) continue;
                checkpoint.run();
                if (b.used >= b.max) return Check.BUDGET;
                b.used++;
                int radius;
                try {
                    radius = stride == 1 ? oracle.exclusionRadius(x,z)
                        : oracle.coarseExclusionRadius(x,z);
                } catch (OracleBudgetExceeded exhausted) {
                    return Check.BUDGET;
                }
                checkpoint.run();
                if (radius < 0 || radius > max) return Check.REJECTED;
                if (radius > 0 && distance2 <= square(radius)) return Check.REJECTED;
            }
        }
        return Check.CLEAR;
    }
}
