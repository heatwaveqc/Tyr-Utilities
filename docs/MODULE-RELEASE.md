# Module release operations

[Agent release console](https://github.com/heatwaveqc/Tyr-Utilities/issues/8) (local issue 8, native issue ID 6732437591). This is the one canonical local operating procedure. Shared contract: [module dispatch](https://github.com/heatwaveqc/Tyr-Development-Standards/blob/3b18087f4e5e449dc2dbcacda088a956be1e2503/docs/module-dispatch.md) and [module releases](https://github.com/heatwaveqc/Tyr-Development-Standards/blob/3b18087f4e5e449dc2dbcacda088a956be1e2503/docs/module-releases.md).

When the owner asks to prepare/stage a release, the responsible agent performs the engineering mechanics: resolve current main, committed `mod_version`, the newest exact-main push or trusted workflow-dispatch run (require success; never fall back from a newer failure) of `module-ci.yml`, standing distribution clearance and actual rights delta, release enablement, main-only `tyr-release`, immutable releases and unused version. Existing approved distribution scope carries forward; unresolved new rights require owner decision. Do not ask the owner to relay CI or click Actions when the console is available.

Post one authenticated owner-context comment to this console:

```text
/tyr stage <40-hex-main-SHA> <version> <main-CI-run-ID>
```

The documented bridge verifies the actual issue/owner/comment, exact source and CI, unique request receipt and downstream run; it can build a draft only, never publish. An explicit owner stage request is required; installing this infrastructure is not an unsolicited release request. `/tyr check <SHA> <version> <run-ID>` supplies read-only diagnosis when useful. Do not replay uncertain writes or rerun a stage job: reconcile the actual matching run, version and receipt first. Direct owner UI/gh dispatch is fallback, not the normal agent route.

Follow the exact downstream `Tyr release stage <SHA> <comment-ID>` run through completion. Independently verify the draft/tag/source/tree, JAR, `release-manifest.json`, `SHA256SUMS` and actual asset digests; give the owner the draft URL and single Publish action. Public publication remains manual. Verify the published immutable versioned artifact before any consumer dependency handoff. No automatic version bump or gameplay/pack build.

Module CI source/evidence pin `d2c0c3bf339dc53b7a30ef6e0a99a45ca74f795c`; unchanged shared release source pin `435defefd2cf2c76c8b69cf7926afdbd2f3ca2a2`; unchanged bridge source pin `6ec22a706c92dccd41e747c3783e56c44e54627f`. Preserve native mod ID, Gradle version, exact product dependency locks and required contexts. The caller grants only job-local bridge actions/contents write and issues read; default token remains read-only. No PAT or cross-repository secret. Settings readbacks belong in [repository settings](repository-settings.md). Release source changes do not authorize runtime acceptance or destructive ref cleanup.
