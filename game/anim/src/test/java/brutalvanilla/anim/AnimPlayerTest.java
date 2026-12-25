package brutalvanilla.anim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The animation player ({@link AnimPlayer}) and the action timing ({@link ActionState}), driven frame by frame with
 * made-up times and no window: slots, claims, ramps, anchors, gait bands, blocked gaits, the ways out, what the client
 * sees when, death and the bake check. They use a made-up rig with clips the bison does not have; the bison's own
 * play data is checked in the lab.
 */
final class AnimPlayerTest {
	private static final float FRAME = 1.0F / 60.0F;
	private static final float EPS = 0.01F;
	private static final float MS_TOLERANCE = 2.0F;

	private static final Clip WALK = Clip.gait("walk", 1.0F, 0.667F, List.of("body", "leg", "head", "tail"),
			List.of("body", "leg"));
	private static final Clip TROT = Clip.gait("trot", 0.6F, 1.2F, List.of("body", "leg"), List.of("body", "leg"));
	private static final Clip RUN = Clip.gait("run", 0.5F, 2.5F, List.of("body", "leg"), List.of("body", "leg"));
	private static final Set<String> GAITS = Set.of("walk", "trot", "run");
	/** Keys the leg without claiming it; claims the head; allows every gait. */
	private static final Clip GRAZE = Clip.action("graze", 6.0F, List.of("head", "ear", "leg"), List.of("head"))
			.withLoop(1.6F, 4.0F).withGaits(GAITS);
	/** Allows no gait. */
	private static final Clip WARN = Clip.action("warn", 2.5F, List.of("head", "leg", "tail"),
			List.of("tail", "ear", "leg")).withLoop(0.75F, 1.15F);
	private static final Clip ATTACK = Clip.action("attack", 1.5F, List.of("head", "body"), List.of("head"))
			.withGaits(GAITS);
	/** Lies down: a hurry stretch with a least, as the bison's sleep; allows no gait. */
	private static final Clip LIE = Clip.action("lie", 18.0F, List.of("body", "leg", "head"), List.of("body", "leg"))
			.withLoop(4.0F, 10.0F).withHurry(12.8F, 16.6F, 1.2F);
	/** Two more actions, claiming nothing, for the eviction check. */
	private static final Clip NOD = Clip.action("nod", 2.0F, List.of("head"), List.of()).withGaits(GAITS);
	private static final Clip STAMP = Clip.action("stamp", 2.0F, List.of("leg"), List.of()).withGaits(GAITS);
	private static final Clip BREATHE = Clip.ambient("breathe", 4.0F, List.of("body", "head"), "body");
	private static final Clip SWAY = Clip.ambient("sway", 6.0F, List.of("head", "tail"), "head");
	/** Gestures this often make the gesture checks short. */
	private static final Clip EAR_FLICK = Clip.gesture("ear_flick", 0.4F, List.of("ear"), "ear", 0.5F, 1.0F);
	private static final Clip TAIL_SWISH = Clip.gesture("tail_swish", 1.4F, List.of("tail"), "tail", 0.5F, 1.0F);
	private static final Clip TAIL_FLICK = Clip.gesture("tail_flick", 0.5F, List.of("tail"), "tail", 0.5F, 1.0F);
	/** No {@code every}: it plays only when asked. */
	private static final Clip CALL = Clip.gesture("call", 0.5F, List.of("head"), "head", Float.NaN, Float.NaN);
	private static final AnimRig RIG = AnimRig.of(List.of(WALK, TROT, RUN, GRAZE, WARN, ATTACK, LIE, NOD, STAMP,
			BREATHE, SWAY, EAR_FLICK, TAIL_SWISH, TAIL_FLICK,
			CALL));
	private static final int LEG = RIG.part("leg");
	private static final int HEAD = RIG.part("head");
	private static final int TAIL = RIG.part("tail");
	private static final int BODY = RIG.part("body");
	private static final long EAR_LOCK = RIG.mask(Set.of("ear"));

	// --- Actions: held, late viewer, release, cut ------------------------------------------------------------

	@Test
	void heldActionStaysInItsLoopSection() {
		Driver driver = new Driver(1);
		for (double now = 0; now <= 20.0; now += FRAME) {
			driver.update(now, held(GRAZE, 0));
			long ms = driver.millis(GRAZE);
			assertTrue(driver.weight(GRAZE, HEAD) == 1.0F, "graze not at full weight at " + now);
			if (now >= GRAZE.loopStart()) {
				assertTrue(ms >= GRAZE.loopStart() * 1000 - MS_TOLERANCE && ms <= GRAZE.loopEnd() * 1000,
						"held graze left its loop section at " + now + " s: clip time " + ms + " ms");
			} else {
				assertTrue(Math.abs(ms - now * 1000) <= MS_TOLERANCE,
						"graze way in not played straight at " + now + " s: " + ms + " ms");
			}
		}
	}

	@Test
	void viewerJoiningMidActionLandsInTheLoopSection() {
		Driver driver = new Driver(1);
		driver.update(12.0, held(GRAZE, 0));
		long ms = driver.millis(GRAZE);
		assertTrue(ms >= GRAZE.loopStart() * 1000 - MS_TOLERANCE && ms <= GRAZE.loopEnd() * 1000,
				"joining 12 s into a held graze shows clip time " + ms + " ms, outside the loop section");
	}

	@Test
	void releasePlaysOnToTheClipsEndAndStops() {
		Driver driver = new Driver(1);
		double release = 10.0;
		for (double now = 0; now < release; now += FRAME) {
			driver.update(now, held(GRAZE, 0));
		}
		float atRelease = GRAZE.heldTime((float) release);
		ActionState released = new ActionState(GRAZE, 0, release, Double.NaN, 0, Double.NaN);
		double end = released.endsAt();
		assertTrue(Math.abs(end - (release + GRAZE.length() - atRelease)) < 1.0E-4, "server end " + end);
		long last = -1;
		for (double now = release; now < end + 1.0; now += FRAME) {
			driver.update(now, released);
			long ms = driver.millis(GRAZE);
			if (now < end - 0.01) {
				long expected = Math.round((atRelease + now - release) * 1000);
				assertTrue(Math.abs(ms - expected) <= MS_TOLERANCE,
						"released graze at " + now + " s: " + ms + " ms, expected " + expected);
				assertTrue(ms > last, "released graze went back at " + now + " s");
				last = ms;
			} else if (now > end + 0.01) {
				assertTrue(ms == -1, "graze still sampled " + (now - end) + " s after its end");
			}
		}
		assertTrue(last > (GRAZE.length() - 0.05F) * 1000, "release stopped before the end: " + last + " ms");
	}

