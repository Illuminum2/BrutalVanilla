import contextlib
import io
import math
import unittest
import unittest.mock

import numpy as np
from helpers import BearCopy

from brutalvanilla import animate, cli, geometry
from brutalvanilla.animate import REST, Pose, Timeline, curve, own_scale, pos, rot, scale, twitch, wave
from brutalvanilla.build import Box, BuildError, Model, Part, mirror


def critter() -> Model:
    """A body with a head, a tail and a pair of ears and legs."""
    mob = Model("critter")
    body = mob.add(Part("body", pivot=(0, 6, 0)))
    torso = body.add(Box("torso", (6, 4, 10))).at((-3, 5, -5))
    head = body.add(Part("head", pivot=(0, 8, -5)))
    skull = head.add(Box("skull", (4, 4, 4))).attach(torso, "front", align=["top"], inset=1)
    ear = head.add(Part("ear_right", pivot=(1, 10, -7)))
    ear.add(Box("ear_right", (1, 2, 2))).attach(skull, "top", align=["right"], inset=1)
    head.add(mirror(ear))
    tail = body.add(Part("tail", pivot=(0, 8, 5)))
    tail.add(Box("tail", (2, 2, 3))).attach(torso, "back", align=["top"], inset=1)
    leg = body.add(Part("leg_right", pivot=(2, 6, 0)))
    leg.add(Box("leg_right", (2, 6, 2))).at((1, 0, -1))
    body.add(mirror(leg))
    return mob


def played(model, name, part, channel, times):
    """What the game plays: the renderer's sampler over the saved keys."""
    anim = next(a for a in model.read().animations if a.name.endswith("." + name))
    animator = next(a for a in anim.animators if a.name == part)
    keys = [k for k in animator.keyframes if k.channel == channel]
    return np.array([geometry._channel_value(keys, t) for t in times])


class Eases(unittest.TestCase):
    def test_ends_and_shapes(self):
        s = np.linspace(0, 1, 10001)
        for name in ("linear", "in", "out", "in_out", "overshoot", "settle"):
            e = animate.easing(name)
            with self.subTest(ease=name):
                self.assertAlmostEqual(float(e(np.array([0.0]))[0]), 0, places=9)
                self.assertAlmostEqual(float(e(np.array([1.0]))[0]), 1, places=9)
        self.assertAlmostEqual(float(animate.easing("in")(np.array([0.5]))[0]), 1 - math.cos(math.pi / 4))
        self.assertAlmostEqual(float(animate.easing("out")(np.array([0.5]))[0]), math.sin(math.pi / 4))
        self.assertAlmostEqual(float(animate.easing("in_out")(np.array([0.5]))[0]), 0.5)
        self.assertAlmostEqual(float(animate.easing("overshoot", 0.2)(s).max()), 1.2, places=3)
        settle = animate.easing("settle", 0.1)
        self.assertAlmostEqual(float(settle(np.array([0.4]))[0]), 1.1, places=9)
        self.assertAlmostEqual(float(settle(np.array([0.8]))[0]), 1 - 0.01, places=9)
        with self.assertRaises(BuildError):
            animate.easing("bounce")

    def test_each_ease_as_played(self):
        """A 40 degree move with each ease: the game plays it within the tolerance of its definition."""
        for name in ("linear", "in", "out", "in_out", "overshoot", "settle"):
            mob = critter()
            t = Timeline(mob.animation("move", 1.5, "once"))
            fits = t.at(0.25, REST).at(1.25, Pose(head=rot(40)), ease=name).write()
            times = np.linspace(0, 1.5, 601)
            s = np.clip((times - 0.25) / 1.0, 0, 1)
            intended = 40 * animate.easing(name)(s)
            got = played(mob, "move", "head", "rotation", times)[:, 0]
            with self.subTest(ease=name, keys=fits[0].keys):
                self.assertLessEqual(np.abs(got - intended).max(), animate.TOLERANCE["rotation"])
                self.assertLessEqual(fits[0].error, animate.TOLERANCE["rotation"])
                if name == "linear":
                    self.assertEqual(fits[0].keys, 4)         # 0, 0.25, 1.25 and the end


