# Safe world spawn — #850 (initial spawn implementation draft)

Default IDs and 1500-block radii match owner-approved design. Candidate grid is
centered on a caller-supplied vanilla spawn estimate; 256-block spacing,
seed-based tie ordering, 10,000-block search disk, 8 million tile calls maximum.
Spacing and budget are provisional. Exhaustion returns an explicit result with
no position; zero disables an exclusion. Exact-radius boundary is inclusive.
The conservative tile envelope can reject safe locations unnecessarily.
A bounded grid does not guarantee finding every viable spawn.

## Chunk-free biome queries
MinecraftBiomeOracle connects the active generator's BiomeSource to the
active RandomState climate sampler. It uses the registry key of the returned
biome, not a block state, and does not request a chunk. Unkeyed holders are
unknown. NoiseColumnOracle screens at sea level, then verifies a conservative
3x3 quart-column envelope for each 4x4 horizontal tile. BiomeManager selects
from adjacent quart corners after subtracting two blocks in each axis;
the envelope includes every candidate horizontal corner. Every stored
vertical quart layer is included (chunk biome storage clamps vertical quart
coordinates to its height range). This avoids trusting estimated terrain Y,
but can overreject locations with excluded biomes only underground. The
claim applies only if the installed generator's actual new-chunk biome
resolver matches the direct noise source, including any mod transformations.
Do not assume this until exact Tectonic/modded worldgen validation.

Column maxima are cached across overlapping tiles/candidates. Coarse samples
are reused for full columns. A separate raw-sample budget and completed-column
cache limit fail closed and propagate PROBE_BUDGET_EXHAUSTED. Neither coarse
screening nor a fixed-Y query can certify a candidate.

## Offline tests (Java 21)
From repo root:
```sh
mkdir -p /tmp/tmm-spawn-test
main=compat/worldgen/src/main/java/io/github/heatwaveqc/tmm/worldgen
test=compat/worldgen/src/test/java/io/github/heatwaveqc/tmm/worldgen
javac -d /tmp/tmm-spawn-test "$main/SafeSpawnSearch.java" "$main/NoiseColumnOracle.java" "$test/SafeSpawnSearchTest.java" "$test/NoiseColumnOracleTest.java"
java -cp /tmp/tmm-spawn-test io.github.heatwaveqc.tmm.worldgen.SafeSpawnSearchTest
java -cp /tmp/tmm-spawn-test io.github.heatwaveqc.tmm.worldgen.NoiseColumnOracleTest
```
Local Java 21.0.12.1: 15 prior assertions and 11 new assertions passed.
Blob identities: d696d657f9a043feba32172eadb1c59af45931c6 (search),
b85d851cb58084ffc1ff5682fe6049a03e9570eb (search test),
4a05ac8c1e8f4f3cf9f691b2b6f80c6487d18b2c (oracle),
34b393f1721e65fb5f5f8b648d70606389010e2d (oracle test).
Synthetic constant-zero source, height -64..319, seed 42, origin (0,0),
60M raw sample budget, 700k column cap: first candidate FOUND after
444609 tile probes, 445893 cached columns, 42805728 raw samples.
Elapsed 775ms locally with -Xmx512m, but this only measures Java/cache
overhead; real climate noise may be substantially slower. The raw/caching
limits in this experiment are not shipping defaults. Profile and optimize
before making a runtime guarantee.

## Remaining native integration (not runtime-ready)
API references for MC 1.21.1:
- https://mappings.dev/1.21.1/net/minecraft/world/level/biome/BiomeResolver.html
- https://mappings.dev/1.21.1/net/minecraft/server/level/ServerChunkCache.html
- https://mappings.dev/1.21.1/net/minecraft/world/level/levelgen/RandomState.html
- https://mappings.dev/1.21.1/net/minecraft/world/level/biome/BiomeManager.html
- https://aldak.netlify.app/javadoc/1.21.1-21.1.x/net/neoforged/neoforge/event/level/levelevent.createspawnposition

Native adapter is written against mapped APIs but not compiled against
NeoForge 21.1.265 yet. Verify actual biome filling, exact event ordering,
vanilla spawn and bonus chest, debug/flat/custom worlds, world border and
spawn radius. Profile real noise calls; consider a proven tighter vertical
envelope or exact climate bounds, but never use a fixed-Y approximation as
an absence guarantee. Cheap terrain checks should avoid chunk generation;
final terrain validation may load bounded candidate chunks and must preserve
verified X/Z. Owner fallback decision still needed if search is exhausted.
Add config and hook only with appropriate lifecycle, build wiring and tests.
No runtime registration, new mod pin, integration, assembly or gameplay test.