	@Test
	void cutFadesToZeroIn200msWhereItStands() {
		Driver driver = new Driver(1);
		double cut = 5.0;
		for (double now = 0; now < cut; now += FRAME) {
			driver.update(now, held(GRAZE, 0));
		}
		long cutMs = Math.round(GRAZE.heldTime((float) cut) * 1000);
		driver.update(cut, held(ATTACK, cut));
		assertTrue(driver.weight(GRAZE, HEAD) == 1.0F, "fade did not start at weight 1");
		assertTrue(driver.millis(ATTACK) == 0, "new action did not start from 0");
		driver.update(cut + AnimPlayer.CUT_FADE / 2, held(ATTACK, cut));
		float half = driver.weight(GRAZE, RIG.part("ear"));
		assertTrue(Math.abs(half - 0.5F) < EPS, "weight halfway through the fade is " + half);
		assertTrue(Math.abs(driver.millis(GRAZE) - cutMs) <= MS_TOLERANCE,
				"the cut clip moved on while fading: " + driver.millis(GRAZE) + " ms, cut at " + cutMs);
		driver.update(cut + AnimPlayer.CUT_FADE + 0.001, held(ATTACK, cut));
		assertTrue(driver.frame.weightOf(index(GRAZE)) == 0.0F, "cut clip still there after 0.2 s");

		// A cut to no action fades the same way, and so does an action still leaving when the cut comes.
		Driver alone = new Driver(1);
		alone.update(1.0, held(GRAZE, 0));
		alone.update(2.0, ActionState.NONE);
		alone.update(2.0 + AnimPlayer.CUT_FADE + 0.001, ActionState.NONE);
		assertTrue(alone.frame.weightOf(index(GRAZE)) == 0.0F, "cut to nothing still there after 0.2 s");
		Driver leaving = new Driver(1);
		ActionState released = new ActionState(GRAZE, 0, 2.0, Double.NaN, 0, Double.NaN);
		leaving.update(2.0, released);
		leaving.update(2.5, held(ATTACK, 2.5));
		assertTrue(leaving.weight(GRAZE, RIG.part("ear")) == 1.0F, "a released action did not leave");
		ActionState cutAll = new ActionState(null, 0, Double.NaN, Double.NaN, 0, 3.0);
		leaving.update(3.0, cutAll);
		leaving.update(3.0 + AnimPlayer.CUT_FADE + 0.001, cutAll);
		assertTrue(leaving.frame.weightOf(index(GRAZE)) == 0.0F, "a leaving action outlived the cut");
	}

	// --- Claims -------------------------------------------------------------------------------------------------

	@Test
	void gaitClaimingLegsSilencesAnActionsLegKeysByItsWeight() {
		Driver driver = new Driver(1);
		float halfMoving = 0.5F * AnimPlayer.MOVING_FULL * WALK.naturalSpeed();
		driver.speed = halfMoving;
		driver.update(10.0, held(GRAZE, 0));
		assertTrue(Math.abs(driver.weight(WALK, LEG) - 0.5F) < EPS, "walk at " + driver.weight(WALK, LEG));
		assertTrue(Math.abs(driver.weight(GRAZE, LEG) - 0.5F) < EPS,
				"graze's leg keys at " + driver.weight(GRAZE, LEG) + " under a walk at weight 0.5");
		assertTrue(driver.weight(WALK, HEAD) == 0.0F, "the walk's head keys under graze's head claim");
		driver.speed = WALK.naturalSpeed();
		driver.update(10.5, held(GRAZE, 0));
		assertTrue(driver.weight(GRAZE, LEG) == 0.0F, "graze's leg keys under a full walk");
		assertTrue(driver.weight(GRAZE, HEAD) == 1.0F, "graze lost its own claim under the walk");
	}

	@Test
	void actionClaimSilencesGestureCarrierKeysAndFree() {
		Driver driver = new Driver(1);
		double hold = 30.0;
		driver.speed = WALK.naturalSpeed();
		for (double now = 0; now < hold; now += FRAME) {
			driver.update(now, held(WARN, 0));
			assertTrue(driver.frame.weightOf(index(TAIL_SWISH)) == 0.0F,
					"tail swish played at " + now + " s while warn claims the tail");
			if (now > AnimPlayer.CLAIM_RAMP) {
				assertTrue(driver.weight(WALK, TAIL) == 0.0F, "the walk's tail keys under warn's claim");
				assertTrue(driver.player.free("tail") == 0.0F, "free(tail) is " + driver.player.free("tail"));
				assertTrue(driver.weight(WARN, TAIL) == 1.0F, "warn's own tail keys at " + now);
			}
		}
		// Cut: once the fade is over, the next roll (at most 1 s) lets the swish play.
		driver.speed = 0;
		double swish = Double.NaN;
		for (double now = hold; now < hold + 2.0 && Double.isNaN(swish); now += FRAME) {
			driver.update(now, ActionState.NONE);
			if (driver.frame.weightOf(index(TAIL_SWISH)) > 0) {
				swish = now;
			}
		}
		assertFalse(Double.isNaN(swish), "no tail swish within 2 s after the claim ended");

		// A claim arriving mid-gesture fades the gesture out over 0.1 s.
		double start = swish + 0.3;
		for (double now = swish; now < start; now += FRAME) {
			driver.update(now, ActionState.NONE);
		}
		driver.update(start, held(WARN, start));
		driver.update(start + FRAME, held(WARN, start));
		assertTrue(driver.frame.weightOf(index(TAIL_SWISH)) > 0.0F, "the swish stopped before its fade");
		driver.update(start + FRAME + AnimPlayer.GESTURE_FADE / 2, held(WARN, start));
		float half = driver.frame.weightOf(index(TAIL_SWISH));
		assertTrue(half > 0.0F && half <= 0.5F + EPS, "gesture weight halfway through its fade is " + half);
		driver.update(start + FRAME + AnimPlayer.GESTURE_FADE + 0.001, held(WARN, start));
		assertTrue(driver.frame.weightOf(index(TAIL_SWISH)) == 0.0F,
				"gesture still there 0.1 s after warn's claim arrived");
	}

	@Test
	void gestureClaimBlocksASecondAdderButNotAnUnclaimedAdd() {
		Driver driver = new Driver(7);
		int swishes = 0;
		boolean swishing = false;
		for (double now = 0; now < 30.0; now += FRAME) {
			driver.update(now, ActionState.NONE);
			float swish = driver.weight(TAIL_SWISH, TAIL);
			float flick = driver.weight(TAIL_FLICK, TAIL);
			assertFalse(swish > 0 && flick > 0, "two gestures on the tail at " + now + " s");
			if (swish > 0) {
				assertTrue(driver.weight(SWAY, TAIL) == 1.0F, "sway's tail keys silenced by the swish");
				swishes += swishing ? 0 : 1;
			}
			swishing = swish > 0;
		}
		assertTrue(swishes >= 3, "only " + swishes + " tail swishes in 30 s");
	}

