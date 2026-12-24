"""The clips of a flight, blended (docs/behaviour/working/flight.md#the-clips-of-a-flight)."""
import copy
import unittest

from helpers import ROOT

from brutalvanilla import bbmodel, check, flight, play


class Blends(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.eagle = bbmodel.load(ROOT / "mobs/golden_eagle/golden_eagle.bbmodel")

    def problems(self, change):
        """What the check says of the eagle once `change` has edited its clips, by name."""
        model = copy.deepcopy(self.eagle)
        change({play.short(a): a for a in model.animations})
        return flight.problems(model)

    def assertFinds(self, fragment, change):
        found = self.problems(change)
        self.assertTrue(any(fragment in line for line in found), "\n".join(found) or "nothing found")

    def test_every_flier_is_clean(self):
        for folder in sorted((ROOT / "mobs").iterdir()):
            if check.flies(folder):
                with self.subTest(folder.name):
                    self.assertEqual(flight.problems(bbmodel.load(folder / f"{folder.name}.bbmodel")), [])

    def test_two_beats_in_a_loop(self):
        def twice(clips):
            fly = clips["fly"]
            for animator in fly.animators:
                again = copy.deepcopy([k for k in animator.keyframes if k.time > 0])
                for key in again:
                    key.time += fly.length
                animator.keyframes += again
            fly.length *= 2
        self.assertFinds("'fly' has 2 beats", twice)

    def test_a_beat_that_starts_in_the_upstroke(self):
        def backwards(clips):
            fly = clips["fly"]
            for animator in fly.animators:
                for key in animator.keyframes:
                    key.time = fly.length - key.time
        self.assertFinds("not in its downstroke at 0 s", backwards)

    def test_beats_in_glide(self):
        self.assertFinds("glide holds the wings still",
                         lambda clips: turn(clips["glide"], "wing_right", 15, mirror="wing_left"))

    def test_a_gait_that_lifts_the_body(self):
        def lift(clips):
            brake = clips["brake"]
            keys = [bbmodel.Keyframe("position", t * brake.length, "linear", [(0.0, y, 0.0)])
                    for t, y in ((0, 0.0), (0.5, 2.0), (1, 0.0))]
            next(a for a in brake.animators if a.name == "body").keyframes += keys
        self.assertFinds("the body goes up and down", lift)

    def test_uneven_wings(self):
        self.assertFinds("the wings of 'glide' differ",
                         lambda clips: turn(clips["glide"], "wing_right", 12, always=True))


def turn(animation, part, degrees, mirror=None, always=False) -> None:
    """Lifts a wing by a turn, at every key or over the middle of the clip; `mirror` turns the other way."""
    for animator in animation.animators:
        sign = 1 if animator.name == part else -1 if animator.name == mirror else 0
        keys = [k for k in animator.keyframes if k.channel == "rotation"]
        if not sign or not keys:
            continue
        if not always:
            first = keys[0].points[0]
            animator.keyframes = [k for k in animator.keyframes if k.channel != "rotation"] + [
                bbmodel.Keyframe("rotation", t * animation.length, "linear", [first]) for t in (0, 0.5, 1)]
            keys = animator.keyframes[-2:-1]
        for key in keys:
            point = list(key.points[0])
            point[2] += sign * degrees
            key.points = [tuple(point)]


if __name__ == "__main__":
    unittest.main()
