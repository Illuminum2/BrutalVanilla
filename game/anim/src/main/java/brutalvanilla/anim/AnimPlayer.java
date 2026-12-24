package brutalvanilla.anim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.SplittableRandom;
import org.jspecify.annotations.Nullable;

/**
 * Animation player for one entity: turns the entity's inputs at a moment into an {@link AnimFrame}, a list of
 * weighted (clip, part) applications. Every clip's keys are offsets from the rest pose, and everything adds; a claim
 * silences others on that part. Claims have three levels: carrier, then action, then adder.
 *
 * <p>Slots:
 * <ul>
 * <li><b>Carrier:</b> standing (no clip) or a gait, chosen by speed bands with hysteresis ({@link #GAIT_HYSTERESIS}).
 * Every gait has its own weight, moving towards 1 for the chosen gait and 0 for the others over {@link #GAIT_FADE};
 * the weights are normalised to the moving weight, which rises with speed and is full from {@link #MOVING_FULL} of
 * the slowest gait's speed. Timed gaits follow the clock. Strided gaits share a phase advanced by distance over the mean
 * of the playing gaits' strides, so crossfading legs stay in step. A gait is blocked by the actions that leave it out
 * of their {@code with}: it plays with its weight times {@code 1 - blocked}, and claims its support with that. Only
 * afloat ({@link #moveBy}) do its limbs, the claimed parts in pairs, stay in it whatever its weight, but for what an
 * action claims: nothing stands on the water. They claim nothing by that, so an action's own keys on them add.</li>
 * <li><b>Action:</b> one at a time from the entity's {@link ActionState}, plus actions still leaving. When the action
 * changes, the old one plays its way out if it was released or hurried; if it was held, or the entity's cut came
 * after its start, it is frozen and fades over {@link #CUT_FADE}. An action claims its play data's claims with its
 * weight times a ramp over the first and last {@link #CLAIM_RAMP} seconds of the clip (while hurried, its weight,
 * which falls in real time; leaving directly, its eased weight, over {@link #HURRY_CLAIM_SHARE} of a hurry).</li>
 * <li><b>Adders:</b> ambients loop with a phase of their own per entity; gestures play every {@code everyMin..everyMax}
 * seconds (one without them only when asked, see {@link #gesture}) unless a part they claim is taken (claimed by a carrier, an action, another gesture or a game-driven lock),
 * and fade over {@link #GESTURE_FADE} when a carrier claim, an action claim or a lock arrives on one of their parts.
 * Game-driven adders (head look, an ear lock) are posed by the model, scaled by {@link AnimFrame#driven}; the parts
 * they claim come in as {@code locks}.</li>
 * </ul>
 *
 * <p>Per part P, with C(P) the carriers' and A(P) the actions' claims (each summed, at most 1), a clip's keys on P
 * are scaled by: a carrier 1 if it claims P, else 1 - A(P); an action (1 - C(P)) * (1 - the claims on P of the
 * actions started after it) if it claims P, else (1 - C(P)) * (1 - the other actions' claims on P); an adder
 * free(P) * free(its anchor), where free(P) = (1 - C(P)) * (1 - A(P)), and its scale keys free(its anchor) alone.
 *
 * <p>Which actions the entity has, and since when, is tracked by {@link #tick} every client tick, drawn or not; a
 * frame ({@link #update}) only samples. A blend starts when the player first sees its event, so it never starts above
 * 0: an action first seen after its start ramps its weight in over {@link #CLAIM_RAMP} from then (its clip time is
 * the entity's, as for every viewer); a hurry crossfades from the pose shown when it is first seen; a cut fades from
 * then. A release is no blend and keeps the entity's time. From the frame the entity is dead the pose is frozen; what
 * the game drives fades out over {@link #DEATH_FADE}.
 *
 * <p>Plain Java, client-side in use (one per entity, not synced). Times are seconds on the clock of the entity's
 * {@link ActionState}. Not thread-safe.
 */