	@Test
	void gestureWithoutEveryPlaysOnlyWhenAskedAndEndsAfterItsLength() {
		Driver driver = new Driver(1);
		for (double now = 0; now < 30.0; now += FRAME) {
			driver.update(now, ActionState.NONE);
			assertTrue(driver.frame.weightOf(index(CALL)) == 0.0F, "it started on its own at " + now + " s");
		}
		ActionState warn = held(WARN, 0);
		driver.speed = WALK.naturalSpeed();
		driver.player.gesture(CALL, 30.0);
		driver.update(30.1, warn);
		assertTrue(driver.weight(CALL, HEAD) > 0.0F, "not played over an action and a gait that leave the head free");
		assertTrue(Math.abs(driver.millis(CALL) - 100) <= MS_TOLERANCE, "not timed from when it was asked for");
		driver.update(30.501, warn);
		assertTrue(driver.frame.weightOf(index(CALL)) == 0.0F, "still there after its length");
		driver.player.gesture(CALL, 30.0);
		driver.update(30.6, warn);
		assertTrue(driver.frame.weightOf(index(CALL)) == 0.0F, "the same request played twice");
		driver.player.gesture(CALL, 30.0 - CALL.length());
		driver.update(30.7, warn);
		assertTrue(driver.frame.weightOf(index(CALL)) == 0.0F, "a request seen after its end played");
	}

	@Test
	void askedGestureDoesNotStartOnClaimedParts() {
		Driver driver = new Driver(1);
		driver.update(10.0, held(GRAZE, 0));
		driver.player.gesture(CALL, 10.0);
		driver.update(10.1, held(GRAZE, 0));
		assertTrue(driver.frame.weightOf(index(CALL)) == 0.0F, "played on graze's head");
		driver.update(10.2, ActionState.NONE);
		driver.update(10.2 + AnimPlayer.CUT_FADE + 0.001, ActionState.NONE);
		assertTrue(driver.frame.weightOf(index(CALL)) == 0.0F, "a dropped request played later");
	}

	@Test
	void claimRampsInAndOutOver150ms() {
		Driver driver = new Driver(1);
		ActionState attack = new ActionState(ATTACK, 1.0, 1.0, Double.NaN, 0, Double.NaN);
		float ramp = AnimPlayer.CLAIM_RAMP;
		double[] at = {1.0, 1.0 + ramp / 2, 1.0 + ramp, 1.75, 2.5 - ramp, 2.5 - ramp / 2, 2.5 - 0.001};
		float[] claim = {0.0F, 0.5F, 1.0F, 1.0F, 1.0F, 0.5F, 0.0F};
		for (int i = 0; i < at.length; i++) {
			driver.update(at[i], attack);
			float got = 1.0F - driver.player.free("head");
			assertTrue(Math.abs(got - claim[i]) < EPS, "claim at " + (at[i] - 1.0) + " s is " + got);
		}
		driver.update(2.6, attack);
		assertTrue(driver.player.free("head") == 1.0F, "claim left after the attack's end");
	}

	@Test
	void anchoredAmbientIsQuietUnderAGait() {
		Driver driver = new Driver(1);
		driver.speed = WALK.naturalSpeed();
		driver.update(1.0, ActionState.NONE);
		for (int p : new int[] {BODY, HEAD}) {
			assertTrue(driver.weight(BREATHE, p) == 0.0F, "breathe on " + RIG.parts().get(p) + " under a walk");
		}
		assertTrue(driver.weight(SWAY, HEAD) == 1.0F, "sway (anchor head) silenced by the walk");
		driver.speed = 0;
		driver.update(2.0, ActionState.NONE);
		assertTrue(driver.weight(BREATHE, BODY) == 1.0F && driver.weight(BREATHE, HEAD) == 1.0F,
				"breathe not back when standing");
	}

	// --- Carrier ------------------------------------------------------------------------------------------------

	@Test
	void gaitBandsHysteresisCrossfadeAndDistanceClocks() {
		float[] speeds = {0.5F, 1.6F, 4.0F};
		Clip[] gaits = {WALK, TROT, RUN};
		for (int i = 0; i < speeds.length; i++) {
			Driver fresh = new Driver(1);
			fresh.speed = speeds[i];
			fresh.update(0, ActionState.NONE);
			assertTrue(fresh.weight(gaits[i], LEG) == 1.0F, speeds[i] + " b/s is not " + gaits[i].name());
		}

		// No flip-flop between 1.1 and 1.25 b/s around the walk/trot boundary of 1.155 b/s.
		Driver driver = new Driver(1);
		double now = 0;
		for (int i = 0; i < 200; i++, now += FRAME) {
			driver.speed = i % 2 == 0 ? 1.1F : 1.25F;
			driver.update(now, ActionState.NONE);
			assertTrue(driver.weight(WALK, LEG) == 1.0F, "walk left at " + driver.speed + " b/s");
		}
		driver.speed = 1.3F;
		double shift = now;
		for (; now < shift + AnimPlayer.GAIT_FADE + 0.05; now += FRAME) {
			driver.update(now, ActionState.NONE);
			float walk = driver.weight(WALK, LEG);
			float trot = driver.weight(TROT, LEG);
			assertTrue(Math.abs(walk + trot - 1.0F) < EPS, "gait weights sum to " + (walk + trot));
			// The weights move from the frame the trot is chosen on.
			float expected = Math.min(1.0F, (float) (now - shift + FRAME) / AnimPlayer.GAIT_FADE);
			assertTrue(Math.abs(trot - expected) < EPS, "trot at " + trot + ", expected " + expected);
			if (walk > 0 && trot > 0) {
				assertOnePhase(driver);
			}
		}
		assertTrue(driver.weight(TROT, LEG) == 1.0F, "trot not alone after the crossfade");
		driver.speed = 1.1F;
		driver.update(now += FRAME, ActionState.NONE);
		assertTrue(driver.weight(TROT, LEG) == 1.0F, "trot shifted down above 1.155 / 1.1 b/s");
		driver.speed = 1.0F;
		driver.update(now + FRAME, ActionState.NONE);
		driver.update(now + FRAME + AnimPlayer.GAIT_FADE + 0.001, ActionState.NONE);
		assertTrue(driver.weight(WALK, LEG) == 1.0F, "no walk below 1.05 b/s");
	}

