package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.anim.ActionState;
import brutalvanilla.anim.AnimFrame;
import brutalvanilla.anim.AnimPlayer;
import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The animation player over the bison's generated play data. */
class BisonPlayTest {
	private static final AnimRig RIG = BisonPlay.RIG;
	private static final int FRAME_CAPACITY = 256;

	/** Frame entries for the bison in typical and heavy states stay below the renderer's frame capacity. */
	@Test
	void applyCallsPerFrame() {
		float walk = RIG.clip("walk").naturalSpeed();
		float trot = RIG.clip("trot").naturalSpeed();
		Clip sleep = RIG.clip("sleep");
		ActionState grazing = held(RIG.clip("graze"), 0);
		ActionState alert = held(RIG.clip("alert"), 0);
		ActionState asleep = held(sleep, 0);
		ActionState sleepHurried = new ActionState(sleep, 0, Double.NaN, 9.05, 0.4F, Double.NaN);
		int[] calls = {
			callsAt(ActionState.NONE, walk, 0),
			callsAt(ActionState.NONE, walk, walk),
			callsAt(grazing, walk, walk),
			callsAt(alert, walk, walk),
			callsAt(alert, walk, trot),
			callsAt(asleep, 0, 0),
			callsAt(sleepHurried, 0, 0)};
		assertTrue(IntStream.of(calls).max().getAsInt() < FRAME_CAPACITY, "frame full");
	}

	/**
	 * Breathe (anchored on the body, which the gaits claim) is silent under a walk and back once it stops; graze's
	 * head claim fades the head look out; an ear flick over graze keeps full weight (graze claims the head, not the
	 * ears).
	 */
	@Test
	void addersUnderGaitsAndGraze() {
		float walk = RIG.clip("walk").naturalSpeed();
		int breathe = RIG.indexOf(RIG.clip("breathe"));
		int body = RIG.part("body");
		int head = RIG.part("head");
		int ear = RIG.part("ear_right");
		AnimPlayer player = new AnimPlayer(RIG, 1);
		AnimFrame frame = new AnimFrame(192);
		double distance = 0;
		player.update(10.0, true, ActionState.NONE, distance, 0, 0, frame);
		float standing = frame.weight(breathe, body);
		for (double now = 10.05; now < 11.0; now += 0.05) {
			distance += walk * 0.05;
			player.update(now, true, ActionState.NONE, distance, walk, 0, frame);
		}
		float walking = frame.weight(breathe, body);
		player.update(11.0, true, ActionState.NONE, distance, 0, 0, frame);
		player.update(11.5, true, ActionState.NONE, distance, 0, 0, frame);
		float stopped = frame.weight(breathe, body);
		ActionState graze = held(RIG.clip("graze"), 12.0);
		player.update(14.0, true, graze, distance, 0, 0, frame);
		assertTrue(standing > 0.99F && walking == 0.0F && stopped > 0.99F,
				"breathe " + standing + ", " + walking + ", " + stopped);
		assertTrue(frame.free(head) == 0.0F && frame.free(ear) == 1.0F, "graze's claims are not head only");
	}

	/** Entries in the frame at 9.1 s: steady at {@code from} blocks per second until 9 s, then at {@code to}. */
	private static int callsAt(ActionState action, float from, float to) {
		AnimPlayer player = new AnimPlayer(RIG, 1);
		AnimFrame frame = new AnimFrame(FRAME_CAPACITY);
		double distance = 0;
		for (double now = 8.0; now < 9.0; now += 0.05) {
			distance += from * 0.05;
			player.update(now, true, action, distance, from, 0, frame);
		}
		player.update(9.05, true, action, distance + to * 0.05, to, 0, frame);
		player.update(9.1, true, action, distance + to * 0.1, to, 0, frame);
		return frame.size();
	}

	private static ActionState held(Clip clip, double start) {
		return new ActionState(clip, start, Double.NaN, Double.NaN, 0, Double.NaN);
	}
}