public final class AnimPlayer {
	/** Seconds over which an action's claim rises at its clip's start and falls at its end. */
	public static final float CLAIM_RAMP = 0.15F;
	/**
	 * Share of a direct hurry's time (see {@link ActionState.Exit}) over which its claims fall to 0, eased like its
	 * pose: the gaits and ambients take their parts back before the pose has blended out.
	 */
	public static final float HURRY_CLAIM_SHARE = 0.6F;
	/** Seconds over which a gait's weight moves from 0 to 1 or back. */
	public static final float GAIT_FADE = 0.25F;
	/** A gait shifts up above this factor times the geometric mean of two gaits' natural speeds, down below 1 / it. */
	public static final float GAIT_HYSTERESIS = 1.1F;
	/** Share of the slowest gait's natural speed from which moving has full weight. */
	public static final float MOVING_FULL = 0.4F;
	/** Seconds over which a cut action fades out. */
	public static final float CUT_FADE = 0.2F;
	/** Seconds over which a gesture fades out when a claim or lock arrives on its parts. */
	public static final float GESTURE_FADE = 0.1F;
	/** Seconds over which what the game drives follows the free share of its part from 0 to 1. */
	public static final float DRIVEN_EASE = 0.3F;
	/** Seconds over which what the game drives fades out after death. */
	public static final float DEATH_FADE = 0.2F;
	/**
	 * An action first seen more than this many seconds after it started is a late join (a viewer that starts tracking
	 * mid-action): it is posed where it stands. Seen later than its start but sooner, it ramps in from when it was seen.
	 */
	public static final float LATE_JOIN = 0.5F;
	/** Beyond this many actions the oldest not yet cut is cut (it fades); none is dropped while it has weight. */
	private static final int MAX_ACTIONS = 4;

	private final AnimRig rig;
	/** The rig whose gaits it moves in now: {@link #rig}, or that of another way of moving ({@link #moveBy}). */
	private AnimRig mode;
	/** Whether nothing carries its limbs, and how far they have gone over to the gait for it, 0 to 1. */
	private boolean afloat;
	private float floating;
	private final SplittableRandom random;
	private final float[] ambientPhases;
	private boolean started;

	private final List<Action> actions = new ArrayList<>();
	private @Nullable Action current;

	/** Position in the {@link #mode}'s {@link AnimRig#gaits()} of the chosen gait; -1 before its first frame. */
	private int gait = -1;
	/** Per clip, a gait's share before normalising (0 to 1). */
	private final float[] gaitShares;
	/** Per clip, a gait's weight this frame (moving, normalised, unblocked). */
	private final float[] gaitWeights;
	/** Per clip, how much more of a gait the limbs show than its weight this frame, afloat. */
	private final float[] limbWeights;
	/** Shared phase of the gaits, 0 to 1. */
	private double phase;
	private double lastDistance = Double.NaN;
	private double lastFrame = Double.NaN;

	private final double[] gestureDue;
	private final double[] gestureStart;
	private final double[] gestureFade;
	private final float[] gestureWeights;
	/** When each gesture was last asked for (NaN: never), and whether no frame has seen that yet. */
	private final double[] gestureAsked;
	private final boolean[] gestureWaiting;

	private final float[] carrierClaims = new float[AnimRig.MAX_PARTS];
	private final float[] actionClaims = new float[AnimRig.MAX_PARTS];
	private final float[] free = new float[AnimRig.MAX_PARTS];
	private final float[] eased = new float[AnimRig.MAX_PARTS];

	private double deathAt = Double.NaN;
	private @Nullable AnimFrame frozen;

	/**
	 * @param rig the clips of this kind of mob
	 * @param seed per-entity seed for gesture times and ambient phases, e.g. from the entity's UUID
	 */
	public AnimPlayer(AnimRig rig, long seed) {
		this.rig = rig;
		mode = rig;
		random = new SplittableRandom(seed);
		int[] ambients = rig.ambients();
		ambientPhases = new float[ambients.length];
		for (int a = 0; a < ambients.length; a++) {
			ambientPhases[a] = (float) random.nextDouble(rig.clips().get(ambients[a]).length());
		}
		int gestures = rig.gestures().length;
		gestureDue = new double[gestures];
		gestureStart = new double[gestures];
		gestureFade = new double[gestures];
		gestureWeights = new float[gestures];
		gestureAsked = new double[gestures];
		gestureWaiting = new boolean[gestures];
		Arrays.fill(gestureAsked, Double.NaN);
		gaitShares = new float[rig.clips().size()];
		gaitWeights = new float[rig.clips().size()];
		limbWeights = new float[rig.clips().size()];
		Arrays.fill(gestureStart, Double.NaN);
		Arrays.fill(gestureFade, Double.NaN);
		Arrays.fill(free, 1.0F);
		Arrays.fill(eased, 1.0F);
	}