	/** At rest it stays in the held gait's pose, its clock with it, and stands up once it is let go. */
	@Test
	void aHeldGaitKeepsItsPoseAtRest() {
		Clip creep = Clip.gait("creep", 1, Float.NaN, List.of("body"), List.of("body"));
		AnimRig rig = AnimRig.of(List.of(creep, WALK)).forGaits(Map.of("creep", 0.2F, "walk", 1.0F));
		int creeps = rig.indexOf(creep);
		AnimFrame frame = new AnimFrame(8);
		var player = new AnimPlayer(rig, 1);
		player.holdGait(creep);
		player.update(0, true, ActionState.NONE, 0, 0.2F, 0, frame);
		player.update(0.4, true, ActionState.NONE, 0.08, 0.2F, 0, frame);
		assertTrue(frame.millisOf(creeps) == 400, "creeping: " + frame.millisOf(creeps));
		for (int i = 1; i <= 20; i++) {
			player.update(0.4 + 0.37 * i, true, ActionState.NONE, 0.08, 0, 0, frame);
			assertTrue(frame.weightOf(creeps) == 1 && Math.abs(frame.millisOf(creeps) - 400) <= 1,
					"frozen: " + frame.weightOf(creeps) + " at " + frame.millisOf(creeps));
		}
		player.holdGait(null);
		player.update(8 + AnimPlayer.GAIT_FADE, true, ActionState.NONE, 0.08, 0, 0, frame);
		assertTrue(frame.weightOf(creeps) == 0, "stands up: " + frame.weightOf(creeps));
	}

	/** While two gaits crossfade they play at one phase: the same share of their lengths. */
	private static void assertOnePhase(Driver driver) {
		double walk = driver.millis(WALK) / (WALK.length() * 1000.0);
		double trot = driver.millis(TROT) / (TROT.length() * 1000.0);
		double diff = Math.abs(walk - trot);
		assertTrue(diff <= 0.005 || diff >= 0.995, "walk at phase " + walk + ", trot at " + trot);
	}

	@Test
	void timedGaitUsesSecondsAndOnlyItsOwnMode() {
		Clip swim = Clip.gait("swim", 1, Float.NaN, List.of("body"), List.of("body"));
		AnimRig rig = AnimRig.of(List.of(WALK, swim));
		AnimRig water = rig.forGaits(Map.of("swim", 3.0F));
		assertTrue(water.gaitFor(0.5F) == swim);
		assertTrue(rig.forGaits(Map.of("walk", 1.0F)).gaitFor(3) == WALK);
		AnimFrame frame = new AnimFrame(8);
		AnimPlayer player = new AnimPlayer(water, 1);
		player.update(0, true, ActionState.NONE, 0, 3, 0, frame);
		player.update(1.25, true, ActionState.NONE, 12, 3, 0, frame);
		assertTrue(frame.millisOf(water.indexOf(swim)) == 250);
	}

	/** From the bank into the water the swim takes over from the walk by a fade, at the same speed, and back. */
	@Test
	void anotherWayOfMovingFadesIn() {
		Clip swim = Clip.gait("swim", 1, Float.NaN, List.of("body"), List.of("body"));
		AnimRig rig = AnimRig.of(List.of(WALK, swim));
		AnimRig land = rig.forGaits(Map.of("walk", 1.0F));
		AnimRig water = rig.forGaits(Map.of("swim", 3.0F));
		int walks = rig.indexOf(WALK);
		int swims = rig.indexOf(swim);
		AnimFrame frame = new AnimFrame(8);
		AnimPlayer player = new AnimPlayer(land, 1);
		player.update(0, true, ActionState.NONE, 0, 3, 0, frame);
		assertTrue(frame.weightOf(walks) == 1 && frame.weightOf(swims) == 0);
		player.moveBy(water, false);
		player.update(AnimPlayer.GAIT_FADE / 2, true, ActionState.NONE, 0.4, 3, 0, frame);
		assertTrue(Math.abs(frame.weightOf(walks) - 0.5F) < EPS && Math.abs(frame.weightOf(swims) - 0.5F) < EPS,
				"half way: walk " + frame.weightOf(walks) + ", swim " + frame.weightOf(swims));
		player.update(AnimPlayer.GAIT_FADE + 0.01, true, ActionState.NONE, 0.8, 3, 0, frame);
		assertTrue(frame.weightOf(walks) == 0 && frame.weightOf(swims) == 1);
		player.moveBy(land, false);
		player.update(1, true, ActionState.NONE, 3, 3, 0, frame);
		assertTrue(frame.weightOf(walks) == 1 && frame.weightOf(swims) == 0);
		assertThrows(IllegalArgumentException.class, () -> player.moveBy(AnimRig.of(List.of(WALK)), false));
	}

	/** Afloat the legs stay in the swim at rest and under an action that blocks it, but not under one that claims them. */
	@Test
	void limbsSwimOnWhileAfloat() {
		Clip swim = Clip.gait("swim", 1, Float.NaN, List.of("body", "leg_left"), List.of("body", "leg_left"));
		Clip bite = Clip.action("bite", 2, List.of("body", "leg_left"), List.of("body"));
		Clip roll = Clip.action("roll", 2, List.of("body", "leg_left"), List.of("body", "leg_left"));
		AnimRig rig = AnimRig.of(List.of(swim, bite, roll));
		int swims = rig.indexOf(swim);
		int leg = rig.part("leg_left");
		int body = rig.part("body");
		AnimFrame frame = new AnimFrame(8);
		for (ActionState action : List.of(ActionState.NONE, held(bite, 0))) {
			AnimPlayer player = new AnimPlayer(rig, 1);
			player.moveBy(rig, true);
			player.update(1, true, action, 0, 0, 0, frame);
			assertTrue(frame.weight(swims, leg) == 1 && frame.weight(swims, body) == 0, "afloat, in " + action);
			assertTrue(frame.free(leg) == 1, "the limb takes the leg from others in " + action);
			player.moveBy(rig, false);
			player.update(1 + AnimPlayer.GAIT_FADE / 2, true, action, 0, 0, 0, frame);
			assertTrue(Math.abs(frame.weight(swims, leg) - 0.5F) < EPS, "touching ground, in " + action);
			player.update(1.01 + AnimPlayer.GAIT_FADE, true, action, 0, 0, 0, frame);
			assertTrue(frame.weight(swims, leg) == 0, "on the ground, in " + action);
		}
		AnimPlayer player = new AnimPlayer(rig, 1);
		player.moveBy(rig, true);
		player.update(1, true, held(roll, 0), 0, 0, 0, frame);
		assertTrue(frame.weight(swims, leg) == 0, "in an action with a pose of its own for the legs");
	}

