# Safe world spawn — #850 (first-pass source foundation)

Pure Java 21 candidate search, deliberately isolated from runtime and packwiz.
Default IDs and radii match the owner-approved design. Candidate grid is centered
on a caller-supplied vanilla spawn estimate; 256-block spacing, seed-based tie
ordering, 10,000-block search disk, 8 million oracle calls maximum. These two
engineering tuning defaults (spacing and budget) are provisional. Search
exhaustion returns an explicit result with no position; never silently certify
an unsafe position. Zero disables an exclusion. Exact-radius boundary is
inclusive. A conservative 4x4 tile may reject a candidate unnecessarily.
No claim that a bounded candidate grid finds every possible viable spawn.

Run the pure tests from repository root with Java 21:
```sh
mkdir -p /tmp/tmm-spawn-test
javac -d /tmp/tmm-spawn-test compat/worldgen/src/main/java/io/github/heatwaveqc/tmm/worldgen/SafeSpawnSearch.java compat/worldgen/src/test/java/io/github/heatwaveqc/tmm/worldgen/SafeSpawnSearchTest.java
java -cp /tmp/tmm-spawn-test io.github.heatwaveqc.tmm.worldgen.SafeSpawnSearchTest
```

## Native adapter still required (not runtime-ready)
NeoForge 1.21.1 CreateSpawnPosition is documented at
https://aldak.netlify.app/javadoc/1.21.1-21.1.x/net/neoforged/neoforge/event/level/levelevent.createspawnposition .
Verify the exact pinned 21.1.265 patch ordering, vanilla initial-spawn logic,
bonus chest, flat/debug/custom world behavior, world border and spawn radius.
Use effective biome source / RandomState and conservative surface-height and
BiomeManager jitter coverage; do not substitute sparse samples or fixed Y for
a proven upper-bound oracle. A tile with uncertain classification must return
negative; no unsafe success. Cheap land checks should avoid chunk generation;
final terrain checks may load only bounded candidate chunks and must preserve
the exact verified X/Z. Decide how to handle exhaustion without moving existing
worlds or silently accepting unsafe spawn; preserve native world creation
semantics. Wire server-side config and hook only after adapter proof and
profiling. Test both biome IDs with real multi-seed Tectonic world generation.
No runtime registration, mod pin, new dependency, integration, assembly or
gameplay test in this source-only first pass.