	/**
	 * Once per client tick, drawn or not: notices changes of the entity's action at {@code now}, so blends start when
	 * they are first seen.
	 *
	 * @param now current time in seconds
	 * @param action the entity's action
	 */
	public void tick(double now, ActionState action) {
		trackActions(now, action);
	}

	/**
	 * From the next frame it moves in the gaits of {@code mode}, such as the swimming ones: they take over from the ones
	 * playing over {@link #GAIT_FADE}, as one gait from another.
	 *
	 * @param mode a rig of the same clips ({@link AnimRig#forGaits})
	 * @param afloat whether nothing is under its feet, so its limbs move by the gait also at rest and in an action
	 */
	public void moveBy(AnimRig mode, boolean afloat) {
		this.afloat = afloat;
		if (mode == this.mode) {
			return;
		}
		if (!mode.clips().equals(rig.clips())) {
			throw new IllegalArgumentException("a way of moving has the clips of its rig");
		}
		this.mode = mode;
		gait = -1;
	}

	/**
	 * Asks for a gesture of the rig, started at {@code at}: it plays from the next frame as if it had started then,
	 * unless a part it claims is taken or it would be over. Asking again with the same {@code at} changes nothing.
	 */
	public void gesture(Clip clip, double at) {
		int index = rig.indexOf(clip);
		int[] gestures = rig.gestures();
		for (int g = 0; g < gestures.length; g++) {
			if (gestures[g] == index && gestureAsked[g] != at) {
				gestureAsked[g] = at;
				gestureWaiting[g] = true;
			}
		}
	}

	/**
	 * Advances to {@code now} and writes this frame into {@code out}.
	 *
	 * @param now current time in seconds
	 * @param alive whether the entity is alive; from the first frame it is not, the pose is frozen (a player whose
	 *     first frame is already dead poses that frame once, then freezes it)
	 * @param action the entity's action
	 * @param distance blocks the entity has walked (any origin)
	 * @param speed its speed in blocks per second
	 * @param locks parts claimed by game-driven adders, as {@link AnimRig#mask} bits
	 * @param out cleared, then filled
	 */
	public void update(double now, boolean alive, ActionState action, double distance, float speed, long locks,
			AnimFrame out) {
		AnimFrame last = frozen;
		if (!alive && last != null) {
			die(now, last, out);
			return;
		}
		out.clear();
		float dt = Double.isNaN(lastFrame) ? Float.POSITIVE_INFINITY : (float) Math.max(0, now - lastFrame);
		lastFrame = now;
		if (!started) {
			started = true;
			for (int g = 0; g < gestureDue.length; g++) {
				gestureDue[g] = now + roll(g);
			}
		}

		trackActions(now, action);
		sampleActions(now);
		sumActionClaims();
		updateCarrier(dt, distance, speed);
		updateFree(dt, out);
		updateGestures(now, locks);
		addEntries(now, out);

		if (last == null) {
			last = new AnimFrame(out.capacity());
			frozen = last;
		}
		last.copyFrom(out);
		if (!alive) {
			die(now, last, out);
		}
	}

	/** Each part's free share from this frame's claims, and the eased share what the game drives follows. */
	private void updateFree(float dt, AnimFrame out) {
		for (int p = 0; p < rig.parts().size(); p++) {
			free[p] = (1.0F - carrierClaims[p]) * (1.0F - actionClaims[p]);
			eased[p] += Math.clamp(free[p] - eased[p], -dt / DRIVEN_EASE, dt / DRIVEN_EASE);
			out.setFree(p, free[p]);
			out.setDriven(p, eased[p]);
		}
	}