	/**
	 * Land and water keep the weights and phases they had when speed alone chose the gait: the digest is of the frames
	 * the player gave before its gaits had a source ({@link GaitSource}).
	 */
	@Test
	void gaitsBySpeedAreAsBeforeTheyHadASource() {
		Clip swim = Clip.gait("swim", 1, Float.NaN, List.of("body", "tail"), List.of("body"));
		Clip dive = Clip.gait("dive", 0.7F, 2.0F, List.of("body", "head"), List.of("body", "head"));
		AnimRig rig = AnimRig.of(List.of(WALK, TROT, RUN, swim, dive, GRAZE, WARN, ATTACK, BREATHE, TAIL_SWISH));
		AnimRig land = rig.forGaits(Map.of("walk", 1.0F, "trot", 1.0F, "run", 1.0F));
		AnimRig water = rig.forGaits(Map.of("swim", 1.0F, "dive", 1.0F));
		AnimPlayer player = new AnimPlayer(land, 7);
		AnimFrame frame = new AnimFrame(256);
		long digest = 0;
		double distance = 0;
		double now = 0;
		double began = 0;
		for (int i = 0; i < 6000; i++) {
			// Irregular frames, some of them long, some at the same moment.
			double dt = i % 97 == 0 ? 0.4 : i % 31 == 0 ? 0 : 0.004 + 0.02 * (i % 7) / 7;
			now += dt;
			began = i % 400 == 0 ? now : began;
			float speed = (float) Math.max(0, 3 + 4 * Math.sin(i / 170.0) + Math.sin(i / 11.0));
			distance += speed * dt;
			player.moveBy(i / 700 % 3 == 2 ? water : land, false);
			ActionState action = i / 400 % 4 == 1 ? held(GRAZE, began)
					: i / 400 % 4 == 3 ? held(WARN, began) : ActionState.NONE;
			player.update(now, true, action, distance, speed, 0, frame);
			for (int e = 0; e < frame.size(); e++) {
				long hash = rig.clips().get(frame.clip(e)).name().hashCode();
				hash = hash * 31 + rig.parts().get(frame.part(e)).hashCode();
				hash = hash * 31 + frame.millis(e);
				hash = hash * 31 + Float.floatToIntBits(frame.weight(e));
				// A sum: the order of a rig's parts is another in every run.
				digest += (hash * 31 + i) * 0x9E3779B97F4A7C15L;
			}
		}
		assertEquals(-5739102171935316204L, digest);
	}

	/** A source of its own takes over from the speed in the fade, and hands back in it. */
	@Test
	void aSourceTakesOverFromTheSpeedAndHandsBack() {
		AnimPlayer player = new AnimPlayer(RIG, 1);
		AnimFrame frame = new AnimFrame(256);
		int run = RIG.indexOf(RUN);
		GaitSource half = new GaitSource() {
			@Override
			public void advance(double now, float dt, double distance, float speed) {
			}

			@Override
			public float weight(int clip) {
				return clip == run ? 0.5F : 0;
			}

			@Override
			public float time(int clip) {
				return 0.25F;
			}
		};
		float walk = 1;
		float ran = 0;
		for (int i = 0; i < 80; i++) {
			if (i == 20) {
				player.moveBy(half);
			} else if (i == 50) {
				player.moveBy(RIG, false);
			}
			player.update(i * 0.05, true, ActionState.NONE, i * 0.05 * WALK.naturalSpeed(), WALK.naturalSpeed(), 0, frame);
			float most = 0.05F / AnimPlayer.GAIT_FADE + 1.0E-4F;
			float walkNow = frame.weight(RIG.indexOf(WALK), LEG);
			float runNow = frame.weight(run, LEG);
			assertTrue(Math.abs(walkNow - walk) <= most && Math.abs(runNow - ran) <= most, "a jump at " + i);
			walk = walkNow;
			ran = runNow;
			if (i == 49) {
				assertEquals(0, walk);
				assertEquals(0.5F, ran);
				assertEquals(250, frame.millisOf(run));
			}
		}
		assertEquals(1, walk);
		assertEquals(0, ran);
	}

	/** Alone, a gait's phase advances by the distance over its stride. */
	@Test
	void gaitPhaseFollowsTheDistanceOverTheStride() {
		Driver driver = new Driver(1);
		driver.speed = WALK.naturalSpeed();
		driver.update(0, ActionState.NONE);
		long from = driver.millis(WALK);
		double distance = driver.distance;
		driver.update(0.2, ActionState.NONE);
		double cycles = (driver.distance - distance) / WALK.stride();
		long expected = Math.round((from / 1000.0 / WALK.length() + cycles) % 1.0 * WALK.length() * 1000);
		assertTrue(Math.abs(driver.millis(WALK) - expected) <= MS_TOLERANCE,
				"walk at " + driver.millis(WALK) + " ms, expected " + expected);
	}

	// --- Hurry --------------------------------------------------------------------------------------------------

	@Test
	void hurryFromTheLoopSectionCrossfadesThenCompressesTheWayOut() {
		float budget = 0.4F;
		ActionState hurried = new ActionState(GRAZE, 0, Double.NaN, 10.0, budget, Double.NaN);
		float h = GRAZE.heldTime(10.0F);
		float rate = (GRAZE.length() - GRAZE.loopEnd()) / budget;
		float[] times = new float[2];
		float[] weights = new float[2];
		assertTrue(hurried.sample(10.0 + ActionState.HURRY_BLEND / 2, times, weights) == 2,
				"no crossfade halfway through the blend");
		assertTrue(Math.abs(times[0] - h) < 1.0E-4 && Math.abs(weights[0] - 0.5F) < EPS,
				"from-pose " + times[0] + " s at " + weights[0]);
		assertTrue(Math.abs(times[1] - (GRAZE.loopEnd() + rate * ActionState.HURRY_BLEND / 2)) < 1.0E-3
				&& Math.abs(weights[1] - 0.5F) < EPS, "to-pose " + times[1] + " s at " + weights[1]);
		assertTrue(hurried.sample(10.0 + ActionState.HURRY_BLEND + 0.001, times, weights) == 1
				&& weights[0] == 1.0F, "crossfade not over after 0.1 s");
		assertTrue(Math.abs(hurried.endsAt() - (10.0 + budget)) < 1.0E-4, "ends at " + hurried.endsAt());
		assertPlayerEndsWithServer(hurried, 10.0);

		// Never slower than normal speed: a large budget plays the way out as it is.
		ActionState slow = new ActionState(GRAZE, 0, Double.NaN, 10.0, 60.0F, Double.NaN);
		assertTrue(Math.abs(slow.endsAt() - (10.0 + GRAZE.length() - GRAZE.loopEnd())) < 1.0E-4,
				"large budget ends at " + slow.endsAt());
	}

	@Test
	void hurryOnTheWayInPlaysBackwardsAndWithoutLoopCompressesTheRest() {
		float budget = 0.4F;
		double at = 0.8;
		ActionState back = new ActionState(GRAZE, 0, Double.NaN, at, budget, Double.NaN);
		float duration = budget * (float) at / GRAZE.loopStart();
		assertTrue(Math.abs(back.endsAt() - (at + duration)) < 1.0E-4, "way in ends at " + back.endsAt());
		float[] times = new float[2];
		float[] weights = new float[2];
		back.sample(at + duration / 2, times, weights);
		assertTrue(Math.abs(times[0] - at / 2) < 1.0E-3, "halfway back at " + times[0] + " s");
		assertPlayerEndsWithServer(back, 0.0);

		ActionState rest = new ActionState(ATTACK, 0, Double.NaN, 0.5, budget, Double.NaN);
		assertTrue(Math.abs(rest.endsAt() - (0.5 + budget)) < 1.0E-4, "rest ends at " + rest.endsAt());
		rest.sample(0.5 + budget / 2, times, weights);
		assertTrue(Math.abs(times[0] - (0.5F + (ATTACK.length() - 0.5F) / 2)) < 1.0E-3,
				"rest halfway at " + times[0] + " s");
		assertPlayerEndsWithServer(rest, 0.0);
	}

