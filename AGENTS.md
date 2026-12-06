# Tyr-Utilities — agent bootstrap and local contract

Shared repository: heatwaveqc/Tyr-Development-Standards
Governance ref: main (resolve full SHA at session startup)
Profile: Minecraft

Resolve current [shared main](https://github.com/heatwaveqc/Tyr-Development-Standards/blob/main/AGENTS.md) SHA at startup; retrieve shared core, applicable routes and Minecraft profile at that exact SHA. Recheck before mutations/build decisions, material scope changes and handoff; reload at a safe transaction boundary. If unavailable stop affected mutations. Follow [adoption and downstream review](https://github.com/heatwaveqc/Tyr-Development-Standards/blob/main/workflows/adoption.md) and [integration-manager role](https://github.com/heatwaveqc/Tyr-Development-Standards/blob/main/roles/integration-manager.md). Before build selection/dispatch, flag open standards-review issues, applicable tooling upgrades, compatibility gaps, owner and next action. Executable CI/build tooling and software artifact pins remain immutable; preserve stricter local authority and QA gates.

## Local contract
- Purpose: Standalone collection of independently configurable player-facing worldgen, gameplay and compatibility utilities. Safe Spawn is the first planned module. Reusable mechanisms here; pack-specific rules, biome exclusions, terrain tuning and content remain in packs; developer-facing shared APIs belong in Tyr-Library.
- Scope: Import Safe Spawn with history before refactoring. Survey TMM/TMT terrain and compatibility fixes for genuine reuse; no blanket migration of pack policies. Features independently enabled/disabled, conservative defaults preserving existing worlds, optional provider activation, bounded work and tests; follow the shared Extension Test. Do not absorb features owned by other Tyr products.
- State: historical import merged in #3; standalone source destination. Existing installed donor and donor workstreams remain authoritative until reviewed consumer handoff. No release implied.
- Design and ledger: GitHub issues and reviewed PRs are canonical. Preserve source history, licenses, tests, IDs and compatibility. Follow current shared status vocabulary; textual fallback if label administration unavailable.
- Writers: one accountable vertical owner per coherent scope, responsible through verified integration. Owner decision 2026-12-05 (Standards #103) explicitly delegates ordinary owner-approved feature integration to the accountable coding agent for its own scope: documented critical second pass, synchronized exact handoff and trusted binding, bounded authenticated grant while CI may be pending, successful exact required CI before protected controller execution and verified readback. No separate integrator approval or repeated owner prompt for routine eligible work. Coordinate a single active serialized target transaction and honor reservations. The designated ecosystem integrator retains target coordination, infrastructure, genuine conflicts/ambiguous evidence and sensitive-change authority. Preserve native protection, donor ownership, existing release and runtime QA gates, and separate design, rights and destructive-action decisions. Search live work before starting.
- Branches: main only permanent initially; temporary issue-linked PR branches from main. No force pushes or unapproved retirement.
- Checks: owner-authorized module CI on PRs and main (Java 21, Gradle 9.2.1, check jar plus exact-provider native registry controls); require exact candidate evidence and nonempty JUnit. No gameplay acceptance or binary publication implied.
- Build/runtime/release: routine module CI under shared policy; no full pack assembly, game launch, publishing or consumer cutover without applicable explicit approval. No secrets in source. Immutable reviewed artifacts for consumers.
- Initial target: Minecraft 1.21.1, NeoForge, Java 21; verify exact loader/mappings/provider pins from donor.


- Integration/release operations: owner-authorized production integration and trusted release dispatch follow [integration operations](docs/INTEGRATION-OPERATIONS.md) and [release operations](docs/MODULE-RELEASE.md). Owner manually publishes releases.