	/** Writes the frame's entries: the gaits, the actions, the ambients and the playing gestures. */
	private void addEntries(double now, AnimFrame out) {
		for (int c = 0; c < gaitWeights.length; c++) {
			addGait(c, out);
		}
		for (int i = 0; i < actions.size(); i++) {
			addAction(i, out);
		}
		int[] ambients = rig.ambients();
		for (int i = 0; i < ambients.length; i++) {
			Clip clip = rig.clips().get(ambients[i]);
			addAdder(ambients[i], (float) ((now + ambientPhases[i]) % clip.length()), 1.0F, out);
		}
		int[] gestures = rig.gestures();
		for (int g = 0; g < gestures.length; g++) {
			if (gestureWeights[g] > 0) {
				addAdder(gestures[g], (float) (now - gestureStart[g]), gestureWeights[g], out);
			}
		}
	}

	/** Dead: the last living frame, with what the game drives fading out over {@link #DEATH_FADE}. */
	private void die(double now, AnimFrame pose, AnimFrame out) {
		if (Double.isNaN(deathAt)) {
			deathAt = now;
		}
		out.copyFrom(pose);
		float fade = Math.clamp(1.0F - (float) (now - deathAt) / DEATH_FADE, 0.0F, 1.0F);
		for (int p = 0; p < rig.parts().size(); p++) {
			out.setDriven(p, out.driven(p) * fade);
		}
	}

	/** Share of a part left to what claims nothing in the last frame (see {@link AnimFrame#free}). */
	public float free(String part) {
		int p = rig.part(part);
		return p < 0 ? 1.0F : free[p];
	}

	/**
	 * Claim weight of the actions of clip index {@code clip} in the last frame, summed over the current one and those
	 * leaving or fading (at most 1). For probes and tests.
	 */
	public float claimOf(int clip) {
		float sum = 0;
		for (Action a : actions) {
			if (a.clip == clip) {
				sum += a.claim;
			}
		}
		return Math.min(1.0F, sum);
	}

	/** Number of actions the player holds: the current one and those leaving or fading. For probes and tests. */
	public int actionCount() {
		return actions.size();
	}

	// --- Actions --------------------------------------------------------------------------------------------------

	/**
	 * One action instance: the current one, one leaving, or one cut and fading. {@code raw} is the entity's state as
	 * last seen; {@code local} the same with its hurry moved to when this player first saw it, so the crossfade starts
	 * from the pose shown.
	 */
	private static final class Action {
		final int clip;
		/** When this player first saw the action; its weight ramps in from then if that was after its start. */
		final double seenAt;
		final boolean late;
		ActionState raw;
		ActionState local;
		boolean cut;
		double cutAt;
		final float[] times = new float[2];
		final float[] weights = new float[2];
		final float[] cutWeights = new float[2];
		int samples;
		float claim;

		Action(int clip, ActionState state, double now) {
			this.clip = clip;
			seenAt = now;
			late = now - state.start() > LATE_JOIN;
			raw = state;
			// Joined late, a hurry already under way is posed where it stands; otherwise it starts when seen.
			double hurry = late || Double.isNaN(state.hurry()) ? state.hurry() : Math.max(state.hurry(), now);
			local = state.withHurry(hurry, state.budget());
		}

		/** The entity's state of this action at {@code now}: a hurry not seen before crossfades from now. */
		void see(ActionState state, double now) {
			if (state.equals(raw)) {
				return;
			}
			double hurry = Double.isNaN(raw.hurry()) && !Double.isNaN(state.hurry())
					? Math.max(state.hurry(), now) : local.hurry();
			raw = state;
			local = state.withHurry(hurry, state.budget());
		}

		/** Share of its weight shown at {@code now}: ramping in from when it was first seen, if after its start. */
		float seenIn(double now) {
			if (late || seenAt <= raw.start()) {
				return 1.0F;
			}
			return Math.clamp((float) (now - seenAt) / CLAIM_RAMP, 0.0F, 1.0F);
		}
	}