	/**
	 * The player stops sampling the action within half a frame of the time the server clears it: before it, or after
	 * it by no more than the time between the hurry and the frame that first saw it (here at most a quarter frame).
	 */
	private static void assertPlayerEndsWithServer(ActionState state, double from) {
		Driver driver = new Driver(1);
		double end = state.endsAt();
		double lastSampled = Double.NaN;
		for (double now = from; now < end + 0.5; now += FRAME / 4) {
			driver.update(now, now < state.hurry() ? held(state.clip(), state.start()) : state);
			if (driver.millis(state.clip()) >= 0) {
				lastSampled = now;
			}
		}
		assertTrue(Math.abs(lastSampled - end) < FRAME / 2,
				state.clip().name() + ": last sampled at " + lastSampled + ", server ends it at " + end);
	}

	@Test
	void hurryPlaysTheStretchInMaxOfBudgetAndLeastAndFadesInRealTime() {
		// In the loop section: the stretch 12.8 to 16.6 s in max(0.25, 1.2) = 1.2 s.
		ActionState loop = new ActionState(LIE, 0, Double.NaN, 7.0, 0.25F, Double.NaN);
		assertTrue(Math.abs(loop.endsAt() - 8.2) < 1.0E-4, "loop hurry ends at " + loop.endsAt());
		float[] times = new float[2];
		float[] weights = new float[2];
		assertTrue(loop.sample(7.6, times, weights) == 1 && Math.abs(times[0] - 14.7F) < 1.0E-3
				&& weights[0] == 1.0F, "halfway through the stretch at " + times[0] + " s, weight " + weights[0]);
		loop.sample(8.2 - AnimPlayer.CLAIM_RAMP / 2, times, weights);
		assertTrue(Math.abs(weights[0] - 0.5F) < EPS, "weight halfway through the fade " + weights[0]);
		assertPlayerEndsWithServer(loop, 6.0);
		// Its claim falls with the weight, in real time, not by the clip's own ramp.
		Driver driver = new Driver(1);
		driver.update(6.0, held(LIE, 0));
		driver.update(7.0, loop);
		driver.update(8.2 - AnimPlayer.CLAIM_RAMP / 2, loop);
		float claim = 1.0F - driver.player.free("body");
		assertTrue(Math.abs(claim - 0.5F) < EPS, "claim halfway through the hurry's fade " + claim);
		// A budget above the least is kept: 3 s.
		ActionState slow = new ActionState(LIE, 0, Double.NaN, 7.0, 3.0F, Double.NaN);
		assertTrue(Math.abs(slow.endsAt() - 10.0) < 1.0E-4, "3 s hurry ends at " + slow.endsAt());
		// Released past the stretch's start: on to its end, at least the least, never slower than normal.
		ActionState rest = new ActionState(LIE, 0, 0.0, 13.0, 0.25F, Double.NaN);
		assertTrue(Math.abs(rest.endsAt() - (13.0 + 1.2)) < 1.0E-4, "rest hurry ends at " + rest.endsAt());
		rest.sample(13.6, times, weights);
		assertTrue(Math.abs(times[0] - (13.0F + (16.6F - 13.0F) / 2)) < 1.0E-3, "rest halfway at " + times[0]);
		// Past the stretch's end: the rest of the clip, never slower than normal.
		ActionState late = new ActionState(LIE, 0, 0.0, 17.0, 0.25F, Double.NaN);
		assertTrue(Math.abs(late.endsAt() - 18.0) < 1.0E-4, "late hurry ends at " + late.endsAt());
	}

	// --- Rev 2: blocked gaits, started after, seen when, cut, eviction, death, eased look ------------------------

	/** A gait under an action that leaves it out of {@code with} plays at (1 - the action's claim), so not at all. */
	@Test
	void gaitIsBlockedByAnActionThatLeavesItOut() {
		Driver driver = new Driver(1);
		driver.speed = WALK.naturalSpeed();
		driver.update(1.0, ActionState.NONE);
		assertTrue(driver.weight(WALK, LEG) == 1.0F, "walk not at full weight");
		ActionState warn = held(WARN, 1.0);
		driver.update(1.0, warn);
		driver.update(1.0 + AnimPlayer.CLAIM_RAMP / 2, warn);
		assertTrue(Math.abs(driver.weight(WALK, LEG) - 0.5F) < EPS, "walk under warn's half claim at "
				+ driver.weight(WALK, LEG));
		driver.update(2.0, warn);
		assertTrue(driver.weight(WALK, LEG) == 0.0F && driver.weight(WALK, BODY) == 0.0F,
				"walk plays under warn, whose with is empty: " + driver.weight(WALK, LEG));
		assertTrue(driver.player.free("body") == 1.0F, "a blocked gait still claims the body");
		// An action that allows the gait leaves it alone.
		Driver grazing = new Driver(1);
		grazing.speed = WALK.naturalSpeed();
		grazing.update(10.0, held(GRAZE, 0));
		assertTrue(grazing.weight(WALK, LEG) == 1.0F, "walk under graze at " + grazing.weight(WALK, LEG));
	}

	/** On a part both claim, a leaving action is silenced by a newer one's claim, never the other way round. */
	@Test
	void olderActionGivesWayToOneStartedAfterIt() {
		Driver driver = new Driver(1);
		driver.update(1.0, held(GRAZE, 0));
		ActionState released = new ActionState(GRAZE, 0, 2.0, Double.NaN, 0, Double.NaN);
		driver.update(2.0, released);
		ActionState attack = new ActionState(ATTACK, 2.5, 2.5, Double.NaN, 0, Double.NaN);
		driver.update(2.5, attack);
		driver.update(2.5 + AnimPlayer.CLAIM_RAMP / 2, attack);
		assertTrue(Math.abs(driver.weight(GRAZE, HEAD) - 0.5F) < EPS && driver.weight(ATTACK, HEAD) == 1.0F,
				"graze " + driver.weight(GRAZE, HEAD) + ", attack " + driver.weight(ATTACK, HEAD) + " on the head");
		driver.update(2.5 + AnimPlayer.CLAIM_RAMP + 0.01, attack);
		assertTrue(driver.weight(GRAZE, HEAD) == 0.0F && driver.weight(ATTACK, HEAD) == 1.0F,
				"graze " + driver.weight(GRAZE, HEAD) + ", attack " + driver.weight(ATTACK, HEAD) + " on the head");
	}

