import math
import unittest

import numpy as np
from helpers import ROOT  # noqa: F401  (puts tools/ on sys.path)

from brutalvanilla import gait, geometry
from brutalvanilla.animate import wave
from brutalvanilla.build import Box, Model, Part, mirror


def two_box_leg(name="leg_right", height=8):
    """A leg of an upper box and a longer paw below it, turning about the top's middle."""
    part = Part(name, pivot=(2, height, 0))
    part.add(Box(f"{name}_upper", (2, height - 2, 2)).at((1, 2, -1)))
    part.add(Box(f"{name}_paw", (2, 2, 4)).at((1, 0, -2)))
    return part


def quadruped(leg_height=8, length=16, inset=1):
    """A box body with four one-box legs (4 deep, pivot in the middle of their top) under it."""
    mob = Model("test_mob")
    body = mob.add(Part("body", pivot=(0, leg_height, 0)))
    torso = body.add(Box("torso", (8, 6, length))).at((-4, leg_height - inset, -length // 2))
    for end, name in (("front", "front_leg_right"), ("back", "hind_leg_right")):
        part = Part(name)
        box = part.add(Box(name, (2, leg_height, 4))).attach(torso, "bottom", align=["right", end], inset=inset)
        part.pivot = box.point("top")
        body.add(part)
        body.add(mirror(part))
    return mob


class Stance(unittest.TestCase):
    def test_leg_measured_from_the_model(self):
        mob = Model("m")
        mob.add(two_box_leg(height=9))
        leg = gait.leg(mob, "leg_right")
        self.assertEqual((leg.length, leg.heel, leg.toe), (9, 2, 2))
        mob.part("leg_right").rotation = (10, 0, 0)
        with self.assertRaises(gait.GaitError):
            gait.leg(mob, "leg_right")

    def test_the_planted_edge_stays_on_the_ground(self):
        """Pose the leg at the stance angle with its pivot at h(theta): the edge it stands on
        is at y = 0 and stays where it landed while the hip moves forward."""
        mob = Model("m")
        mob.add(two_box_leg())
        leg = gait.leg(mob, "leg_right")
        sole = np.array([[0, -leg.length, leg.heel], [0, -leg.length, -leg.toe]])   # back and front edge
        heel_ground = toe_ground = None
        for x in np.linspace(-3, 3, 13):              # hip x texels ahead of the flat-sole point
            theta = float(leg.stance_angle(x))
            hip = np.array([0, float(leg.hip_height(theta)), -x])   # forward is -z
            edges = (geometry.rotation(theta, 0, 0)[:3, :3] @ sole.T).T + hip
            low = edges[:, 1].min()
            self.assertAlmostEqual(low, 0, places=3, msg=f"x {x}")
            if x < 0:
                self.assertGreater(theta, 0)          # the foot is ahead: it stands on the heel
                heel_ground = edges[0, 2] if heel_ground is None else heel_ground
                self.assertAlmostEqual(edges[0, 2], heel_ground, places=3)
            if x > 0:
                toe_ground = edges[1, 2] if toe_ground is None else toe_ground
                self.assertAlmostEqual(edges[1, 2], toe_ground, places=3)

    def test_hip_height_closed_form(self):
        leg = gait.Leg("l", None, 11, 4, 3)
        for theta in (-25, -5, 0, 5, 25):
            t = math.radians(theta)
            edge = 4 if theta > 0 else 3
            self.assertAlmostEqual(float(leg.hip_height(theta)), 11 * math.cos(t) + edge * abs(math.sin(t)), 9)


class Walk(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.mob = quadruped()
        cls.anim = cls.mob.animation("walk", 1.0)
        cls.result = gait.walk(cls.mob, cls.anim, gait.WALK, stride=0.8, lift=1.5, tolerance=0.1)

    def test_keyed_result_keeps_feet_planted(self):
        for r in self.result.legs:
            with self.subTest(leg=r.name):
                self.assertLess(r.slide, 0.3)         # texels per stance
                self.assertLess(r.sink, 0.15)
                self.assertLess(r.hover, 0.1)

    def test_loops(self):
        channels = {(p, c) for p, c, _ in self.anim.keys}
        for p, c in channels:
            with self.subTest(part=p, channel=c):
                self.assertEqual(self.anim.keys[(p, c, 0)][0], self.anim.keys[(p, c, 1)][0])

    def test_phase_offsets_as_given(self):
        # Measured from the keyed walk (a foot is down while it moves backwards under the body).
        roles = gait.roles(self.mob)
        by_name = {r.name: r for r in self.result.legs}
        first = by_name[roles["hind_left"]]
        for role, (touchdown, duty) in gait.WALK.items():
            r = by_name[roles[role]]
            with self.subTest(role=role):
                gap = (r.touchdown - first.touchdown - touchdown + 0.5) % 1 - 0.5
                self.assertLess(abs(gap), 0.005)
                self.assertLess(abs(r.duty - duty), 0.005)

    def test_refuses_a_walk_that_has_keys(self):
        with self.assertRaises(gait.GaitError):
            gait.walk(self.mob, self.anim, gait.WALK, stride=0.8)


class Swing(unittest.TestCase):
    def test_swing_gives_the_stride(self):
        """The longest leg turns `swing` degrees each way between touchdown and lift-off."""
        mob = quadruped()
        anim = mob.animation("walk", 1.0)
        result = gait.walk(mob, anim, gait.WALK, swing=18)
        leg = gait.leg(mob, "hind_leg_right")
        span = result.stride * gait.BLOCK * gait.WALK["hind_right"][1]
        half = (leg.stance_angle(-span / 2) - leg.stance_angle(span / 2)) / 2
        self.assertAlmostEqual(float(half), 18, places=2)
        self.assertIn(f"the game must play {1.0 / result.stride:.3g} seconds of this animation per block walked",
                      result.lines()[0])
        self.assertEqual(result.warnings, [])
        for r in result.legs:
            self.assertLess(r.slide, 0.3)

    def test_larger_swing_longer_stride(self):
        strides = [gait.walk(m, m.animation("walk", 1.0), swing=a).stride
                   for m, a in ((quadruped(), 14), (quadruped(), 24))]
        self.assertLess(strides[0], strides[1])

    def test_one_of_swing_and_stride(self):
        for kwargs in ({}, {"swing": 18, "stride": 0.8}):
            mob = quadruped()
            with self.subTest(kwargs=kwargs), self.assertRaises(gait.GaitError):
                gait.walk(mob, mob.animation("walk", 1.0), **kwargs)

    def test_overlap_warned(self):
        mob = quadruped(length=10)                    # legs 2 texels apart along z
        result = gait.walk(mob, mob.animation("walk", 1.0), swing=25)
        self.assertTrue(any("front_leg_right and hind_leg_right overlap" in w for w in result.warnings),
                        result.warnings)
        self.assertTrue(any(line.startswith("warning: ") for line in result.lines()))

    def test_overlap_test_against_hand_geometry(self):
        """The fore leg's backmost corner at -30 degrees: its bottom back corner moves back by L sin 30."""
        mob = quadruped()
        leg = gait.leg(mob, "front_leg_right")
        z0, z1 = gait._rotated_z(leg, -30)
        pz = leg.part.pivot[2]
        self.assertAlmostEqual(z1, pz + 2 * math.cos(math.radians(30)) + 8 * math.sin(math.radians(30)), places=6)

    def test_socket_warned(self):
        mob = quadruped(inset=0)                      # the legs only touch the body, which bobs
        result = gait.walk(mob, mob.animation("walk", 1.0), swing=20)
        self.assertTrue(any("leaves its socket downward" in w for w in result.warnings), result.warnings)
        mob = quadruped(inset=1)
        result = gait.walk(mob, mob.animation("walk", 1.0), swing=20)
        self.assertFalse(any("socket" in w for w in result.warnings), result.warnings)


class Measured(unittest.TestCase):
    def test_gait_read_from_the_keys(self):
        mob = quadruped()
        gait.walk(mob, mob.animation("walk", 1.0), swing=18)
        roles = gait.roles(mob)
        found = gait.measured_gait(mob.read(), "walk", list(roles.values()))
        first = found[roles["hind_left"]][0]
        for role, (touchdown, duty) in gait.WALK.items():
            got = found[roles[role]]
            with self.subTest(role=role):
                self.assertLess(abs((got[0] - first - touchdown + 0.5) % 1 - 0.5), 0.005)
                self.assertLess(abs(got[1] - duty), 0.005)

    def test_stride_read_from_the_keys(self):
        """The feet's backward travel while down gives back the stride the walk was made for."""
        for table, stride in ((gait.WALK, 0.8), (gait.TROT, 1.1)):
            mob = quadruped()
            gait.walk(mob, mob.animation("walk", 1.0), table, stride=stride)
            with self.subTest(stride=stride):
                self.assertAlmostEqual(gait.read_stride(mob, "walk", list(gait.roles(mob).values())), stride, delta=0.003)
        mob = quadruped()
        result = gait.walk(mob, mob.animation("walk", 1.0), swing=16,
                           body=gait.body_motion(roll=2, pitch=1, heave=0.3, surge=0.3))
        self.assertAlmostEqual(gait.read_stride(mob, "walk", list(gait.roles(mob).values())), result.stride, delta=0.005)

    def test_stride_of_a_fast_run_with_a_short_duty(self):
        """The foot's slow way back while it is up is not taken for the stride."""
        gallop = {role: (touchdown, 0.2) for role, (touchdown, _) in gait.WALK.items()}
        mob = quadruped()
        result = gait.walk(mob, mob.animation("walk", 1.0), gallop, swing=42)
        read = gait.read_stride(mob, "walk", list(gait.roles(mob).values()))
        self.assertAlmostEqual(read, result.stride, delta=0.05 * result.stride)


class CustomGait(unittest.TestCase):
    def test_six_legs_in_two_tripods(self):
        mob = Model("insect")
        body = mob.add(Part("body", pivot=(0, 6, 0)))
        torso = body.add(Box("torso", (6, 3, 12))).at((-3, 5, -6))
        legs = {}
        for i, z in enumerate((-5, -1, 3)):
            part = Part(f"leg{i}_right")
            box = part.add(Box(f"leg{i}_right", (2, 6, 2))).attach(torso, "bottom", align=["right"], inset=1,
                                                                   offset={"back": z + 1})
            part.pivot = box.point("top")
            body.add(part)
            body.add(mirror(part))
            legs[f"r{i}"], legs[f"l{i}"] = f"leg{i}_right", f"leg{i}_left"
        tripod = {"l0": (0, 0.55), "r1": (0, 0.55), "l2": (0, 0.55),
                  "r0": (0.5, 0.55), "l1": (0.5, 0.55), "r2": (0.5, 0.55)}
        anim = mob.animation("walk", 0.6)
        result = gait.walk(mob, anim, tripod, stride=0.5, legs=legs, lift=1, tolerance=0.1)
        self.assertEqual(len(result.legs), 6)
        for r in result.legs:
            with self.subTest(leg=r.name):
                self.assertLess(r.slide, 0.3)
                self.assertLess(r.sink, 0.15)

    def test_missing_leg_named(self):
        mob = quadruped()
        with self.assertRaises(gait.GaitError) as e:
            gait.walk(mob, mob.animation("walk", 1.0), {"left": (0, 0.6), "right": (0.5, 0.6)}, stride=0.8)
        self.assertIn("left", str(e.exception))


class Helpers(unittest.TestCase):
    def test_roles_from_names(self):
        self.assertEqual(gait.roles(quadruped()), {
            "fore_right": "front_leg_right", "fore_left": "front_leg_left",
            "hind_right": "hind_leg_right", "hind_left": "hind_leg_left"})

    def test_follow_is_late_and_smaller(self):
        mob = quadruped()
        anim = mob.animation("walk", 1.0)
        for t, v in ((0, 0), (0.25, 10), (0.5, 0), (0.75, -10), (1, 0)):
            anim.key("hind_leg_right", "rotation", t, (v, 0, 0))
        gait.follow(anim, "body", "hind_leg_right", lag=0.25, scale=(0, 0.5, 0), source_axis="x")
        self.assertEqual(anim.keys[("body", "rotation", 0.5)][0], (0, 5, 0))
        self.assertEqual(anim.keys[("body", "rotation", 0)][0], (0, -5, 0))
        self.assertEqual(anim.keys[("body", "rotation", 0)][0], anim.keys[("body", "rotation", 1)][0])



def keys_of(anim):
    return {k: v for k, v in anim.keys.items()}


def root_legs(leg_height=10):
    """quadruped() with the legs hanging from the model's root instead of the body."""
    mob = quadruped(leg_height)
    body = mob.part("body")
    for part in [c for c in body.children if isinstance(c, Part)]:
        body.children.remove(part)
        part.parent = None
        mob.add(part)
    return mob


MOVING = dict(roll=2, pitch=1.5, surge=0.5, heave=0.4)


class BodyMotion(unittest.TestCase):
    def test_still_body_gives_the_same_keys(self):
        walks = []
        for body in (None, gait.body_motion(), gait.body_motion(roll=0, pitch=0.0, sway=0)):
            mob = quadruped()
            anim = mob.animation("walk", 1.0)
            gait.walk(mob, anim, gait.WALK, swing=16, body=body)
            walks.append(keys_of(anim))
        self.assertEqual(walks[0], walks[1])
        self.assertEqual(walks[0], walks[2])

    def test_feet_stay_planted_under_a_moving_body(self):
        """Legs hanging from the body and from the root: the independent check from the keys."""
        for make in (quadruped, root_legs):
            mob = make(leg_height=10)
            anim = mob.animation("walk", 1.0)
            result = gait.walk(mob, anim, gait.WALK, swing=16, body=gait.body_motion(**MOVING))
            self.assertIn(("body", "rotation", 0), anim.keys)
            found = gait.contacts(mob.read(), "walk", {r.name: gait.WALK[k] for k, r in
                                                       zip(gait.WALK, result.legs)}, result.stride)
            for r in result.legs:
                with self.subTest(layout=make.__name__, leg=r.name):
                    self.assertLess(found[r.name].slide, 0.15)
                    self.assertLess(found[r.name].sink, 0.15)
                    self.assertLess(found[r.name].hover, 0.1)
                    self.assertGreater(r.compensation[0], 1)          # the leg turns against the body's pitch
            self.assertTrue(any(line.startswith("compensation") for line in result.lines()))

    def test_a_carried_body_motion_slides_the_feet(self):
        """The same motion keyed on the body after a plain walk moves the feet: what the solve removes."""
        mob = quadruped(leg_height=10)
        anim = mob.animation("walk", 1.0)
        result = gait.walk(mob, anim, gait.WALK, swing=16)
        for t in np.linspace(0, 1, 9):
            anim.key("body", "rotation", round(float(t), 4), (1.5 * math.sin(4 * math.pi * t), 0, 0))
        found = gait.contacts(mob, "walk", {r.name: gait.WALK[k] for k, r in zip(gait.WALK, result.legs)},
                              result.stride)
        self.assertGreater(max(r.slide for r in found.values()), 0.3)

    def test_large_motion_warned(self):
        mob = quadruped(leg_height=10)
        result = gait.walk(mob, mob.animation("walk", 1.0), swing=16, body=gait.body_motion(roll=8, heave=1.5))
        self.assertTrue(any("leans or twists" in w for w in result.warnings), result.warnings)
        self.assertTrue(any("travels up to" in w or "leaves its socket" in w for w in result.warnings))

    def test_default_phases_from_the_footfalls(self):
        phase = np.linspace(0, 1, gait.SAMPLES + 1)
        legs = gait.roles(quadruped())
        c = gait.body_curves(gait.body_motion(roll=1, heave=1, pitch=1, surge=1, sway=1, yaw=1), gait.WALK, legs,
                             phase, 1.0)
        # WALK: both right feet down around 0.95 (right fore down 0.75..1.4, right hind 0.5..1.15)
        self.assertAlmostEqual(phase[np.argmax(c["roll"])], 0.95, delta=0.06)
        self.assertTrue(np.allclose(c["roll"], c["sway"]))
        # fore footfalls at 0.25 and 0.75: lowest and nose lowest just after them, twice per cycle
        lowest = phase[np.argmin(c["heave"][:gait.SAMPLES // 2])]
        self.assertAlmostEqual(lowest, 0.25 + gait.LOAD_DELAY, delta=0.01)
        self.assertTrue(np.allclose(c["pitch"], c["heave"]))
        self.assertAlmostEqual(phase[np.argmax(c["surge"][:gait.SAMPLES // 2])], lowest + 0.125, delta=0.01)
        self.assertAlmostEqual(float(np.abs(c["yaw"]).max()), 1, places=3)

    def test_functions_of_time(self):
        mob = quadruped(leg_height=10)
        anim = mob.animation("walk", 1.0)
        result = gait.walk(mob, anim, swing=16, body=gait.body_motion(roll=wave(2, 1.0, 0.1), heave=lambda t: 0.0))
        self.assertAlmostEqual(result.body["roll"][1], 2, places=2)
        for r in result.legs:
            self.assertLess(r.slide, 0.15)
        mob = quadruped()
        with self.assertRaises(gait.GaitError):
            gait.walk(mob, mob.animation("walk", 1.0), swing=16, body=gait.body_motion(roll=wave(2, 0.7)))

    def test_follow_composes(self):
        mob = quadruped(leg_height=10)
        anim = mob.animation("walk", 1.0)
        gait.walk(mob, anim, swing=16, body=gait.body_motion(roll=2))
        mob.part("body").add(Part("tail", pivot=(0, 10, 8)))
        gait.follow(anim, "tail", "body", lag=0.1, scale=(0, 0, 0.5))
        body = sorted((t, v) for (p, c, t), (v, _) in anim.keys.items() if p == "body" and c == "rotation")
        tail = dict((t, v) for (p, c, t), (v, _) in anim.keys.items() if p == "tail" and c == "rotation")
        t0, v0 = body[3]
        self.assertAlmostEqual(tail[round((t0 + 0.1) % 1, 4)][2], v0[2] * 0.5, delta=0.05)


class Stand(unittest.TestCase):
    def test_sole_stays_on_its_spot(self):
        """A leg under a parent turned and moved: its lowest corner is on the ground in its footprint."""
        mob = quadruped(leg_height=10)
        leg = gait.leg(mob, "front_leg_right")
        sole = np.array([[x, 0, z] for x in leg.side for z in (leg.part.pivot[2] - leg.toe,
                                                                 leg.part.pivot[2] + leg.heel)])
        for rot_, pos_ in (((3, 0, 0), (0, 0.3, 0)), ((0, 2, 3), (0.3, -0.2, 0.5)), ((-2, -2, -2), (0, 0, -0.4))):
            parent = gait.local(mob.part("body"), (np.array(rot_, float), np.array(pos_, float)))
            target = (parent @ np.append(leg.part.pivot, 1))[:3]
            _, r, p = gait.stand(leg, parent, target)
            m = parent @ gait.local(leg.part, (r, p))
            corners = np.array([(m @ np.append(c, 1))[:3] for b in leg.part.boxes()
                                for c in [(x, y, z) for x in (b.from_[0], b.to[0]) for y in (b.from_[1], b.to[1])
                                          for z in (b.from_[2], b.to[2])]])
            low = corners[np.argmin(corners[:, 1])]
            with self.subTest(rot=rot_, pos=pos_):
                self.assertAlmostEqual(low[1], 0, places=5)
                self.assertGreaterEqual(low[0], sole[:, 0].min() - 1e-6)
                self.assertLessEqual(low[0], sole[:, 0].max() + 1e-6)
                self.assertGreaterEqual(low[2], sole[:, 2].min() - 1e-6)
                self.assertLessEqual(low[2], sole[:, 2].max() + 1e-6)
                pivot = (m @ np.append(leg.part.pivot, 1))[:3]
                self.assertAlmostEqual(pivot[0], target[0], places=5)
                self.assertAlmostEqual(pivot[2], target[2], places=5)

    def test_many_legs_at_once(self):
        """Solving a stack of legs gives each the very numbers it gets alone, however many steps the others take."""
        mob = quadruped(leg_height=10)
        leg = gait.leg(mob, "front_leg_right")
        rng = np.random.default_rng(2)
        parents = gait.local(mob.part("body"), (rng.uniform(-4, 4, (50, 3)), rng.uniform(-0.5, 0.5, (50, 3))))
        parents[0] = np.eye(4)
        targets = gait._point(parents, leg.part.pivot)
        ground, guesses = rng.uniform(-2, 2, 50), rng.uniform(-9, 9, (50, 2))
        ground[0], guesses[0] = 0, 0
        tilts = gait._tilts(leg, targets, ground, guesses)
        turns, moves = gait._standing(leg, parents, tilts, ground)
        for i in range(50):
            alone = gait.stand(leg, parents[i], targets[i], ground[i], guesses[i])
            self.assertEqual([v.tobytes() for v in alone], [v[i].tobytes() for v in (tilts, turns, moves)])


if __name__ == "__main__":
    unittest.main()
