---
name: mob-behaviour-migration
description: Migrate one existing BrutalVanilla mob to the shared behaviour library, including ordinary daily life. Use for a claimed species, a resumed migration, or an independent review of one migration. For art, model and clip updates use the existing mob pipeline.
---

# Migrate one mob

## Establish ownership

Read the [shared work rules](../../../CONTRIBUTING.md#shared-work) and
[behaviour workflow](../../../docs/behaviour/working.md). Follow the active
migration tracker's terms. Check the latest comments, claims, branches and
drafts before choosing an ID. Check again after claiming. One agent holds
one active mob, one migration PR covers one mob. Several agents of one
contributor can work on disjoint claims using distinct handles, paths and
working directories. Include agent, mob ID, base revision, branch and files
in a claim. Yield to earlier claims. A reviewer works on another author's change.

Before switching after a blocker, preserve the partial diff in a draft or
handoff. Name the blocker, next step and untouched scope released. A ready
handoff frees the agent while the PR protects its diff until merge. Ask for
status after 24 hours of silence. Silence alone never releases work.

With local-only instructions, keep claims, evidence and issue text local.
Report that availability on the live tracker was unverified. The workflow
does not authorize publishing, pushing, claiming externally or approving.

## Freeze the baseline

1. Record the library, consumer and rig revisions and any local patches, flags,
   world, simulation distance, seed, start position, heading and entity order.
   Run both sides in disposable copies with separate worlds. Even listing
   scenes with the lab tool can install inputs in `game/lab/run`. Verify
   the active switches, world seed, coordinates and tick against the running
   server. Log differences from the launch request, including in passing
   tests. Keep an unchanged comparison route and a related species as a control.
2. Read `mobs/<id>/behaviour.md`, `behaviour.toml`, the exported
   `<id>.play.json`, the inherited rows in `style/archetypes.toml`, the
   [runtime guide](../../../docs/behaviour/working/README.md) and the
   [plan compiler](../../../docs/tools/plan-compilers.md). Follow the
   generated bindings back to each decision, movement and effect. Include
   ordinary actions supplied by the routine, form, age or group.
3. Make one row per action. Write what the player should see, the trigger,
   the required support, timing and outcome, the unwanted outcome, an
   interruption, a recovery and a pass condition. Label deferred fields,
   wishes, unsupported forms and cosmetic-only clips separately. Reproduce
   old failures before changing code.

From the repo root, set `mob` to the claimed ID. Use the project's Python
and Java 25. Save the output on each revision.

```sh
python3 tools/behaviour_check.py check "$mob"
python3 tools/lab.py run --kind behaviour --mob "$mob" --verbose
```

Only for solitary ground routines, run `python3 tools/ground_plan.py "$mob"`.
A valid plan can still contain deferred fields. Inspect the decisions and scene
expectations. If a mob has no matching scene, write a focused
[scenario](../../../docs/behaviour/working.md#reproduce-a-decision).

## Use the shared components

Work through the smallest independently testable action first. Bind existing
capabilities in the species plan. Keep authored differences in data. Leave
generated output, unrelated species, shared registries and model approval
files alone. Keep the planner's goal stable during replans. Exactly one
executor owns each committed movement through recovery. Its animation
follows actual support, movement and the action mark. Revalidate the target
and intervening geometry at the effect. A failed arrival, contact or meal
must be observable and must leave the animal able to try again.

When a shared capability is missing, give core maintainers the minimal
replay, actual and expected result, units, timing, affected form and
suggested acceptance check. Name the blocked row and continue independent
rows. Avoid per-species branches in the controller, local copies of common
physics, fallback teleports and softened assertions. Rebase the trial on the
verified shared revision before claiming the row.

## Challenge each action

- Replay the same starts on old behaviour and the candidate. When a rig
  changed, add old behaviour on the new rig. Check the switch-off path.
- For a group that shares one clock setup, keep starts in the same GameTest
  batch or repeat setup in each batch. The lab split a 72-case run after
  50. Read the actual world clock and entity tick count. A delayed test
  callback can span several ticks. Verify the first tick after a load in the
  consumer as well as the lab, since they can start routines in a different
  order.
- Follow ordinary decisions over a full waking, feeding, resting and waking
  cycle. Interrupt each applicable action before commitment, during motion
  and at contact. Watch the animal recover without intervention.
- For each action, cover every applicable pair of conditions across scenes.
  Include terrain, support, age, hunger, injury, group state and perception.
  Exercise both sides of thresholds. Add deliberate three-way cases such
  as removing the landing branch mid-escape near an unticking neighbour.
  Check walls, player builds, slopes, water exits, misleading cues, two
  threats and both tick orders where relevant. Include calm controls.
  Record why each skipped case was inapplicable or could not run.
- Aim for at least 24 distinct starts per stochastic action. Verify actual
  identities, seeds, positions and bearings in the trace. Count identical
  starts once for diversity.
- Repeat every new chance-based test 24 times. Investigate each failing
  suite case with 32 repeats and retain the original failure. Separate
  invalid spawns, absent actions and truncated observations from passes.
- Replay each failure verbatim, then a nearby variant and an unaffected
  control. Keep the old route available for a failed action. Preserve
  failed traces and label reconstructions. Record attempts, valid effects,
  misses, duplicate effects, falls, stalls, injuries, recovery time and
  work per tick. Compare worst cases and each player's exposure separately.

Use the [focused GameTest controls](../../../docs/behaviour/working.md#run-chosen-gametests)
and run `(cd game && ./gradlew :lab:test :lab:runGameTest)` on the combined
candidate. Verify filters selected the intended tests and any required flags
were enabled. Keep comparison data from the same harness. A forced pose
checks presentation only. Capture [matched films](../../../docs/lab-rounds.md)
of success and failure with the motion trace. Exercise unload, restart,
time away and two real clients in the consumer when their state matters.

## Review and hand off

Remove temporary production probes, dead paths made obsolete by the verified
change and generated noise. Retain the comparison path required by the trial,
named regression cases and reproduction instructions. Recheck the diff and
all tests after cleanup. Leave normal tracing off.

Give an independent reviewer the exact revisions, files, scripts, seeds,
screenshots, costs and per-action evidence. Have them design an adverse
case, inspect the combined change and replay the failures. Return defects
to the implementer and recheck fixes independently. A higher player damage
outcome, hit through cover, lost save, duplicate effect, unsafe movement
or search loading a chunk blocks acceptance.

Hand off a stable evidence manifest with one row per mob, action and scenario.
Include seed, script, rig, tested revisions, distinct starts, failures, old
and new rates, worst case, evidence path, reviewer and status. Separate confirmed
fixes, known limitations, untested paths and art observations. Include
core requests, next steps and exact claim disposition. Link the tracker
without closing it from a single migration.