	/**
	 * What the client first sees late (by its ticks, drawn or not) starts its blend then: an action seen 0.2 s after
	 * its start ramps its weight and claim in from that moment, at the entity's clip time; a hurry seen 0.1 s late
	 * crossfades from the pose shown when it is seen. A viewer that joins well after the start poses it at once.
	 */
	@Test
	void blendsStartWhenTheClientFirstSeesTheirEvent() {
		Driver driver = new Driver(1);
		driver.update(0.5, ActionState.NONE);
		ActionState graze = held(GRAZE, 1.0);
		driver.player.tick(1.2, graze);
		driver.update(1.2, graze);
		assertTrue(driver.player.free("head") == 1.0F && driver.frame.weightOf(index(GRAZE)) == 0.0F,
				"start seen late: free(head) " + driver.player.free("head") + ", weight "
						+ driver.frame.weightOf(index(GRAZE)));
		driver.update(1.2 + AnimPlayer.CLAIM_RAMP / 2, graze);
		assertTrue(Math.abs(driver.weight(GRAZE, HEAD) - 0.5F) < EPS
				&& Math.abs(driver.millis(GRAZE) - Math.round((0.2 + AnimPlayer.CLAIM_RAMP / 2) * 1000)) <= MS_TOLERANCE,
				"halfway in: weight " + driver.weight(GRAZE, HEAD) + " at " + driver.millis(GRAZE) + " ms");
		driver.update(1.2 + AnimPlayer.CLAIM_RAMP, graze);
		assertTrue(driver.player.free("head") < EPS, "claim not up " + AnimPlayer.CLAIM_RAMP + " s later");
		// Not drawn from 1.4 to 5.1, only ticked: the hurry at 5.0, seen at 5.1, crossfades from the pose at 5.1.
		ActionState hurried = new ActionState(GRAZE, 1.0, Double.NaN, 5.0, 0.4F, Double.NaN);
		for (double now = 1.4; now < 5.0; now += 0.05) {
			driver.player.tick(now, graze);
		}
		driver.player.tick(5.1, hurried);
		driver.update(5.1, hurried);
		assertTrue(Math.abs(driver.millis(GRAZE) - Math.round(GRAZE.heldTime(4.1F) * 1000)) <= MS_TOLERANCE,
				"hurry seen late does not start from the pose shown: " + driver.millis(GRAZE) + " ms");
		assertTrue(Math.abs(driver.weight(GRAZE, HEAD) - 1.0F) < EPS, "weight " + driver.weight(GRAZE, HEAD));
		// A viewer that starts tracking well after the start is posed where the action stands.
		Driver late = new Driver(1);
		late.update(12.0, held(GRAZE, 0));
		assertTrue(late.player.free("head") == 0.0F, "a late viewer ramps the claim in");
	}

	/**
	 * A cut ends what started before it, not an action started in the same tick (R16): that one plays on, and still
	 * plays its way out once the next action has replaced it.
	 */
	@Test
	void actionStartedWithTheCutIsNotCut() {
		Driver driver = new Driver(1);
		driver.update(4.0, held(GRAZE, 0));
		ActionState attack = new ActionState(ATTACK, 5.0, 5.0, Double.NaN, 0, 5.0);
		driver.update(5.0, attack);
		driver.update(5.5, attack);
		assertTrue(Math.abs(driver.millis(ATTACK) - 500) <= MS_TOLERANCE,
				"attack started with the cut is at " + driver.millis(ATTACK) + " ms");
		assertTrue(driver.frame.weightOf(index(GRAZE)) == 0.0F, "graze outlived the cut");
		ActionState nod = new ActionState(NOD, 5.5, 5.5, Double.NaN, 0, 5.0);
		driver.update(5.5, nod);
		driver.update(5.6, nod);
		assertTrue(Math.abs(driver.millis(ATTACK) - 600) <= MS_TOLERANCE,
				"attack cut once replaced: at " + driver.millis(ATTACK) + " ms");
	}

	/** More actions than the player keeps: the oldest is cut and fades, none drops out at a visible weight. */
	@Test
	void noActionDropsOutAtAVisibleWeight() {
		Driver driver = new Driver(1);
		Clip[] five = {GRAZE, WARN, ATTACK, NOD, STAMP};
		float[][] last = new float[five.length][RIG.parts().size()];
		for (double now = 1.0; now < 2.5; now += FRAME) {
			int current = Math.min(five.length - 1, (int) ((now - 1.0) / 0.1));
			double start = 1.0 + 0.1 * current;
			driver.update(now, new ActionState(five[current], start, start, Double.NaN, 0, Double.NaN));
			for (int c = 0; c < five.length; c++) {
				for (int p = 0; p < RIG.parts().size(); p++) {
					float w = driver.weight(five[c], p);
					// A claim ramp falls by 1 / (0.15 s * 60) = 0.11 a frame.
					assertFalse(w == 0.0F && last[c][p] > 0.15F, five[c].name() + " dropped on "
							+ RIG.parts().get(p) + " at weight " + last[c][p] + " at " + now + " s");
					last[c][p] = w;
				}
			}
		}
	}

	/** From the frame it dies the pose stands still; the head look's share fades out over 0.2 s. */
	@Test
	void deathFreezesThePoseAndFadesWhatTheGameDrives() {
		Driver driver = new Driver(1);
		driver.speed = WALK.naturalSpeed();
		driver.update(1.0, ActionState.NONE);
		long walk = driver.millis(WALK);
		int size = driver.frame.size();
		float look = driver.frame.driven(HEAD);
		driver.alive = false;
		driver.update(1.05, ActionState.NONE);
		driver.update(1.05 + AnimPlayer.DEATH_FADE / 2, ActionState.NONE);
		assertTrue(driver.millis(WALK) == walk && driver.frame.size() == size, "the pose moved after death");
		assertTrue(Math.abs(driver.frame.driven(HEAD) - look / 2) < EPS, "look at " + driver.frame.driven(HEAD));
		driver.update(1.05 + AnimPlayer.DEATH_FADE + 0.01, held(GRAZE, 1.1));
		assertTrue(driver.millis(WALK) == walk && driver.millis(GRAZE) == -1, "dead, yet it played on");
		assertTrue(driver.frame.driven(HEAD) == 0.0F, "look still there after the fade");
	}

	/** What the game drives follows free(P) no faster than over {@link AnimPlayer#DRIVEN_EASE}. */
	@Test
	void gameDrivenPartsEaseTowardsTheirFreeShare() {
		Driver driver = new Driver(1);
		driver.update(1.0, ActionState.NONE);
		ActionState graze = held(GRAZE, 1.0);
		for (double now = 1.0; now <= 1.15 + 1.0E-6; now += FRAME) {
			driver.update(now, graze);
		}
		assertTrue(driver.player.free("head") < EPS, "graze claims the head at " + driver.player.free("head"));
		float eased = driver.frame.driven(HEAD);
		assertTrue(Math.abs(eased - (1.0F - 0.15F / AnimPlayer.DRIVEN_EASE)) < 0.03F, "look at " + eased
				+ " 0.15 s into the claim");
		driver.update(1.0 + AnimPlayer.DRIVEN_EASE + 0.02, graze);
		assertTrue(driver.frame.driven(HEAD) == 0.0F, "look not gone after the ease");
	}

