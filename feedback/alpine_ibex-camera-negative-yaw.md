# `preview --camera -90,0` is refused

## What happened

To look at the right side of the ibex I ran `preview ibex --camera -90,0 --animation
ear_flick_right --time 0.07`. argparse took `-90,0` for an option and stopped with
"argument --camera: expected one argument". `--camera=-90,0` works. The help says yaw 90 is
the mob's left side but does not say how to reach the right side (-90, or 270).

## What would help

Say in the help of `--camera` that the mob's right side is 270 (or `--camera=-90,0`).
