# Repository settings

Canonical local nonsecret administrative readback for `heatwaveqc/Tyr-Utilities`. GitHub remains authoritative. Authorization and coordination: [Standards #103](https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103), [local readback](https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7426293452). Observed at **2026-12-04T22:44:53Z** using existing owner-local GitHub CLI access as `heatwaveqc`; no credential values were exported. This is an initial mirror, not authority to merge, release or activate automation.

## Verified scalar settings

Owner confirmed repository Actions variable `TYR_NATIVE_INTEGRATION_ENABLED` is set to literal **true** via GitHub UI, recorded at 2026-12-05T04:16:00Z in [the activation readback](https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7431720333). The connector cannot independently read the privileged variable endpoint; actual hosted no-grant execution must corroborate this value before any native grant. Other scalar receipts retain their original verification times. No other settings changes were requested or reported. Release enablement and secret values are outside this snapshot.

<!-- tyr-settings:begin -->
```json
{
  "repository": "heatwaveqc/Tyr-Utilities",
  "schema": 1,
  "settings": {
    "actions.setting.allowed_actions": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7426293452",
      "kind": "nonsecret",
      "value": "selected",
      "verified_at": "2026-12-04T22:44:53Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "actions.setting.can_approve_pull_request_reviews": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7426293452",
      "kind": "nonsecret",
      "value": false,
      "verified_at": "2026-12-04T22:44:53Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "actions.setting.default_workflow_permissions": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7426293452",
      "kind": "nonsecret",
      "value": "read",
      "verified_at": "2026-12-04T22:44:53Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "actions.setting.enabled": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7426293452",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-04T22:44:53Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "actions.variable.TYR_NATIVE_INTEGRATION_ENABLED": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7431720333",
      "kind": "nonsecret",
      "value": "true",
      "verified_at": "2026-12-05T04:16:00Z",
      "verified_by": "heatwaveqc",
      "workstream": "Owner UI readback / ecosystem integration activation #103"
    },
    "repository.allow_auto_merge": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7426293452",
      "kind": "nonsecret",
      "value": false,
      "verified_at": "2026-12-04T22:44:53Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "repository.allow_merge_commit": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7426293452",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-04T22:44:53Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    },
    "repository.delete_branch_on_merge": {
      "authorization": "https://github.com/heatwaveqc/Tyr-Development-Standards/issues/103",
      "evidence": "https://github.com/heatwaveqc/Tyr-Utilities/issues/11#issuecomment-7426293452",
      "kind": "nonsecret",
      "value": true,
      "verified_at": "2026-12-04T22:44:53Z",
      "verified_by": "heatwaveqc",
      "workstream": "Codex Standards #103 administrative rollout"
    }
  }
}
```
<!-- tyr-settings:end -->

## Native protection baseline

- Repository numeric ID: `1479845401`; trusted default: `main`; intended integration target: `main`.
- Default source at capture: `422aa0862de6217ca80eb02d392a2f4611fb7c72`. This is historical provenance, not an expected future branch tip.
- Governance: `613440fc962af4b7649c81b0d2ac270ef9634b84`. Executable adoption pin: `cdcb79e1dbd68929de0bd49c0c6af2f55e9be8f4`; no floating executable ref.
- Verified native required contexts/apps: `[{"context": "module / verify", "integration_id": 15368}, {"context": "tectonic-registry-check", "integration_id": 15368}]`.
- Native ruleset/effective-rule GETs were performed with owner authority; ordinary runner omission is not empty/no-bypass proof. Runtime must follow the accepted baseline-and-native-enforcement contract.

### Protect Main (28529278)

Active enforcement `active`, target conditions `{"ref_name": {"exclude": [], "include": ["refs/heads/main"]}}`, owner-visible bypass actors `[]`, owner bypass capability `never`. Exact reviewed rule definitions:

```json
[
  {
    "type": "deletion"
  },
  {
    "type": "non_fast_forward"
  },
  {
    "type": "pull_request",
    "parameters": {
      "required_approving_review_count": 0,
      "dismiss_stale_reviews_on_push": false,
      "required_reviewers": [],
      "require_code_owner_review": false,
      "require_last_push_approval": false,
      "required_review_thread_resolution": false,
      "require_extra_approval_for_unattributed_changes": true,
      "allowed_merge_methods": [
        "merge",
        "squash",
        "rebase"
      ]
    }
  },
  {
    "type": "required_status_checks",
    "parameters": {
      "strict_required_status_checks_policy": true,
      "do_not_enforce_on_create": false,
      "required_status_checks": [
        {
          "context": "module / verify",
          "integration_id": 15368
        },
        {
          "context": "tectonic-registry-check",
          "integration_id": 15368
        }
      ]
    }
  }
]
```

Effective rules for the intended target: corroborated with the exact ruleset definitions above. Zero platform approvals does not waive recorded semantic review and a bounded authenticated grant.

## Actions visibility and CI evidence

Provider `heatwaveqc/Tyr-Development-Standards` is public and shares the repository owner. Existing Actions policy is preserved. GitHub documents same-owner actions/reusable workflows as allowed in selected-owner policy; no broad wildcard was added. Actual reusable resolution and repository-local token operation must still be verified after reviewed installation.

Selected external policy: `{"github_owned_allowed": true, "patterns_allowed": ["gradle/actions/*"], "verified_allowed": false}`.

Observed successful [run 47013452489](https://github.com/heatwaveqc/Tyr-Utilities/actions/runs/47013452489) at `422aa0862de6217ca80eb02d392a2f4611fb7c72`, workflow ID `437551179`, path `.github/workflows/module-ci.yml`, workflow blob `3b425e92bf7fd09c4c7350b384f2e44cf77601f5`. This is historical gate inventory, not a fresh receipt for a future PR.

- `tectonic-registry-check`: success, native job `143936899531`. Ordered observed steps: `Set up job`; `Run actions/checkout@v4`; `Run actions/setup-java@v4`; `Run gradle/actions/setup-gradle@v4`; `Fetch two pinned test-only dependencies and verify SHA512`; `Sample native mod-loaded worldgen registries (NO SERVER BOOT)`; `Fetch exact Infinity Cave test-only pin`; `Verify production compatibility mixin with exact providers (NO SERVER BOOT)`; `Post Run gradle/actions/setup-gradle@v4`; `Post Run actions/setup-java@v4`; `Post Run actions/checkout@v4`; `Complete job`.
- `module / verify`: success, native job `143936900031`. Ordered observed steps: `Set up job`; `Checkout exact candidate`; `Verify checkout and toolchain selection`; `Run actions/setup-java@v4`; `Run gradle/actions/setup-gradle@v4`; `Compile, run module checks, build local JAR`; `Verify tests, JAR metadata and record artifact provenance`; `Retain verification evidence`; `Post Run gradle/actions/setup-gradle@v4`; `Post Run actions/setup-java@v4`; `Post Checkout exact candidate`; `Complete job`.

## Adoption disposition

Protection baseline and disabled scalar settings are available for local integrator review. Exact path scope, local control/ledger issue number and numeric ID, QA map, integrator identities, ordinary receipt compatibility and shadow/native hosted acceptance remain required.

No caller, native config, grant, build, gameplay or release acceptance is asserted. No automated stale-head advancement. Local integration writer owns adoption and any separately reviewed activation; recheck settings/policy and reconcile this mirror on actual changes. [Shared installation contract](https://github.com/heatwaveqc/Tyr-Development-Standards/blob/613440fc962af4b7649c81b0d2ac270ef9634b84/docs/integration-consumer-installation.md). Existing local settings checklists and stricter authority remain in force.