## Third pass: native locator and water-surface diagnostic
The seed-preserving MinecraftBiomeOracle.find entry point now uses a native
MinecraftBiomeLocator followed by full conservative verification. It calls the
1.21.1 BiomeSource.findBiomeHorizontal overload with a sea-level query,
16-quart increment, closest=true, deterministic local RandomSource, and
positive configured IDs grouped by exclusion radius. Hits outside the actual
horizontal disk do not reject. At most 64 calls, each at most 2000 blocks;
thereafter the ordinary verifier takes over. A miss never certifies safety.
See https://mappings.dev/1.21.1/net/minecraft/world/level/biome/BiomeSource.html.
No world seed changes and no Nature's Compass dependency.

The separate createSeaSurfaceDiagnostic factory evaluates both possible
vertical quart corners of biome zoom at seaLevel-1 (normally Y=62). It does
not certify absence at other heights. Full-height verification remains in the
production-intended search entry point. Vanilla climate definitions distinguish
biomes by depth as well as other climate coordinates; the actual Tectonic
and other modded resolver have not yet been proven equivalent across heights.
See https://minecraft.wiki/w/World_generation and exact Tectonic pin
https://modrinth.com/datapack/tectonic/version/3.0.28-neoforge-21.1.

Java 21 local test run: 15 + 11 + 5 regression checks passed; local tested
search blob 5e17daefbf12b6129ff24f7c9e6e56a1f3b1e183, locator-policy test
04906e8c35c7cdd23db00c66b983d7a17e540b30; other three tested blobs unchanged
from pass two. Add CandidateLocatorTest.java and SeaBandProbe.java to the
javac command above, and run their main classes. Synthetic constant-zero
provider, -Xmx512m, same seed/origin and 1500-block disk: full 96 layers
42,805,728 raw samples, 960.2 ms; two layers 891,786 raw samples, 681.3 ms.
Both 444,609 tile probes and 445,893 cached columns. 97.92% fewer raw samples
(48x), not a measured game speedup. The native locator and native adapter
remain uncompiled against the game. Next pass: exact version compile and
actual biome resolver audit, compare narrow/full diagnostic on multiple seeds
and actual surface biome boundaries, then wire world creation event, config,
land validation and bounded fallback. No full build or integration performed.

## Fourth checkpoint: execution request and native audit probe
Owner requested the multi-seed Tectonic comparison on 2026-11-28. Local Java
21.0.12.1 rerun of exact prior source blobs (including benchmark blob
8d20dafd20ea3157c30ad02e68ceefaf69b123c7): 31/31 pure checks passed.
Full-height 42,805,728 vs two-layer 891,786 raw samples; synthetic timings
989.0 vs 562.8 ms. Neither is a native climate benchmark. NeoForge Maven
installer fetch failed DNS (curl exit 6); no local NeoForge/Tectonic runtime
or Gradle cache available. Existing main worldgen command bridge recognizes
only TMM/vanilla/density/cave/cave-tectonic, not this comparison. Do not run
one of those unrelated modes as a substitute. No server boot dispatched.

Added audit-only MinecraftBiomeBandAudit.compare(ServerLevel,int,int) under
src/test. It compares both biome IDs independently over the full padded
1500-block-radius bounding square, logs full/band/missed quart columns,
first miss coordinate, generator/source class, seed, query counts and timings.
No chunk reads or writes. It is a callable test probe, not a registered mod
or automatically executable native test. New Gradle 9.2.1/ModDev 2.0.148
NeoForge 21.1.265/Java 21 PR workflow compiles native and test source and
executes pure-Java checks only; no server boot or package. Remote status
not yet verified at this checkpoint.

Native acceptance: route through reviewed isolated worldgen launcher, coordinate
with #746 writer. Use exact pin n4iyW7aB SHA512
 e07b9cb54f078b7bf74c925c5cebd6643f0b4c210b8f94474e68659b69468ece7d61432f70eafe7abaa1dfa798e4638aad297987c121dc127588c2623b7f7a81,
