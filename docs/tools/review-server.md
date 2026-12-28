# The review server

How `python tools/assets.py review <id>` serves the page, and where its state is.
Code: `tools/brutalvanilla/review.py` (`App`, `Handler`, `serve`), the browser half
in [`tools/review/`](../../tools/review/README.md). How to review:
[review](../review.md).

One process per asset listens on 127.0.0.1, on a port derived from the id
(`mob_port`, 49152 to 65535) unless `--port` names one. The page draws the model
itself with WebGL; the server only computes the scene, so page and
`preview --camera` show the same view. The server reads and writes inside the
asset's folder and runs nothing.

## Routes

| Method | Path | Gives or takes |
|---|---|---|
| GET | `/` | The page: `tools/review/index.html`, or `item/index.html` |
| GET | `/api/info` | The card's facts, models, clips, stage |
| GET | `/api/scene`, `/api/texture`, `/api/frames` | Cubes with world matrices; the sheet; matrices per frame of a clip, with what plays under it |
| GET | `/api/pick`, `/api/render` | What a point on the image hits; an image, where WebGL is missing |
| GET, POST | `/api/notes` | The notes; a new note or round |
| POST | `/api/notes/accept` | Accept all answered notes |
| POST | `/api/events` | Approve, Ship, reopen |
| GET | `/api/agent` | Whether the agent listens or works, and its messages |
| POST | `/api/choice` | The answer to two options |
| GET, POST | `/api/questions` | The open questions; the answers |
| POST | `/api/attachments` | An image, the one body that is not JSON |
| GET | `/api/concept`, `/api/refs`, `/api/palettes`, `/api/de` | Concept texts, references, ramps, German texts |
| POST | `/api/language`, `/api/stop` | The reviewer's language; end the server |
| GET | `/api/item`, `/api/set` | Items only: members and captions; a set across folders |
| GET | `/refs/`, `/shots/`, `/attachments/`, `/sprites/` | Images by name |

## Files in `<asset>/review/`

| File | Holds | Committed |
|---|---|---|
| `notes.json` | Notes, their rounds and answers, approvals, Ship | yes |
| `messages.json`, `choice.json`, `questions.json` | What the agent shows or asks now | no |
| `waiting`, `handling.json` | The agent listens; what it works on | no |
| `de.json`, `language.json` | German texts; the reviewer's language | no |
| `source/`, `changes/` | The hand-written sources as last answered; the diff per answer | no |
| `shots/`, `attachments/` | Views kept with notes; images the reviewer attached | no |
| `server.json` | The running server's port | no |

Agent and page meet only in these files: `notes` reads and writes them, the page
polls `/api/agent`. Approvals and Ship are taken only while `notes --wait` runs.
