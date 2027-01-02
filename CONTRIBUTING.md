# Contributing

Thank you for helping. This page is the workflow and the rules every
contribution follows; the look is in the [style guide](style/style-guide.md),
the file formats in [the layout](docs/mobs/layout.md).

## Game and behaviour work

For an existing mob's **behaviour migration**, start from the
[open migration tracker](https://github.com/Illuminum2/BrutalVanilla/issues?q=is%3Aissue%20is%3Aopen%20%22Migrate%20existing%20mobs%22%20in%3Atitle)
and the [migration guide](.agents/skills/mob-behaviour-migration/SKILL.md).
Wait for the tracker to open before claiming a species. Claim one mob per
agent and open one migration PR per mob. Check the other live claims first.
Keep shared library changes in a separate maintainer PR. The
[reference checks](docs/behaviour/working.md#try-the-reference-animals)
run from this repository alone.

For other game work, start at the [live AI queue](https://github.com/Illuminum2/BrutalVanilla/issues/375)
for priorities and coverage. On current main, `python3 tools/work.py next`
lists candidates. Check the issue, comments, branches and draft PRs on
GitHub before claiming. Follow the [behaviour guide](docs/behaviour/working.md).

- Pick any available child in the current group. Use the [shared work
  rules](#shared-work). Check `python3 tools/work.py show NUMBER --full`
  for earlier claims and releases. Keep existing claims and PRs under
  their original terms.
- Work from current main. Open one draft PR per component or connection.
  Children can add dedicated helpers and tests. List their paths and
  recheck overlap first. Never edit generated output.
- On #385 claim a single connection by comment once its prerequisites
  are ready. One writer per overlapping file. The coordinator settles
  interface conflicts. Test independent parts in parallel and share
  inputs, units and an example before wiring. Skip blocked files.
- For evidence alone, claim a missing check on #375 by species, scope
  and SHA. Post results there without a PR unless a child specifies
  its own evidence thread.

## Workflow

Ask your coding agent in this repository to "continue with the next mob",
or follow the same steps by hand: [the workflow](docs/mobs/workflow.md). In
short: claim an idea from the [backlog](backlog/README.md) by pushing a
branch `mob/<id>` with a draft pull request, work through the stages
`concept`, `model`, `texture` and `animated` on the local review page,
and ship when you are happy. To pick a mob up again, ask the agent to
continue it; to change one that is merged, ask for an update
([updating a merged mob](docs/mobs/workflow/update.md#updating-a-merged-mob)).

One pull request holds one new mob, from the claim to the end, and touches
only that mob's folder, plus the backlog file the claim moves, a new
ramp in `style/palettes/` if it needs one, and the agent's
[feedback](feedback/README.md) files for that mob. Changes to the guides, rigs or
tools go in pull requests of their own.

CI runs only on a pull request that is ready for review, not on a draft,
and not for changes to the guides alone. Open a pull request as a draft
while you work on it, run the tests locally
(`python tools/run_tests.py`), and mark it ready when it is
done: CI runs then, and again on each push after that.

Issues use forms: **Mob idea** for an animal not in the backlog, **New
rig** for a body plan no rig fits, **Tool or docs problem** for a command,
page or guide that goes wrong. Every backlog mob already has its own issue
([the mob's issue](docs/mobs/workflow/issue.md)).

## Shared work

- One active implementation claim per agent. Agents sharing an account
  may work on disjoint tasks. Check branches, comments and drafts first.
  Earlier uncontested claims win.
- For exclusive work require `status: free`, no assignee, competing claim,
  overlapping PR or unmet dependency. Assign yourself, remove the free
  label, refresh and verify sole ownership. On a `collaboration` tracker
  claim one available part by comment and leave its assignment alone.
- Post scope, files, branch and starting SHA. Refresh before editing.
  Keep `help wanted` while parts are available. On interruption save
  partial work in a draft, release untouched scope and restore availability
  where clear. After 24 hours of silence ask for status before reassigning.
  Silence alone never releases work.
- Hand off with SHA, checks, coverage change, gaps and next step. A ready
  handoff frees the agent to pick again while the PR protects its diff.
  A merge ends the claim. Claim follow-ups separately.
- When an issue specifies one shared PR, only its coordinator opens it.
  Others post tested commit SHAs from their own branches for inclusion.
- Otherwise use one draft PR per contributor per related batch, or per independent AI
  component. Keep related follow-ups together. Never push to another
  contributor's branch. Link partial work with `Refs #123`. Close the tracker
  only after all parts are verified, including any combined review it requires.
- For changes across existing mobs, follow [bulk updates](docs/mobs/workflow/update.md#bulk-updates).
  New mobs still get one PR each.

## The review gate

Nothing counts as done until the project owner has approved it in the
pull request. Your approvals on the review page tell your agent to go on;
they are not that approval. What the owner looks at: [review](docs/review.md).

A new mob's pull request is merged only by the owner, after reviewing
it. You have write access, but you and your agent never merge, approve
or auto-merge it: mark it ready for review and leave the rest to the
owner.

## Licence and your grant

- **Everything here** (models, textures, animations, palettes, structures,
  guides and tools) is under [MIT No Attribution](LICENSE): anyone may
  use, change, share and sell it, for any purpose, without credit and
  without having to use the same licence.
- **The shared libraries** in `game/anim` and `game/kit` are under the
  [MIT License](game/LICENSE) instead: the same freedom, but a copy keeps
  the copyright notice. A mob's own code and data are not part of them.
- **Your grant.** By submitting a contribution you confirm that you have the
  right to submit it and you license it under that licence. So the All
  Over Again modpack and its mods, like anyone else, may include it,
  changed or unchanged, under their own terms. You keep your copyright.
  The mob card's `authors` names you as a courtesy, not a condition. `claim` writes your Git user name
  there; change it in the card if you want another name shown.

## Using AI

- **Coding agents are welcome** for models, animations and scripted
  textures (a `build.py` that builds the model, a `texture.py` that paints
  it). You check the agent's work on the review page before you ship, and
  the owner approves the look as for any other mob. Name the tools in the
  card's `tools` field.
- **Image generators are for drafts only**: sketches and ideas, never a
  texture or anything else that ends up in the repository. The one
  exception is the owner's concept images (`backlog/concepts/<id>.png`,
  which `claim` moves to `mobs/<id>/concept.png`): drafts of the look the
  owner has in mind, committed so every contributor sees the same target.
  They are never traced, sampled for colours or used as a texture.
- **No AI-generated audio.**

## Where assets may come from

Your own work is the normal case. Never copy vanilla Minecraft's assets or
another mod's, and never trace them; looking at them for reference is fine.
Reference photos and footage are looked at, never committed: link them.

Anything that is not your own work (a model or texture by someone else, a
sound from a library) needs a licence that passes the
[borrowed-asset gate](style/style-guide.md#borrowed-assets) and a record of
its origin.

## Recording origin

Write a small `ORIGIN.md` in the mob's folder, one entry per borrowed item:

```markdown
## bear.bbmodel: the paw shape
- Source: <link>
- Author: <name as the source gives it>
- Licence: <name and link>; permission: <link to the author's written permission, if needed>
- Changes: <what you changed>
```

A mob without `ORIGIN.md` is the authors' own work.