MC 1.21.1, NeoForge 21.1.265, Java 21, separate disposable worlds. Suggested
seeds 424242, 42, 0, -1, 8675309; use actual initial spawn and targeted
positive controls for each frozen-ocean ID (locate them with native biome
locator, log coordinates; if neither seen, zero misses is inconclusive).
Capture exact tool SHA, enabled packs/effective generator, actual seed,
full/band counts and missed coordinates for each ID. Inspect actual surface
biome for any missed columns and independently verify near-boundary samples
in generated chunks to account for real biome filling and height. Zero
misses across finite seeds is empirical confidence, not a universal proof.
Keep all-height production-intended verifier unchanged until evidence
supports a narrower rule. Runtime test runner wiring and actual multi-seed
execution remain outstanding; source check alone does not satisfy this.

## Sixth checkpoint: initial world creation implementation
The prior sections document historical checkpoints. Native compile and native
registry controls passed at 2cfe1da56a66ef753ab2922b8b0f6b359efa62a9,
CI 46175531785: 34,820 sampled column observations across vanilla and pinned
Tectonic/Lithostitched; 3,328 positive biome detections, zero observed misses.
The new module identity is tmm_safe_spawn (0.1.0-dev), still not pack-selected.
NeoForge LevelEvent.CreateSpawnPosition is posted before native initial spawn
selection; it fires before initialization and cancellation also skips the
native bonus chest. We listen at LOWEST, respect an already canceled event,
apply only to an uninitialized Overworld using NoiseBasedChunkGenerator, and
explicitly retain the native bonus chest configured feature if requested.
Flat/custom generators and debug worlds keep their native start; debug bypasses
the hook in vanilla. Existing initialized worlds and personal respawn/gamerules
are not changed. Original seed is preserved.

The per-world SERVER configuration tmm-safe-spawn-server.toml contains:
```toml
enabled = true
exclusions = ["minecraft:frozen_ocean=1500", "minecraft:deep_frozen_ocean=1500"]
searchRadius = 10000
candidateStep = 256
maxTileProbes = 8000000
maxNoiseSamples = 60000000
maxCachedColumns = 700000
maxTerrainCandidates = 32
optimizedFrozenOceans = true
strict = false
```
Zero or an empty list disables the corresponding exclusion/search; malformed
or duplicate IDs and missing registered biomes cannot be certified. The
sea-surface mode requires only positive frozen/deep-frozen IDs, a multi-noise
noise-based generator, sea level 63, build range -64..319. Mixed/custom
exclusions use the full-height mode. Shape check is not a guarantee of
compatibility with every modded biome resolver; prior tests are sampled.
The initial climate spawn chunk midpoint is the origin. No chunk access in
native locator or noise scan; base height rejects water/low terrain before
dense verification. Final exact X/Z candidate must be in current and saved
border, dry sturdy nonhazardous ground with two air blocks, known allowed
actual generated starting biome, and within build height. Generate only
candidate terrain after the exclusion scan. Native player spawn scatter is
unchanged; the guarantee target is the shared world spawn, not every possible
player spawn offset. No persistent tick handler or world seed rewriting.

**Provisional exhaustion policy requiring owner review:** strict=false leaves
vanilla spawn selection uncanceled and logs an explicit ERROR NOT CERTIFIED;
strict=true aborts initial world creation. Neither outcome claims a safe
spawn. This avoids corrupting/stranding a newly created world by default, but
means the exclusion is not unconditional if search resources are exhausted.
The module does not yet belong to integration manifests or the pack lock.

### Remaining validation
- A: exact native compile and pure policy checks; repeat vanilla and pinned
  registry controls. This does not invoke the world event.
- B/C: explicitly authorized isolated runtime candidate using a reviewed
  runner, ensure fresh vs initialized world behavior, exact recorded spawn,
  seed preservation, bonus chest enabled/disabled, other mod cancellation,
  flat/debug behavior, saved border, forced budget exhaustion and strict
  behavior. Audit generated surface biome boundaries independently, dense
  quart checks (not 64-block sampling), positive controls for both IDs,
  startup timing and terrain chunk count. Test actual player placement
  and multiplayer. Do not call the full pack validated by registry tests.
- Module CI source readiness and designated integration writer review;
  preserve first-party manifest ownership and exact archive/pack provenance.
  No integration or server build authorized by the present coding request.
