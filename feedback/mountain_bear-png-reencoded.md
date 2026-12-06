# A rebuild re-encodes every texture

Moving the mountain bear's animations changed nothing in its model or texture, yet `build` and
`build --form old` rewrote all eight PNGs inside the two `.bbmodel` files: the pixels are the same
(compared after decoding: 0 texels differ), only the PNG bytes differ, presumably from another
Pillow or zlib version than the one that built them. `check` passes either way, so nothing points
at it; the diff just shows two whole-file changes, and a texture change and a re-encoding look
alike in it.

I put the committed encodings back (a short script: decode both, assert equal pixels, replace the
base64 string) so the update's diff is the animations alone.

What would help: `build` could keep a texture's committed `source` when the newly painted pixels
are equal to it, or `build --compare` could say "textures: pixels unchanged, bytes re-encoded".