class Poses(unittest.TestCase):
    def test_mirror_swaps_sides_and_signs(self):
        pose = Pose(leg_right=rot(-38, 5, 8) + pos(1, 2, 3), body=rot(0, 10, 4), tail=scale(1.1))
        m = pose.mirrored()
        self.assertEqual(m.move("leg_left"), animate.Move((-38, -5, -8), (-1, 2, 3)))
        self.assertEqual(m.move("body").rotation, (0, -10, -4))
        self.assertEqual(m.move("tail").scale, (1.1, 1.1, 1.1))
        self.assertEqual(m.move("leg_right"), animate.Move())
        self.assertEqual(m.mirrored(), pose)

    def test_mirrored_pose_poses_the_mirrored_part(self):
        """The left leg in the mirrored pose is the right leg in the pose, reflected in x."""
        bb = critter().read()
        pose = Pose(leg_right=rot(-30, 12, 9) + pos(0.5, 1, -1))
        right = [q for q in geometry.posed_quads(bb, pose.offsets()) if q.cube.name == "leg_right"]
        left = [q for q in geometry.posed_quads(bb, pose.mirrored().offsets()) if q.cube.name == "leg_left"]
        a = np.unique(np.round(np.concatenate([q.points for q in right]), 6), axis=0)
        b = np.unique(np.round(np.concatenate([q.points for q in left]) * (-1, 1, 1), 6), axis=0)
        np.testing.assert_allclose(a, b, atol=1e-6)

    def test_blend_and_merge(self):
        a, b = Pose(head=rot(10), tail=scale(1.2)), Pose(head=rot(30, 4))
        half = a.blend(b, 0.5)
        self.assertEqual(half.move("head").rotation, (20, 2, 0))
        self.assertEqual(half.move("tail").scale, (1.1, 1.1, 1.1))
        self.assertEqual(a.blend(b, 0), Pose(head=rot(10), tail=scale(1.2), **{}).blend(b, 0))
        self.assertEqual((a | b).move("head").rotation, (30, 4, 0))
        self.assertEqual((a | b).move("tail").scale, (1.2, 1.2, 1.2))


class Timelines(unittest.TestCase):
    def test_lag_delays_one_part(self):
        mob = critter()
        up = Pose(head=rot(-20), tail=rot(30))
        Timeline(mob.animation("look", 2, "once")).at(0, REST).at(1, up, ease="linear", lag={"tail": 0.3}).write()
        head = played(mob, "look", "head", "rotation", [0.5, 1.0])[:, 0]
        tail = played(mob, "look", "tail", "rotation", [0.65, 1.0, 1.3])[:, 0]
        np.testing.assert_allclose(head, [-10, -20], atol=0.01)
        np.testing.assert_allclose(tail, [15, 30 * 1.0 / 1.3, 30], atol=0.01)

    def test_hold_keeps_the_lag(self):
        mob = critter()
        t = Timeline(mob.animation("look", 3, "once"))
        t.at(0, REST).at(1, Pose(tail=rot(30)), ease="linear", lag={"tail": 0.3}).hold(until=2)
        t.at(2.5, REST, ease="linear")
        t.write()
        np.testing.assert_allclose(played(mob, "look", "tail", "rotation", [1.3, 2.3])[:, 0], [30, 30], atol=0.01)

    def test_refusals(self):
        mob = critter()
        t = Timeline(mob.animation("x", 1, "once")).at(0.5, REST)
        with self.assertRaises(BuildError):
            t.at(0.5, REST)                                  # times must rise
        with self.assertRaises(BuildError):
            t.at(0.9, REST, lag={"tail": 0.2})               # past the end
        with self.assertRaises(BuildError):
            t.at(0.95, REST, ease="wobble")

    def test_add_layers_a_formula(self):
        mob = critter()
        t = Timeline(mob.animation("sway", 2, "once")).at(0, Pose(body=rot(10))).hold(until=2)
        t.add("body", "rotation", z=wave(3, 1))
        t.write()
        times = np.linspace(0, 2, 81)
        got = played(mob, "sway", "body", "rotation", times)
        np.testing.assert_allclose(got[:, 0], 10, atol=0.01)
        np.testing.assert_allclose(got[:, 2], 3 * np.sin(2 * np.pi * times), atol=animate.TOLERANCE["rotation"])


