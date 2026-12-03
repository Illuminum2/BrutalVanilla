# Feedback: ibex

- Agent: Claude Code, Claude Opus 5.5
- Sessions: at least 2 (the first version; the owner's change requests)
- Rounds: from `review/notes.json`: concept 1, model 0, texture 0, animated 3. The change requests brought no new notes on the page; the contributor accepted them in the conversation.

## What worked well

- `status ibex` listed the owner's two reviews and the open points, and `check` warned about each missing animation and each old variant.
- `measure --model <form>.bbmodel --pose <name>` found a fault that the main model hid: the old form's 5-texel beard went 2.12 texels into the ground in `grazing` and 1.48 in `lying`.
- The warnings of `gait.walk` led straight to a clean gallop: swing 27 to 21 degrees, pitch 3 to 2 degrees, heave 0.4 to 0.3 texel. Slide is now 0.03 texel at most.

## What did not work

- `status` said "the reviewer pressed Ship and it is not shipped yet: preview, check and ship", although the mob was shipped and the owner had asked for changes. Following that line would have shipped without the changes.
- After the owner's change requests the page still shows "Abgeschlossen. Der Agent stellt den Pull Request fertig" from the old Ship. The contributor sees no sign that new work is going on.
- With nine animations a build of one model takes about a minute and the whole round (main model, two forms, preview, check) about five. Nothing shows in the conversation meanwhile, and the contributor asked whether anything was running.
- A still of a rest pose looks unchanged after animation work; the contributor took that for a failed update. The page could mark new animations in the menu.
- `measure --animation run` says slide is measured only for the walk, although `run` has its own card table. The figures came from printing `gait.walk`'s result.

## Tips and tricks

- Lying with the legs folded (body 14 long, legs 9): turn the forelegs back and the hind legs forward by 90 degrees, then slide them apart along the body (-4.6 and +2.6 texels) and 0.5 in and 0.9 out, so they do not share faces.
- A goat goes down forelegs first and gets up rump first. One kneeling pose (body -30 degrees about the hind hips) serves both.
- For a head down to the ground, push the neck part forward (2.2 texels) as it turns, or it goes through the forelegs.
- Check every pose on every form, not only on the main model.
- Stop a running build before editing `build.py`.

## Problems found

- `joints` flags `neck/throat - body/chest` (3.13 texels in `graze`, 1 in sleep) because it compares box by box. The neck's other box still closes the joint and no hole shows, so this CHECK line is not a fault.
- Earlier problems: [ibex-formula-gets-array](ibex-formula-gets-array.md), [ibex-joints-no-variants](ibex-joints-no-variants.md), [ibex-refs-rate-limit-message](ibex-refs-rate-limit-message.md).