	/** An adder's scale keys follow its anchor's free share alone: sway's tail scale under warn's tail claim. */
	@Test
	void adderScaleKeysFollowTheAnchorAlone() {
		Driver driver = new Driver(1);
		driver.update(10.0, held(WARN, 0));
		int sway = index(SWAY);
		boolean found = false;
		for (int i = 0; i < driver.frame.size(); i++) {
			if (driver.frame.clip(i) == sway && driver.frame.part(i) == TAIL) {
				found = true;
				assertTrue(driver.frame.weight(i) == 0.0F && driver.frame.scaleWeight(i) == 1.0F,
						"sway on the tail: keys " + driver.frame.weight(i) + ", scale " + driver.frame.scaleWeight(i));
			}
		}
		assertTrue(found, "sway's tail entry dropped with its keys' weight");
	}

	@Test
	void serverClearsAHurriedActionWhenItHasPlayedOut() {
		// The same arithmetic as Bison.tick: cleared once now >= endsAt.
		ActionState hurried = new ActionState(GRAZE, 0, 3.0, 5.0, 0.4F, Double.NaN);
		float h = GRAZE.heldTime(3.0F) + 2.0F;
		assertTrue(h >= GRAZE.loopEnd(), "test needs a hurry past the loop section, h = " + h);
		assertTrue(Math.abs(hurried.endsAt() - (5.0 + Math.min(GRAZE.length() - h, 0.4F))) < 1.0E-4,
				"released then hurried ends at " + hurried.endsAt());
	}

	// --- Game-driven adders -------------------------------------------------------------------------------------

	@Test
	void earLockStopsEarFlicksButNotATailSwish() {
		Driver driver = new Driver(3);
		driver.locks = EAR_LOCK;
		boolean swished = false;
		for (double now = 0; now < 10.0; now += FRAME) {
			driver.update(now, ActionState.NONE);
			assertTrue(driver.frame.weightOf(index(EAR_FLICK)) == 0.0F, "ear flick under the lock at " + now);
			swished |= driver.frame.weightOf(index(TAIL_SWISH)) > 0;
		}
		assertTrue(swished, "the ear lock stopped the tail swish");

		driver.locks = 0;
		double flick = Double.NaN;
		double now = 10.0;
		for (; now < 12.0 && Double.isNaN(flick); now += FRAME) {
			driver.update(now, ActionState.NONE);
			if (driver.frame.weightOf(index(EAR_FLICK)) > 0) {
				flick = now;
			}
		}
		assertFalse(Double.isNaN(flick), "no ear flick within 2 s without the lock");
		driver.locks = EAR_LOCK;
		driver.update(flick + 0.05, ActionState.NONE);
		driver.update(flick + 0.05 + AnimPlayer.GESTURE_FADE / 2, ActionState.NONE);
		float half = driver.frame.weightOf(index(EAR_FLICK));
		assertTrue(Math.abs(half - 0.5F) < EPS, "ear flick halfway through its fade at " + half);
		driver.update(flick + 0.05 + AnimPlayer.GESTURE_FADE + 0.001, ActionState.NONE);
		assertTrue(driver.frame.weightOf(index(EAR_FLICK)) == 0.0F, "ear flick still there 0.1 s into the lock");
	}

	// --- Seeds, bake, apply count -------------------------------------------------------------------------------

	@Test
	void twoEntitiesGetDifferentGestureTimes() {
		List<Double> first = gestureStarts(new Driver(0x1234_5678L));
		List<Double> second = gestureStarts(new Driver(0x8765_4321L));
		assertTrue(first.size() >= 3 && second.size() >= 3, "too few gestures: " + first + " / " + second);
		assertFalse(first.equals(second), "two entities swish in step: " + first);
	}

	/** Start times of the tail swish over 20 s without an action. */
	private static List<Double> gestureStarts(Driver driver) {
		List<Double> starts = new ArrayList<>();
		boolean playing = false;
		for (double now = 0; now < 20.0; now += FRAME) {
			driver.update(now, ActionState.NONE);
			boolean on = driver.frame.weightOf(index(TAIL_SWISH)) > 0;
			if (on && !playing) {
				starts.add(Math.round(now * 1000) / 1000.0);
			}
			playing = on;
		}
		return starts;
	}

	@Test
	void bakeCheckRejectsKeyframesThatDisagreeWithThePlayData() {
		Set<String> model = Set.of("head", "ear", "leg", "tail", "body");
		AnimRig.checkKeyframes(GRAZE, 6.0F, Set.of("head", "ear", "leg"), model::contains);
		assertRejected("a length change", () ->
				AnimRig.checkKeyframes(GRAZE, 5.0F, Set.of("head", "ear", "leg"), model::contains));
		assertRejected("an unlisted keyed part", () ->
				AnimRig.checkKeyframes(GRAZE, 6.0F, Set.of("head", "ear", "leg", "tail"), model::contains));
		assertRejected("a claimed part missing from the model", () ->
				AnimRig.checkKeyframes(WARN, 2.5F, Set.of("head", "leg", "tail"), Set.of("head", "leg", "tail")::contains));
	}

	private static void assertRejected(String what, Runnable check) {
		try {
			check.run();
		} catch (IllegalArgumentException expected) {
			return;
		}
		fail("the bake check accepted " + what);
	}

	// --- Helpers ------------------------------------------------------------------------------------------------

	private static ActionState held(Clip clip, double start) {
		return new ActionState(clip, start, Double.NaN, Double.NaN, 0, Double.NaN);
	}

	private static int index(Clip clip) {
		return RIG.indexOf(clip);
	}

	/** One entity's player and its frame; walks at {@link #speed}, adding up the distance between updates. */
	private static final class Driver {
		final AnimPlayer player;
		final AnimFrame frame = new AnimFrame(256);
		float speed;
		long locks;
		boolean alive = true;
		double distance;
		double last = Double.NaN;

		Driver(long seed) {
			player = new AnimPlayer(RIG, seed);
		}

		void update(double now, ActionState action) {
			if (!Double.isNaN(last)) {
				distance += speed * (now - last);
			}
			last = now;
			player.update(now, alive, action, distance, speed, locks, frame);
		}

		float weight(Clip clip, int part) {
			return frame.weight(RIG.indexOf(clip), part);
		}

		long millis(Clip clip) {
			return frame.millisOf(RIG.indexOf(clip));
		}
	}
}