	/** Notices a changed action: the old one leaves, or is cut if it was held; a cut ends what started before it. */
	private void trackActions(double now, ActionState input) {
		if (current != null && current.raw.sameAction(input)) {
			current.see(input, now);
		} else {
			if (current != null && current.raw.held()) {
				cut(current, now);
			}
			current = null;
			Clip clip = input.clip();
			if (clip != null) {
				current = new Action(rig.indexOf(clip), input, now);
				actions.add(current);
				for (Action a : actions) {
					if (actions.size() - countCut() <= MAX_ACTIONS) {
						break;
					}
					if (!a.cut && a != current) {
						cut(a, now);
					}
				}
			}
		}
		for (Action a : actions) {
			if (!a.cut && a != current && input.cut() > a.raw.start()) {
				cut(a, now);
			}
		}
	}

	private int countCut() {
		int n = 0;
		for (Action a : actions) {
			if (a.cut) {
				n++;
			}
		}
		return n;
	}

	/** Freezes an action where it stands at {@code now}; it fades from there. */
	private static void cut(Action a, double now) {
		a.samples = a.local.sample(now, a.times, a.cutWeights);
		float in = a.seenIn(now);
		for (int s = 0; s < a.samples; s++) {
			a.cutWeights[s] *= in;
		}
		a.cut = true;
		a.cutAt = now;
	}

	/** This frame's samples and claim weight of every action; drops those played out or faded. */
	private void sampleActions(double now) {
		for (Iterator<Action> it = actions.iterator(); it.hasNext(); ) {
			Action a = it.next();
			if (a.cut) {
				if (fadeCut(a, now) && a != current) {
					it.remove();
				}
			} else {
				a.samples = a.local.sample(now, a.times, a.weights);
				if (a.samples == 0 && a != current) {
					it.remove();
				}
			}

			Clip clip = rig.clips().get(a.clip);
			float hurriedAt = a.local.hurry() <= now ? a.local.hurriedAt() : Float.NaN;
			float in = a.cut ? 1.0F : a.seenIn(now);
			if (!a.cut && a.local.direct()) {
				// Leaving straight to no action: one frozen sample; its claim falls with it, faster while hurried.
				a.claim = a.samples == 0 ? 0.0F
						: a.local.directWeight(now, HURRY_CLAIM_SHARE) * Math.min(ramp(a.times[0], clip.length()), in);
				if (a.samples > 0) {
					a.weights[0] *= in;
				}
				continue;
			}
			float claim = 0;
			for (int s = 0; s < a.samples; s++) {
				// While hurried the weight falls in real time; the clip-time ramp stays where the hurry found it.
				float t = Float.isNaN(hurriedAt) ? a.times[s] : hurriedAt;
				// Seen after its start, the claim rises from when it was seen, as fast as the clip's own ramp.
				claim += a.weights[s] * Math.min(ramp(t, clip.length()), in);
				a.weights[s] *= in;
			}
			a.claim = Math.min(1.0F, claim);
		}
	}

	/** A cut action's weights, fading from where it was cut over {@link #CUT_FADE}; whether it has faded out. */
	private static boolean fadeCut(Action a, double now) {
		float fade = 1.0F - (float) (now - a.cutAt) / CUT_FADE;
		for (int s = 0; s < a.samples; s++) {
			a.weights[s] = a.cutWeights[s] * Math.min(1.0F, fade);
		}
		if (fade <= 0 || a.samples == 0) {
			a.samples = 0;
			return true;
		}
		return false;
	}

	/** An action's claim ramp at clip time {@code t}: 0 at both ends, 1 from {@link #CLAIM_RAMP} in. */
	static float ramp(float t, float length) {
		return Math.clamp(Math.min(t, length - t) / CLAIM_RAMP, 0.0F, 1.0F);
	}

	private void sumActionClaims() {
		Arrays.fill(actionClaims, 0.0F);
		for (Action a : actions) {
			addClaims(actionClaims, rig.claimMask(a.clip), a.claim);
		}
	}

