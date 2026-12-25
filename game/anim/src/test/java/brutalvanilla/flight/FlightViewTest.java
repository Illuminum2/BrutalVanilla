package brutalvanilla.flight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import java.util.List;
import java.util.function.ToDoubleFunction;
import org.junit.jupiter.api.Test;

/** A watcher's picture of a flight runs smoothly between the signals, and its gaits' weights always make one bird. */
class FlightViewTest {
	private static final double DT = 0.05;
	/** Ticks between two signals. */
	private static final int EVERY = 3;
	private static final int FRAMES_PER_TICK = 7;
	private static final Airframe EAGLE = Airframe.of(4.5, 2.1, 0.6, 8.2, 30, 2.7, Airframe.Style.SOARER);
	private static final List<String> PARTS = List.of("body", "wing");
	private static final Clip GLIDE = Clip.gait("glide", 4, Float.NaN, PARTS, PARTS);
	private static final Clip FLY = Clip.gait("fly", 0.6F, Float.NaN, PARTS, PARTS);
	private static final Clip BRAKE = Clip.gait("brake", 0.4F, Float.NaN, PARTS, PARTS);
	private static final Clip DIVE = Clip.gait("dive", 1, Float.NaN, PARTS, PARTS);
	private static final Clip TURN = Clip.trim("trim_turn_right", 1, List.of("wing"));

	/** What one frame of a watcher shows after the one before. */
	private interface Frame {
		void see(FlightPose before, FlightPose now);
	}

	/** Leaps up, climbs in a circle, dives and lands on the way; the view is given a signal every few ticks. */
	private static FlightView watch(int from, Frame frame) {
		Flyer flyer = new Flyer(EAGLE);
		Pilot pilot = new Pilot(flyer, DT);
		FlightView view = new FlightView(EAGLE);
		pilot.leap(0, 2.6, 3.1, 20, 100, 0);
		FlightPose before = null;
		long signal = FlightSignal.of(flyer);
		view.tick(from == 0 ? FlightSignal.NONE : signal, 0);
		for (int tick = 0; tick < 700; tick++) {
			pilot.surroundings(0, 30, Double.NEGATIVE_INFINITY, 0);
			if (tick < 300) {
				pilot.circle(16, 5, 5, 0, 12, 1, 8, 0.8);
			} else if (tick < 360) {
				pilot.dive(20, -30, 0, 25);
			} else {
				pilot.toward(-40, 0, 10, 8, 0.6);
			}
			signal = tick % EVERY == 0 ? FlightSignal.of(flyer) : signal;
			if (tick < from) {
				continue;
			}
			view.tick(tick < 680 ? signal : FlightSignal.NONE, flyer.heading());
			for (int f = 0; f < FRAMES_PER_TICK && view.active(); f++) {
				FlightPose now = view.at((float) f / FRAMES_PER_TICK);
				if (before != null) {
					frame.see(before, now);
				}
				before = now;
			}
		}
		return view;
	}

	@Test
	void aSignalTellsWhatTheFlyerDoes() {
		Flyer flyer = new Flyer(EAGLE);
		flyer.start(-2, 7, 1);
		for (int i = 0; i < 20; i++) {
			flyer.fly(-0.6, 1.2, 0.5, 0.25, 0, 0, DT);
		}
		long signal = FlightSignal.of(flyer);
		assertEquals(0, Math.IEEEremainder(flyer.heading() - FlightSignal.heading(signal), 2 * Math.PI), 0.002);
		assertEquals(flyer.bank(), FlightSignal.bank(signal), 0.005);
		assertEquals(flyer.climb(), FlightSignal.climb(signal), 0.01);
		assertEquals(flyer.speed() / EAGLE.stall(), FlightSignal.speed(signal), 0.05);
		assertEquals(flyer.power(), FlightSignal.power(signal), 0.01);
		assertEquals(flyer.flare(), FlightSignal.flare(signal), 0.02);
	}

	@Test
	void nothingJumpsBetweenTwoFrames() {
		double frame = DT / FRAMES_PER_TICK;
		watch(0, (before, now) -> {
			slow("heading", before, now, FlightPose::heading, 5 * frame);
			slow("bank", before, now, FlightPose::bank, 5 * frame);
			slow("pitch", before, now, FlightPose::pitch, 6 * frame);
			slow("turn rate", before, now, FlightPose::turnRate, 40 * frame);
			slow("depth", before, now, FlightPose::beatDepth, 8 * frame);
			slow("flare", before, now, FlightPose::flare, 8 * frame);
			slow("tuck", before, now, FlightPose::tuck, 8 * frame);
			slow("share", before, now, FlightPose::share, 5 * frame);
		});
	}

	private static void slow(String what, FlightPose before, FlightPose now, ToDoubleFunction<FlightPose> value,
			double most) {
		double step = Math.abs(value.applyAsDouble(now) - value.applyAsDouble(before));
		assertTrue(step <= most, what + " jumps by " + step + ": " + before + " " + now);
	}

	@Test
	void theBeatOnlyRunsOnAndEndsByGrowingShallow() {
		double most = EAGLE.beatRate(1) * DT / FRAMES_PER_TICK * 1.01;
		watch(0, (before, now) -> {
			double step = now.beatPhase() - before.beatPhase();
			step -= Math.floor(step);
			assertTrue(step <= most || now.beatDepth() < 0.02 && now.flare() < 0.02,
					"the beat jumps by " + step + ": " + before + " " + now);
		});
	}

	@Test
	void aBirdFirstSeenInTheAirIsInFullFlight() {
		boolean[] first = {true};
		watch(150, (before, now) -> {
			if (first[0]) {
				assertEquals(1, before.share());
				assertEquals(0, before.push(), 1.0E-6);
				assertTrue(before.speed() > 0.8, "it starts at rest: " + before);
				first[0] = false;
			}
		});
		assertTrue(!first[0]);
	}

	@Test
	void itStandsAfterItHasLanded() {
		double[] last = {1};
		FlightView view = watch(0, (before, now) -> last[0] = now.share());
		assertTrue(!view.active());
		assertTrue(last[0] < 0.05, "it stood up with a share of " + last[0]);
	}

	@Test
	void theGaitsMakeOneBird() {
		AnimRig rig = AnimRig.of(List.of(GLIDE, FLY, BRAKE, DIVE, TURN));
		FlightGaits gaits = new FlightGaits(rig);
		FlightGaits few = new FlightGaits(AnimRig.of(List.of(FLY)));
		watch(0, (before, now) -> {
			gaits.show(now);
			float sum = 0;
			for (Clip clip : List.of(GLIDE, FLY, BRAKE, DIVE)) {
				sum += gaits.weight(rig.indexOf(clip));
			}
			assertEquals(1, sum, 1.0E-5);
			assertEquals(Math.clamp(now.turnRate() / Math.toRadians(80), 0, 1), gaits.weight(rig.indexOf(TURN)), 1.0E-5);
			assertEquals(now.beatPhase(), gaits.time(rig.indexOf(FLY)) / FLY.length(), 1.0E-5);
			assertEquals(now.beatPhase(), gaits.time(rig.indexOf(BRAKE)) / BRAKE.length(), 1.0E-5);
			few.show(now);
			assertEquals(1, few.weight(0), 1.0E-5);
		});
	}
}