class Curves(unittest.TestCase):
    def test_sampler_matches_the_renderer(self):
        rng = np.random.default_rng(1)
        times = np.sort(rng.uniform(0, 2, 7))
        times[0], times[-1] = 0, 2
        values = rng.uniform(-20, 20, (7, 3))
        cat = rng.uniform(size=7) > 0.5
        keys = [animate._Key(t, "catmullrom" if c else "linear", [tuple(v)]) for t, v, c in zip(times, values, cat)]
        t = np.linspace(0, 2, 333)
        expected = np.array([geometry._channel_value(keys, x) for x in t])
        np.testing.assert_allclose(animate._play(times, values, cat, t), expected, atol=1e-9)

    def test_within_tolerance(self):
        for channel, f, tolerance in (("rotation", wave(5, 4), None), ("position", wave(0.5, 2, 0.25), 0.01),
                                      ("rotation", twitch(1.6, 25), None)):
            mob = critter()
            fit = curve(mob.animation("idle", 4), "head", channel, y=f, tolerance=tolerance)
            times = np.linspace(0, 4, 1601)
            got = played(mob, "idle", "head", channel, times)[:, 1]
            limit = tolerance or animate.TOLERANCE[channel]
            with self.subTest(channel=channel, keys=fit.keys):
                self.assertLessEqual(np.abs(got - f(times)).max(), limit)
                self.assertLessEqual(fit.error, limit)

    def test_numbers_and_plain_functions(self):
        mob = critter()
        curve(mob.animation("idle", 2), "body", "scale", x=1.015 + wave(0.015, 2), y=lambda t: 1 + 0.01 * math.sin(math.pi * t))
        got = played(mob, "idle", "body", "scale", [0.5, 1.0])
        np.testing.assert_allclose(got[:, 0], [1.03, 1.015], atol=0.002)
        np.testing.assert_allclose(got[:, 1], [1.01, 1.0], atol=0.002)
        np.testing.assert_allclose(got[:, 2], [1, 1], atol=1e-9)

    def test_one_source_per_channel(self):
        mob = critter()
        anim = mob.animation("idle", 2)
        curve(anim, "tail", "rotation", y=wave(4, 2))
        with self.assertRaises(BuildError):
            curve(anim, "tail", "rotation", x=wave(4, 2))


class LinearFit(unittest.TestCase):
    def test_replaying_only_the_split_stretch(self):
        """The fit replays only what a new key changes, and picks the keys a replay of everything picks."""
        t = np.linspace(0, 3, 721)
        for loop in (False, True):
            target = np.stack([9 * np.sin(2 * np.pi * t / 3), 4 * np.sin(4 * np.pi * t) + t * (3 - t), 0 * t], axis=1)
            chosen = {0, 100, 720}
            while True:
                idx = sorted(chosen)
                error = np.abs(animate._play(*animate._keys(t, target, idx, "linear", loop), t) - target).max(axis=1)
                if error.max() <= 0.05:
                    break
                chosen.add(int(np.argmax(error)))
            with unittest.mock.patch.object(animate, "SEAM", math.inf):     # the keys before the seam gets its own
                self.assertEqual(animate._fit(t, target, [100], 0.05, loop, "linear"), idx)
                self.assertGreater(len(animate._fit(t, target, [100], 0.05, loop, "linear", enough=9)), 9)


class Seam(unittest.TestCase):
    def test_loop_seam_has_no_kink(self):
        """A wave whose seam falls where the curve is steepest: first and last key equal, and the
        slope just after the start equals the slope just before the end, as the game plays it."""
        for f in (wave(5, 4), wave(5, 4, 0.1), wave(2, 2) + wave(3, 4, 0.3)):
            mob = critter()
            fit = curve(mob.animation("idle", 4), "tail", "rotation", y=f)
            keys = sorted((t, v) for (p, c, t), (v, _) in mob.animations[0].keys.items() if p == "tail")
            h = 1e-3
            v = played(mob, "idle", "tail", "rotation", [0, h, 4 - h, 4])[:, 1]
            with self.subTest(keys=fit.keys, interpolation=fit.interpolation):
                self.assertEqual(keys[0][1], keys[-1][1])
                self.assertLessEqual(abs((v[1] - v[0]) / h - (v[3] - v[2]) / h),
                                     animate.TOLERANCE["rotation"] * animate.SEAM)
                self.assertLessEqual(fit.seam, animate.TOLERANCE["rotation"] * animate.SEAM)

    def test_catmull_rom_loop_ends_linear(self):
        """When catmull-rom keys win on a loop, the two segments at the seam are linear: the game's
        catmull-rom clamps there and would halve the slope."""
        mob = critter()
        fit = curve(mob.animation("idle", 4), "tail", "rotation", y=wave(4, 4), tolerance=0.05)
        self.assertEqual(fit.interpolation, "catmullrom")
        keys = sorted((t, i) for (p, c, t), (_, i) in mob.animations[0].keys.items() if p == "tail")
        self.assertEqual((keys[1][1], keys[-1][1]), ("linear", "linear"))
        self.assertTrue(all(i == "catmullrom" for _, i in keys[2:-1]))

    def test_a_loop_must_close(self):
        mob = critter()
        with self.assertRaises(BuildError) as e:
            curve(mob.animation("idle", 3), "tail", "rotation", y=wave(4, 4))
        self.assertIn("period", str(e.exception))