	/** Adds action {@code i}: on a part it claims, silenced by the actions started after it; elsewhere by all others. */
	private void addAction(int i, AnimFrame out) {
		Action a = actions.get(i);
		long claims = rig.claimMask(a.clip);
		for (int p : rig.clipParts(a.clip)) {
			float factor = 1.0F - carrierClaims[p];
			if ((claims & 1L << p) != 0) {
				float after = 0;
				for (int j = i + 1; j < actions.size(); j++) {
					Action b = actions.get(j);
					if ((rig.claimMask(b.clip) & 1L << p) != 0) {
						after += b.claim;
					}
				}
				factor *= 1.0F - Math.min(1.0F, after);
			} else {
				factor *= 1.0F - actionClaims[p];
			}
			for (int s = 0; s < a.samples; s++) {
				out.add(a.clip, p, a.times[s], a.weights[s] * factor);
			}
		}
	}

	// --- Carrier --------------------------------------------------------------------------------------------------

	/** Chooses the gait, moves every gait's weight, advances the shared phase and sums the gaits' claims. */
	private void updateCarrier(float dt, double distance, float speed) {
		Arrays.fill(carrierClaims, 0.0F);
		Arrays.fill(gaitWeights, 0.0F);
		Arrays.fill(limbWeights, 0.0F);
		if (mode.gaits().length == 0) {
			return;
		}
		chooseGait(speed);
		int chosen = mode.gaits()[gait];

		float sum = 0;
		float strides = 0;
		float distanceShare = 0;
		for (int c = 0; c < gaitShares.length; c++) {
			float target = c == chosen ? 1.0F : 0.0F;
			gaitShares[c] = dt / GAIT_FADE >= 1 ? target
					: gaitShares[c] + Math.clamp(target - gaitShares[c], -dt / GAIT_FADE, dt / GAIT_FADE);
			sum += gaitShares[c];
			float stride = rig.clips().get(c).stride();
			if (!Float.isNaN(stride)) {
				strides += gaitShares[c] * stride;
				distanceShare += gaitShares[c];
			}
		}

		float stride = distanceShare > 0 ? strides / distanceShare : 1;
		phase = Double.isNaN(lastDistance) ? distance / stride : phase + (distance - lastDistance) / stride;
		phase -= Math.floor(phase);
		lastDistance = distance;

		float moving = Math.clamp(speed / (MOVING_FULL * naturalSpeed(0)), 0.0F, 1.0F);
		for (int c = 0; c < gaitShares.length; c++) {
			if (gaitShares[c] > 0) {
				gaitWeights[c] = moving * gaitShares[c] / sum * (1.0F - blocked(c));
				addClaims(carrierClaims, rig.claimMask(c), gaitWeights[c]);
			}
		}
		floating = Math.clamp(floating + (afloat ? dt : -dt) / GAIT_FADE, 0.0F, 1.0F);
		for (int c : mode.gaits()) {
			limbWeights[c] = Math.max(0.0F, floating * gaitShares[c] / sum - gaitWeights[c]);
		}
	}

	/** The gait for this speed: its band on the first frame, then shifting with {@link #GAIT_HYSTERESIS}. */
	private void chooseGait(float speed) {
		int gaits = mode.gaits().length;
		if (gait < 0) {
			gait = mode.gaitBand(speed);
		} else {
			while (gait + 1 < gaits && speed > mode.meanSpeed(gait) * GAIT_HYSTERESIS) {
				gait++;
			}
			while (gait > 0 && speed < mode.meanSpeed(gait - 1) / GAIT_HYSTERESIS) {
				gait--;
			}
		}
	}

	/** How far the actions that leave a gait out of their {@code with} block it: their summed claims, at most 1. */
	private float blocked(int gaitClip) {
		String name = rig.clips().get(gaitClip).name();
		float sum = 0;
		for (Action a : actions) {
			if (!rig.clips().get(a.clip).with().contains(name)) {
				sum += a.claim;
			}
		}
		return Math.min(1.0F, sum);
	}

	private float naturalSpeed(int g) {
		return mode.gaitSpeed(mode.clips().get(mode.gaits()[g]));
	}

