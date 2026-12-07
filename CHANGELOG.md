# Changelog

## 0.1.3-dev

- Safe Spawn defaults to surface biome exclusion, with explicit underground search and legacy full-height compatibility.
- Correct water-surface scanning for extended-height Infinity Cave worlds; retain the configured exclusion radii and conservative biome zoom coverage.
- Bound startup search with a configurable 60-second cooperative deadline and explicit uncertified fallback or strict abort; report effective configuration and work counters.
- Combine exact-provider native worldgen and Safe Spawn acceptance tests; require successful modeled surface candidates on fixed seeds. Full generated-world acceptance remains downstream.

## 0.1.2-dev — locally generated Infinity Cave compatibility

- Optional in-memory native server-data pack generated from the consumer's five hash-locked installed provider archives, before worldgen registry loading; absent/disabled config does nothing.
- Preserve original C3 terrain policy, numeric notation, exact semantic digest and native fluid picker. No provider archive, copied worldgen definition or generated output bundled.
- Exact prior functional candidate 802a0254 passed native registry parity and repeated load tests in run 47550278753. This development dependency still needs final versioned CI and TMM fresh-world client/server acceptance (#830/#1036). Not a gameplay-certified release.

## 0.1.1-dev — TMM provider compatibility

- Exact compile/audit locks refreshed for EvilCraft 1.2.103, Cyclops Core 1.30.2, Curios 9.6.1, Reliquary 2.0.87.1606, Iron's Spells 3.16.4, Botania Revived 3.0.1 and Neo Vitae 1.1.55.
- Exact capture, storage and flask guards reconciled; reviewed Neo Vitae Foreman discriminator fails closed on unknown versions and failures.
- Preserve native Botania Petal Pouch restrictions; no blanket inventory hooks or pack-owned tag changes.
- Retain existing native mod ID, Minecraft 1.21.1, NeoForge 21.1.265, optional feature defaults, Safe Spawn and Infinity Cave controls.
- No provider JARs or artwork redistributed. Original MIT source and notices retained.

Development dependency candidate for [TMM #1036](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/1036). Source/ABI validation is not provider-present gameplay acceptance. Pack-specific classification, no-loss insertion, native flask/Foreman behavior, full reverse dependency closure and coordinated donor removal remain downstream acceptance requirements. Do not install alongside duplicate legacy Economy hooks. Release acceptance requires exact-version protected integration, main CI, authorized staging, owner publication and immutable asset verification.

Previous immutable release: [0.1.0-dev](https://github.com/heatwaveqc/Tyr-Utilities/releases/tag/v0.1.0-dev).
