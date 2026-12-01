# Tyr-Utilities — agent bootstrap and local contract

Shared repository: heatwaveqc/Tyr-Development-Standards
Revision: 7a1f038f891c387f261d2ccf3abae81ebbf0fa70
Profile: Minecraft

Before mutations retrieve shared AGENTS.md and applicable routes at the exact pinned revision. If unavailable, stop affected mutations and report. Upgrade pin only via reviewed PR.

## Local contract
- Purpose: Standalone collection of independently configurable player-facing worldgen, gameplay and compatibility utilities. Safe Spawn is the first planned module. Reusable mechanisms here; pack-specific rules, biome exclusions, terrain tuning and content remain in packs; developer-facing shared APIs belong in Tyr-Library.
- Scope: Import Safe Spawn with history before refactoring. Survey TMM/TMT terrain and compatibility fixes for genuine reuse; no blanket migration of pack policies. Features independently enabled/disabled, conservative defaults preserving existing worlds, optional provider activation, bounded work and tests; follow the shared Extension Test. Do not absorb features owned by other Tyr products.
- State: historical import merged in #3; standalone source destination. Existing installed donor and donor workstreams remain authoritative until reviewed consumer handoff. No release implied.
- Design and ledger: GitHub issues and reviewed PRs are canonical. Preserve source history, licenses, tests, IDs and compatibility. Follow pinned status vocabulary; textual fallback if label administration unavailable.
- Writers: one writer per coherent workstream. Tyr Dev ecosystem integration manager is the designated destination integrator under owner delegation for new product repositories; shared review and checks apply. No donor authority or release authority implied. Escalate unresolved product decisions.
- Branches: main only permanent initially; temporary issue-linked PR branches from main. No force pushes or unapproved retirement.
- Checks: owner-authorized module CI on PRs and main (Java 21, Gradle 9.2.1, check jar plus exact-provider native registry controls); require exact candidate evidence and nonempty JUnit. No gameplay acceptance or binary publication implied.
- Build/runtime/release: routine module CI under shared policy; no full pack assembly, game launch, publishing or consumer cutover without applicable explicit approval. No secrets in source. Immutable reviewed artifacts for consumers.
- Integration operations: no queue or scheduled agent installed yet; use bounded manual review per pinned integration-manager role until repository-native evidence tooling is adopted. Source import #2 completed. CI adoption #4; Shared dispatch adoption approved under #6; no other new automation authorized.
- Initial target: Minecraft 1.21.1, NeoForge, Java 21; verify exact loader/mappings/provider pins from donor.