	private void addGait(int clip, AnimFrame out) {
		float weight = gaitWeights[clip];
		if (weight <= 0 && limbWeights[clip] <= 0) {
			return;
		}
		Clip gait = rig.clips().get(clip);
		float t = (float) (Float.isNaN(gait.stride()) ? lastFrame % gait.length() : phase * gait.length());
		long claims = rig.claimMask(clip);
		for (int p : rig.clipParts(clip)) {
			boolean claimed = (claims & 1L << p) != 0;
			float shown = weight * (claimed ? 1.0F : 1.0F - actionClaims[p]);
			if (claimed && rig.paired(p)) {
				shown += limbWeights[clip] * (1.0F - actionClaims[p]);
			}
			if (shown > 0) {
				out.add(clip, p, t, shown);
			}
		}
	}

	// --- Adders ---------------------------------------------------------------------------------------------------

	/** Starts, fades and ends the gestures; leaves each one's weight in {@link #gestureWeights}. */
	private void updateGestures(double now, long locks) {
		int[] gestures = rig.gestures();
		long taken = locks | claimedParts();
		long adderClaims = playingGestureClaims();
		for (int g = 0; g < gestures.length; g++) {
			long claims = rig.claimMask(gestures[g]);
			gestureWeights[g] = 0;
			boolean asked = gestureWaiting[g] && now - gestureAsked[g] < rig.clips().get(gestures[g]).length();
			gestureWaiting[g] = false;
			if (!Double.isNaN(gestureStart[g])) {
				if ((claims & taken) != 0 && Double.isNaN(gestureFade[g])) {
					gestureFade[g] = now;
				}
				float weight = Double.isNaN(gestureFade[g]) ? 1.0F
						: 1.0F - (float) (now - gestureFade[g]) / GESTURE_FADE;
				if (now - gestureStart[g] >= rig.clips().get(gestures[g]).length() || weight <= 0) {
					gestureStart[g] = Double.NaN;
					gestureFade[g] = Double.NaN;
					gestureDue[g] = now + roll(g);
					adderClaims &= ~claims;
				} else {
					gestureWeights[g] = weight;
				}
			} else if (asked || now >= gestureDue[g]) {
				if ((claims & (taken | adderClaims)) != 0) {
					gestureDue[g] = now + roll(g);
				} else {
					gestureStart[g] = asked ? Math.min(gestureAsked[g], now) : now;
					gestureWeights[g] = 1.0F;
					adderClaims |= claims;
				}
			}
		}
	}

	/** Parts with a carrier's or an action's claim, as {@link AnimRig#mask} bits. */
	private long claimedParts() {
		long claimed = 0;
		for (int p = 0; p < rig.parts().size(); p++) {
			if (carrierClaims[p] > 0 || actionClaims[p] > 0) {
				claimed |= 1L << p;
			}
		}
		return claimed;
	}

	/** Parts claimed by the gestures playing now, as {@link AnimRig#mask} bits. */
	private long playingGestureClaims() {
		int[] gestures = rig.gestures();
		long claims = 0;
		for (int g = 0; g < gestures.length; g++) {
			if (!Double.isNaN(gestureStart[g])) {
				claims |= rig.claimMask(gestures[g]);
			}
		}
		return claims;
	}

	/** An adder: its keys by free(P) * free(anchor), its scale keys (counter-scales of the anchor) by free(anchor). */
	private void addAdder(int clip, float t, float weight, AnimFrame out) {
		int anchor = rig.anchor(clip);
		float anchored = weight * (anchor < 0 ? 1.0F : free[anchor]);
		if (anchored <= 0) {
			return;
		}
		for (int p : rig.clipParts(clip)) {
			out.add(clip, p, t, anchored * free[p], anchored);
		}
	}

	private double roll(int g) {
		Clip clip = rig.clips().get(rig.gestures()[g]);
		if (Float.isNaN(clip.everyMin())) {
			return Double.POSITIVE_INFINITY;
		}
		return clip.everyMin() + random.nextDouble() * (clip.everyMax() - clip.everyMin());
	}

	private static void addClaims(float[] claims, long mask, float weight) {
		for (long m = mask; m != 0; m &= m - 1) {
			int p = Long.numberOfTrailingZeros(m);
			claims[p] = Math.min(1.0F, claims[p] + weight);
		}
	}
}
