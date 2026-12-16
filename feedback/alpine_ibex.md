# Feedback: alpine_ibex

- Agent: Claude Code, Claude Opus 5.5
- Sessions: at least 2 (the first version; the owner's change requests)
- Rounds: from `review/notes.json`: concept 1, model 0, texture 0, animated 3. The change requests brought no new notes on the page; the contributor accepted them in the conversation.

## What worked well

- `status ibex` listed the owner's two reviews and the open points, and `check` warned about each missing animation and each old variant.
- `measure --model <form>.bbmodel --pose <name>` found a fault that the main model hid: the old form's 5-texel beard went 2.12 texels into the ground in `grazing` and 1.48 in `lying`.
- The warnings of `gait.walk` led straight to a clean gallop: swing 27 to 21 degrees, pitch 3 to 2 degrees, heave 0.4 to 0.3 texel. Slide is now 0.03 texel at most.
- Update 78: the issue's numbered move and `check ibex`'s five warnings were a complete checklist; the red deer's `build.py` and clip notes gave the breath, sway and gesture sizes to start from, and `measure --animation` printed each loop section's seam, so the graze and sleep loops closed on the first try with the close fit (`tolerance={"rotation": 0.1, "position": 0.01}`).

- Update 1 (#253): the #269 selector check, `measure --animation run` (it now prints the run's slide from the card's table) and `joints.report` run against a fresh build of HEAD answered the update in numbers; the saiga's swing 30 and duty 0.28 fitted the ibex at once. The contributor shipped without notes.

## What did not work

- `status` said "the reviewer pressed Ship and it is not shipped yet: preview, check and ship", although the mob was shipped and the owner had asked for changes. Following that line would have shipped without the changes.
- After the owner's change requests the page still shows "Abgeschlossen. Der Agent stellt den Pull Request fertig" from the old Ship. The contributor sees no sign that new work is going on.
- With nine animations a build of one model takes about a minute and the whole round (main model, two forms, preview, check) about five. Nothing shows in the conversation meanwhile, and the contributor asked whether anything was running.
- A still of a rest pose looks unchanged after animation work; the contributor took that for a failed update. The page could mark new animations in the menu.
- `measure --animation run` says slide is measured only for the walk, although `run` has its own card table. The figures came from printing `gait.walk`'s result.
- Update 78: `Timeline(ground=True)` lifted the whole sleeping mob by up to 0.14 texel without a word, in step with the head's nod, because the lying chin is 0.07 under the ground; only reading `t.lifted` showed it. `preview --camera -90,0` is refused by the argument parser ([ibex-camera-negative-yaw](alpine_ibex-camera-negative-yaw.md)).

- Update 1 (#253): a fresh build of HEAD's `build.py` already differs from the committed bbmodels (tool drift), so compare the new run against that build, not against the committed files.

## Tips and tricks

- Lying with the legs folded (body 14 long, legs 9): turn the forelegs back and the hind legs forward by 90 degrees, then slide them apart along the body (-4.6 and +2.6 texels) and 0.5 in and 0.9 out, so they do not share faces.
- A goat goes down forelegs first and gets up rump first. One kneeling pose (body -30 degrees about the hind hips) serves both.
- For a head down to the ground, push the neck part forward (2.2 texels) as it turns, or it goes through the forelegs.
- Check every pose on every form, not only on the main model.
- Stop a running build before editing `build.py`.
- Update 78: when clips are joined end to end, shift a formula's phase by the offset (`wave(16, 1.4, -10.4 / 1.4)`) so it keeps its old shape. Leave the neck `loose` in `ground=True` when the chin rests on the ground in the pose. Check an ear flick's direction by rotating the ear box's corners with `brutalvanilla.animate._rotations`: pitch +18 moves a sideways ear's top 0.6 texel towards the tail.

- Update 1 (#253): `joints.report` takes the animation objects; filtering them by `a.name == "run"` silently matches none, since the names are `animation.<id>.run`, and the report then shows no animation at all.

## Problems found

- `joints` flags `neck/throat - body/chest` (3.13 texels in `graze`, 1 in sleep) because it compares box by box. The neck's other box still closes the joint and no hole shows, so this CHECK line is not a fault.
- Earlier problems: [ibex-formula-gets-array](alpine_ibex-formula-gets-array.md), [ibex-joints-no-variants](alpine_ibex-joints-no-variants.md), [ibex-refs-rate-limit-message](alpine_ibex-refs-rate-limit-message.md).
- Update 78: `joints` flags the legs drawn up by `ground=True` in `sleep` (1.07 and 1.77 texels into the body), and the old pose's beard in the skull (1.95) and neck/throat gap (1, and 3.13 in `graze`); none of them new to the poses, only the legs' is new and replaces feet 1.6 to 2.0 texels under the ground.
- Update 1 (#253): `hind_leg_right - body/rump` still flags 1.73 texels in the run, as main did (1.71); the faster gallop removed the left one's CHECK (1.0 -> 0.79).
