# Command line of `tools/assets.py`

Every command and option of the asset tool. `<id>` is a mob's or an item's id.
Code: `tools/brutalvanilla/cli.py`, `reviewcmd.py`, `workflow.py`, `refs.py`,
`meat.py`. Run it from the repository root with the Python of
[the setup](../setup.md); `python tools/assets.py <command> --help` prints the same.

## Make and check

| Command | Does |
|---|---|
| `build <id>` | Mob: runs `build.py`, writes `<id>.bbmodel` and `<id>.play.json`. Item: runs `icon.py`, writes sprites, game files and `preview/icons.png` |
| `build <id> --form FORM` | Writes `<id>_<form>.bbmodel` from `build(form=FORM)` |
| `build <id> --out PATH` | Writes the model there instead |
| `build <id> --compare` | Prints per cube how the texture changed against the previous build |
| `build <item> --set AXIS=VALUE` | Also writes every member with that value, from all item folders, to `preview/work/` |
| `play <id>` | Writes only the play data |
| `check <id>`, `check --all` | Checks a mob or item, or everything, against its layout guide; exit 1 on a problem |
| `check --drops` | Checks the [drop table](style-files.md#drops) only |

## Look

| Command | Does |
|---|---|
| `preview <id>` | The committed turnaround sheet, and six single views in `preview/work/` |
| `preview <id> --view VIEW` | One view; `--part NAME --margin N` a close-up of a part or cube, `--grid` the texel grid |
| `preview <id> --animation CLIP --frames 8` | The clip's committed sheet of poses, and single frames |
| `preview <id> --pose NAME` | A still of a pose from `POSES` in `build.py`, with `--view` one view |
| `preview <id> --distance` | The mob at its size on screen 4 to 32 blocks away |
| `preview <id> --camera YAW,PITCH` | A free camera; see below |
| `measure <id>` | Sizes and ratios; `--animation CLIP --frames N` rotations and feet; `--pose NAME` a pose |
| `joints <id>` | Gaps, penetration and bare faces where parts meet; `--animation CLIP`; `--sweep [DEGREES]` turns each part alone |
| `ascii <id> --cube C --face F` | Texture faces as ramp indices; `--stats` one line of figures per face |
| `uvmap <id>` | The labelled UV layout, in `preview/work/` |

`--scale` and `--sheet-scale` set the pixels per texel of single views and sheets.
With `--camera`: `--zoom`, `--size WxH`, `--model FILE[:coat]`, `--flat` (grey),
`--part`, `--grid`, and with `--animation` also `--time SECONDS`, `--over CLIP` (a clip
under it), `--standing` (the ambients on) and `--clock SECONDS` for those added
clips. `measure` takes `--model` too.

## Review

| Command | Does |
|---|---|
| `review <id>` | Starts the [review page](../review.md) on 127.0.0.1; `--port`, `--model FILE[:coat]`, `--stop` |
| `review [<item>] --set AXIS=VALUE` | An item's page opened on a set |
| `notes <id>` | Prints the open notes; `--render` writes each one's view |
| `notes <id> --wait [--timeout MINUTES]` | Blocks until the reviewer does something, 1.5 minutes by default; exit 3 means nothing yet |
| `notes <id> --resolve N --reply TEXT` | Answers note N; `--force` though its view did not change |
| `notes <id> --english N --text TEXT` | Note N in English; `--round K` a later round, `--answer K` an answer of its questions |
| `notes <id> --ask TEXT` | A message on the page; with `--options A.bbmodel B.bbmodel` a choice, `--labels`, `--letters N M` |
| `notes <id> --question TEXT --header H --option LABEL [DESC]` | A question; repeat `--option` 2 to 4 times, `--recommend N`, `--multiple` |
| `notes <id> --questions-file PATH` | 1 to 4 questions at once ([format](../review/answering-questions.md#questions)) |
| `notes <id> --withdraw REASON` | Takes back the latest approval |

## Issues and pull requests

| Command | Does |
|---|---|
| `next` | Free ideas in the backlog, and free issues on merged mobs |
| `claim <id>` | Pushes the branch `mob/<id>` or `item/<id>`, writes the first card, opens a draft pull request |
| `update <id> --reason TEXT [--issue N]` | Starts an update of a merged mob on `update/<id>-<n>` |
| `status <id>` | Where it is and what comes next; changes nothing |
| `ship <id>` | After **Ship** on the page: checks, commits, pushes, marks the pull request ready |

`--remote` names another remote than `origin`; `claim`, `update` and `status` take
`--base BRANCH`.

## References and meat

| Command | Does |
|---|---|
| `refs <id> --search TEXT [--limit 8]` | Lists files of Wikimedia Commons with their licence |
| `refs <id> --add FILE [--name NAME --note TEXT]` | Downloads one into the uncommitted `refs/` |
| `cook <ramp>_raw [--kind red\|white\|dark] [--write]` | Proposes a cooked ramp from a raw one ([meat](../items/meat.md#cooked-from-raw)) |
