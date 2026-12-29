# The request process

The JSON protocol the review tools use to ask the generator for objects:
request, response, object and error fields.
Code: `game/objects/src/main/java/brutalvanilla/objects/review/ReviewProcess.java` and
`ReviewJson.java`; the Python side is `tools/objects_bridge.py`.

## The process

```sh
./gradlew :objects:reviewJar        # writes objects/build/libs/objects-0.1.0-review.jar
java -jar objects/build/libs/objects-0.1.0-review.jar [--definitions <dir>]
```

One JSON message per line on stdin, one response per line on stdout, in order;
blank lines are skipped. stderr gets a start line (`objects: revision 5,
definitions [...]`) and the stack trace of any internal error. Without
`--definitions` the bundled definitions are used; with it, every `*.json` in the
directory (a bad file or argument exits with status 2 before serving). The framing
is fixed; later versions only add fields.

Request line:

```json
{"id": "r1", "requests": [{"definition": "aoa:fir", "seed": "482917362", "age": 0.65}],
 "definitions": {"aoa:fir": {...}}}
```

- `id` (string, required) is echoed.
- `requests` (array, required) is answered result by result, in order; one failing
  request does not stop the others. A batch gives exactly what each request gives
  alone.
- `definitions` (optional) maps an ID to a definition that overrides or adds to the
  loaded ones for this line only. The key must equal the definition's `id`.

A request:

| Field | | |
|---|---|---|
| `definition` | required | a loaded or inline definition ID |
| `seed` | required | decimal string, signed 64-bit |
| `age` | standing trees: required, in [0, 1]; the other tree forms: optional, the age the tree had; boulders: absent | 0 is a shoot, 0.25 young, 0.65 mature, 1 old. Without it a stump, broken or fallen tree draws one, see [stumps, broken and fallen trees](dead-forms.md); `meta.age` stays `null` |
| `environment` | optional, string values | trees: `stand` = a key of `crown.clearance` or, with a `krummholz` block, [`wind_beaten`](conifer.md#krummholz) (conifer), `crown.stands` (rainforest) or `stands` (umbrella, bottle, shrub), e.g. `open`, `sheltered_stand`; stilt takes either and grows the same in both; boulders and the other tree forms: empty |
| `form` | optional, `standing` (default), `fallen`, `stump` or `broken` | `fallen` needs a definition with a `fallen` block; `stump` and `broken` work for every tree with a trunk, so not for a shrub |
| `condition` | optional, fallen, stump and broken only: `fresh`, `weathered`, `decayed` | without it the seed draws one by the weights in the definition's `fallen` block (0.25, 0.5, 0.25 without one) |

Response line: `{"id", "results": [...]}` where each result is
`{"ok": true, "object": {...}}` or `{"ok": false, "error": {"code", "message", "path"}}`.
A line that cannot be used as a whole gets `{"id": <id or null>, "error": {...}}` and
the process carries on.

The object:

| Field | |
|---|---|
| `blocks` | `[x, y, z, role, orientation]`; y = 0 is the ground layer (stilt roots and sunk fieldstones reach below it), the trunk or boulder centre at x = z = 0. Orientation is `x`, `y`, `z` (log axis) or `none` |
| `branches` | trees: `[{id, parent, blocks}]`, `blocks` are indices into `blocks`. `trunk` (parent `null`) comes first and holds the logs and the leader; krummholz has a further stem per `s<n>` and its needles in `crown`; standing boughs are `b<tier>.<slot>` (tiers counted from the lowest, parent `trunk`); the limb stubs of fallen and broken trees `stub<n>` (the tree's n-th limb, or a number past its last where it had none), the root plate of a fallen tree `roots`, a side shoot on a stump `shoot`. Every block is in exactly one branch. A bough whose trunk face is taken keeps its ID with no blocks; boulders: `[]` |
| `foliage` | indices of the needle blocks |
| `attachments` | `[{pos, face, role, branch}]`: exposed faces where something may grow. `role` is the surface role (`bark` on wood, the block's own role on exposed or rotten wood and on stone); `branch` is the branch ID or `null`. Foliage has none; down faces at y = 0 are left out |
| `meta` | `definition`, `seed` (string), `age` (or `null`), `revision` (the generator revision, an integer; a change to any output raises it), `form`, `environment` (sorted), `condition` (`null` for standing trees and boulders), `measures` |

`measures`: `height` and `width` (the larger horizontal extent) always; trees also
`clearance` (the lowest needle tier allowed), fallen trees `length`.

Error codes: `malformed_json`, `invalid_request`, `invalid_definition`,
`unsupported_shape`, `unknown_definition`, `invalid_seed`, `invalid_age`,
`invalid_environment`, `internal_error` (a bug here). Paths name the field:
`requests[0].age`, `definitions.aoa:fir.parameters.boughs.reach[1]`, and for
`--definitions` files `fir.json: parameters...`.