class Penetration(unittest.TestCase):
    def test_boxes(self):
        def box(lo, hi):
            return np.array([(x, y, z) for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])],
                            dtype=float)
        self.assertAlmostEqual(animate.penetration(box((0, 0, 0), (2, 2, 2)), box((1.5, 0, 0), (3, 2, 2))), 0.5)
        self.assertAlmostEqual(animate.penetration(box((0, 0, 0), (2, 2, 2)), box((2, 0, 0), (3, 2, 2))), 0)
        self.assertLess(animate.penetration(box((0, 0, 0), (2, 2, 2)), box((3, 0, 0), (4, 2, 2))), 0)

    def test_a_plane_through_a_box(self):
        def box(lo, hi):
            return np.array([(x, y, z) for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])],
                            dtype=float)
        plane = box((-1, 0.5, 1), (3, 1.5, 1))                  # flat in z, across the box's middle
        self.assertAlmostEqual(animate.penetration(box((0, 0, 0), (2, 2, 2)), plane), 1)
        self.assertAlmostEqual(animate.penetration(box((0, 0, 0), (2, 2, 2)), box((-1, 0.5, 2), (3, 1.5, 2))), 0)
        self.assertLess(animate.penetration(box((0, 0, 0), (2, 2, 2)), box((-1, 0.5, 3), (3, 1.5, 3))), 0)


def lowest_points(model, name, part, times):
    """(y, x, z) of a part's lowest corner as the game plays the animation."""
    bb = model.read()
    anim = next(a for a in bb.animations if a.name.endswith("." + name))
    out = []
    for t in times:
        pts = np.concatenate([q.points for q in geometry.posed_quads(bb, geometry.pose_offsets(anim, t))
                              if q.cube.name == part])
        low = pts[np.argmin(pts[:, 1])]
        out.append((low[1], low[0], low[2]))
    return np.array(out)


class BodyOverFeet(unittest.TestCase):
    """A body that turns about a point, legs planted under it, a part scaled without its children."""

    def test_turn_about_a_point_keeps_it_all_the_way(self):
        mob = critter()
        hips = (2, 6, 0)                                        # the right leg's pivot
        up = Pose(body=rot(40, 0, 10, about=hips), leg_right=rot(-40))
        Timeline(mob.animation("rise", 1, "once")).at(0, REST).at(1, up, ease="in_out").write()
        bb = mob.read()
        anim = next(a for a in bb.animations if a.name.endswith(".rise"))
        for t in np.linspace(0, 1, 11):
            m = {c.name: x for c, x in geometry.cube_matrices(bb, geometry.pose_offsets(anim, t))}
            with self.subTest(t=t):
                np.testing.assert_allclose((m["torso"] @ np.append(hips, 1))[:3], hips, atol=0.05)
        self.assertEqual(up.mirrored().move("body").about, (-2, 6, 0))
        posed = {c.name: x for c, x in geometry.cube_matrices(bb, up.offsets(bb))}
        np.testing.assert_allclose((posed["torso"] @ np.append(hips, 1))[:3], hips, atol=1e-9)
        with self.assertRaises(BuildError):
            up.offsets()

    def test_planted_feet_stay_through_the_move(self):
        mob = critter()
        lunge = Pose(body=rot(-8, 6, 4) + pos(0.5, -0.4, -1.5), leg_right=rot(10))
        t = Timeline(mob.animation("lunge", 1.2, "once"), planted=("leg_right", "leg_left"))
        t.at(0, REST).at(0.5, lunge, ease="overshoot").hold(until=0.8).at(1.2, REST).write()
        times = np.linspace(0, 1.2, 61)
        for leg in ("leg_right", "leg_left"):
            low = lowest_points(mob, "lunge", leg, times)
            with self.subTest(leg=leg):
                self.assertLess(np.abs(low[:, 0]).max(), 0.15)              # on the ground, not through it
                x0 = 1 if leg == "leg_right" else -3                         # its footprint: x0..x0+2, z -1..1
                self.assertTrue(((low[:, 1] > x0 - 0.15) & (low[:, 1] < x0 + 2.15)).all())
                self.assertTrue(((low[:, 2] > -1.15) & (low[:, 2] < 1.15)).all())

    def test_ground_keeps_the_mob_out_of_the_ground(self):
        down = Pose(body=rot(0, 0, 25) + pos(0, -5, 0), leg_right=rot(-80), leg_left=rot(-80))
        times = np.linspace(0, 2, 81)
        lows = {}
        for ground in (False, True):
            mob = critter()
            t = Timeline(mob.animation("lie", 2, "once"), ground=ground)
            t.at(0, REST).at(0.8, down, ease="in").hold(until=1.2).at(2, REST).write()
            lows[ground] = {box: lowest_points(mob, "lie", box, times)[:, 0] for box in ("torso", "leg_right", "leg_left")}
        for box in ("torso", "leg_right", "leg_left"):
            with self.subTest(box=box):
                self.assertLess(lows[False][box].min(), -1)                 # the poses alone sink it
                self.assertGreater(lows[True][box].min(), -0.15)            # the fits' tolerance
                self.assertAlmostEqual(lows[True][box][0], lows[False][box][0])   # rest stays rest
        self.assertGreater(t.lifted["mob"], 1)                              # the rolled torso's edge
        self.assertGreater(t.lifted["leg_right"], 1)

    def test_ground_moves_nothing_that_stays_above(self):
        mob = critter()
        t = Timeline(mob.animation("nod", 1, "once"), ground=True)
        fits = t.at(0, REST).at(0.5, Pose(head=rot(-20))).at(1, REST).write()
        self.assertEqual([(f.part, f.channel) for f in fits], [("head", "rotation")])
        self.assertEqual(max(t.lifted.values()), 0)

    def test_own_scale_leaves_the_children(self):
        mob = critter()
        idle = mob.animation("idle", 2)
        own_scale(idle, "body", x=1.1 + wave(0.1, 2), y=1.05)
        bb = mob.read()
        anim = next(a for a in bb.animations if a.name.endswith(".idle"))
        rest = dict((c.name, m) for c, m in geometry.cube_matrices(bb))
        posed = dict((c.name, m) for c, m in geometry.cube_matrices(bb, geometry.pose_offsets(anim, 0.5)))
        for name in ("leg_right", "skull", "tail"):
            with self.subTest(part=name):
                np.testing.assert_allclose(posed[name], rest[name], atol=0.05)     # the fits' tolerance
        self.assertGreater(posed["torso"][0, 0], 1.15)


SCRIPT = '''from brutalvanilla.animate import Pose, rot

POSES = {"up": Pose(body=rot(30), head=rot(-20)), "kneel": Pose(front_leg_right=rot(-90))}
'''


class PoseCommands(unittest.TestCase):
    def setUp(self):
        self.bear = BearCopy()
        self.addCleanup(self.bear.close)
        self.bear.write("build.py", SCRIPT)

    def run_cli(self, *args) -> str:
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            cli.main(["--root", str(self.bear.root), *args])
        return out.getvalue()

    def test_preview_writes_the_still(self):
        self.run_cli("preview", "bear", "--pose", "up")
        self.assertTrue((self.bear.folder / "preview" / "work" / "pose_up.png").exists())
        self.run_cli("preview", "bear", "--pose", "up", "--view", "left")
        self.assertTrue((self.bear.folder / "preview" / "work" / "pose_up_left.png").exists())

    def test_measure_prints_the_pose(self):
        out = self.run_cli("measure", "bear", "--pose", "up")
        self.assertIn("pose up: offsets from rest", out)
        self.assertIn("body                 rotation (30, 0, 0)", out)
        self.assertIn("hind_leg_right       lowest y 0: on the ground", out)
        out = self.run_cli("measure", "bear", "--pose", "kneel")
        self.assertIn("front_leg_right      lowest y", out)
        self.assertIn("lifted", out)

    def test_unknown_pose_named(self):
        with self.assertRaises(SystemExit) as e:
            self.run_cli("measure", "bear", "--pose", "sit")
        self.assertIn("it has: up, kneel", str(e.exception))


if __name__ == "__main__":
    unittest.main()
