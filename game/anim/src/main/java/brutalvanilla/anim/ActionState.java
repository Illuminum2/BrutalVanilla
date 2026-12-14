package brutalvanilla.anim;

import org.jspecify.annotations.Nullable;

/**
 * An entity's action as server and clients both know it: which clip, when it started, and how it is leaving. The
 * clip's time follows from these and the clock alone, so a client that starts tracking mid-action lands in the right
 * pose, and the server knows when the action has played out ({@link #endsAt}) by the same arithmetic. Times are
 * seconds on one clock (the game kit uses game time); absent times are {@link Double#NaN}.
 *
 * <p>Ways out:
 * <ul>
 * <li><b>Held</b> (no release, no hurry): straight on, then round the loop section.</li>
 * <li><b>Release</b>: on through the rest of the loop section, then the way out.</li>
 * <li><b>Hurry</b> with a budget: the action plays its hurry stretch ({@link Clip#hurryFrom} to
 * {@link Clip#hurryTo}) in {@code max(budget, least)} seconds, never slower than normal speed; over the first
 * {@link #HURRY_BLEND} seconds the pose crossfades from where it stands to the stretch's start. Hurried on the way
 * in (before the loop section's start), the way in plays backwards to 0 within {@code max(budget, least) * t / loop
 * start}. Past the stretch's start, or without a loop section, the rest of the clip (up to the stretch's end, if not
 * past it) in {@code max(budget, least)}. In every case the weight goes to 0 over the last
 * {@link AnimPlayer#CLAIM_RAMP} of the hurried time, in real time.</li>
 * <li><b>Direct</b> (a variant to compare, chosen by {@link Exit}): the action plays none of its clip on the way out;
 * from the pose where it was left, frozen, its weight falls to 0 with {@link #ease}, so the mob blends straight to
 * its pose with no action. Hurried: over {@code max(budget, least)} seconds, never longer than the clip has left at
 * normal speed. Released from its loop section: over the clip's way out (loop end to length); a release before the
 * loop section (or of a clip without one, or a played action) is as authored.</li>
 * <li><b>Cut</b>: {@code cut} is the time of the entity's last cut; an action that started before it is frozen and
 * faded by the player ({@link AnimPlayer#CUT_FADE}).</li>
 * </ul>
 *
 * @param clip the action's clip, null for none
 * @param start when it started
 * @param release when it was released, NaN while held
 * @param hurry when it was hurried, NaN if not
 * @param budget seconds the hurried way out may take
 * @param cut when the entity's last action was cut, NaN for never
 * @param exit how the action is left
 */
public record ActionState(@Nullable Clip clip, double start, double release, double hurry, float budget,
		double cut, Exit exit) {
	/** Seconds over which a hurried action crossfades from its pose to its loop section's end. */
	public static final float HURRY_BLEND = 0.1F;

	/** No action, and none was cut. */
	public static final ActionState NONE = new ActionState(null, 0, Double.NaN, Double.NaN, 0, Double.NaN);

	/**
	 * How an action is left. {@link #AUTHORED}: release and hurry play the clip's way out as above. {@link #DIRECT_HURRY}:
	 * a hurry blends straight to no action, a release is as authored. {@link #DIRECT_ALL}: a release from the loop
	 * section blends straight to no action too.
	 */
	public enum Exit {
		AUTHORED, DIRECT_HURRY, DIRECT_ALL
	}

	/** An action left as authored. */
	public ActionState(@Nullable Clip clip, double start, double release, double hurry, float budget, double cut) {
		this(clip, start, release, hurry, budget, cut, Exit.AUTHORED);
	}

	/** This action released at {@code at}. */
	public ActionState withRelease(double at) {
		return new ActionState(clip, start, at, hurry, budget, cut, exit);
	}

	/** This action hurried at {@code at} with {@code budget}. */
	public ActionState withHurry(double at, float budget) {
		return new ActionState(clip, start, release, at, budget, cut, exit);
	}

	/** Whether there is an action that is neither released nor hurried. */
	public boolean held() {
		return clip != null && Double.isNaN(release) && Double.isNaN(hurry);
	}

	/** Whether the same action (clip and start) as {@code other}. */
	public boolean sameAction(ActionState other) {
		return clip == other.clip && start == other.start;
	}

	/** When the action has played out: +infinity while held, the start time for none. */
	public double endsAt() {
		if (clip == null) {
			return start;
		}
		if (!Double.isNaN(hurry)) {
			return hurry + (hurriedDirect() ? directHurryDuration() : hurryDuration(playTime(hurry)));
		}
		if (releasedDirect()) {
			return release + wayOut();
		}
		if (!Double.isNaN(release)) {
			return release + Math.max(0, clip.length() - playTime(release));
		}
		return Double.POSITIVE_INFINITY;
	}

	/**
	 * Writes this frame's samples of the action at {@code now}: one (clip time, weight), or two while a hurry
	 * crossfades. Returns their count, 0 for none or once played out.
	 */
	public int sample(double now, float[] times, float[] weights) {
		if (clip == null) {
			return 0;
		}
		if (direct()) {
			float weight = directWeight(now, 1.0F);
			return put(times, weights, 0, directFrom(), weight, weight > 0);
		}
		float length = clip.length();
		if (Double.isNaN(hurry)) {
			float t = playTime(now);
			return put(times, weights, 0, t, 1.0F, t < length);
		}
		float h = playTime(hurry);
		float s = (float) Math.max(0, now - hurry);
		float duration = hurryDuration(h);
		if (s >= duration) {
			return 0;
		}
		float fade = Math.min(1.0F, (duration - s) / Math.min(AnimPlayer.CLAIM_RAMP, duration));
		return switch (hurryWay(h)) {
			case CROSSFADE -> {
				float from = clip.hurryFrom();
				float to = from + s * (clip.hurryTo() - from) / duration;
				float blend = Math.min(HURRY_BLEND, duration);
				float a = Math.min(1.0F, s / blend);
				int n = put(times, weights, 0, h, (1.0F - a) * fade, a < 1.0F);
				yield put(times, weights, n, to, a * fade, true);
			}
			case BACKWARD -> put(times, weights, 0, h - s * h / duration, fade, true);
			case REST -> put(times, weights, 0, h + s * (restEnd(h) - h) / duration, fade, true);
		};
	}

	/** Clip time at which the action was hurried, NaN if it was not. For the player's claim during a hurry. */
	public float hurriedAt() {
		return Double.isNaN(hurry) || clip == null ? Float.NaN : playTime(hurry);
	}

	/** Whether the action is leaving by a blend straight to no action (see {@link Exit}). */
	public boolean direct() {
		return hurriedDirect() || releasedDirect();
	}

	/**
	 * Weight of a direct exit's pose at {@code now}, 1 falling to 0; a hurry's fall takes only {@code share} of its
	 * time (the player's claims fall faster than the pose). 1 for an action not leaving directly.
	 */
	public float directWeight(double now, float share) {
		float weight = 1.0F;
		if (releasedDirect()) {
			double at = Double.isNaN(hurry) ? now : Math.min(now, hurry);
			weight = fall((float) (at - release), wayOut());
		}
		if (hurriedDirect()) {
			weight *= fall((float) (now - hurry), share * directHurryDuration());
		}
		return weight;
	}

	/** Ease-in-out of a direct exit, 0 to 1 over {@code x} from 0 to 1 (smoothstep). */
	public static float ease(float x) {
		float c = Math.clamp(x, 0.0F, 1.0F);
		return c * c * (3.0F - 2.0F * c);
	}

	private static float fall(float elapsed, float duration) {
		return duration <= 0 ? 0.0F : 1.0F - ease(elapsed / duration);
	}

	private boolean hurriedDirect() {
		return clip != null && !Double.isNaN(hurry) && exit != Exit.AUTHORED;
	}

	/** Released from its loop section in {@link Exit#DIRECT_ALL}, and not hurried before the release. */
	private boolean releasedDirect() {
		return clip != null && exit == Exit.DIRECT_ALL && !Double.isNaN(release) && clip.hasLoop()
				&& !(hurry < release) && clip.heldTime((float) (release - start)) >= clip.loopStart();
	}

	/** Clip time of the pose a direct exit blends from: where the release or else the hurry left it. */
	private float directFrom() {
		return playTime(releasedDirect() ? release : hurry);
	}

	/** The clip's way out: its loop section's end to its length. */
	private float wayOut() {
		return clip.length() - clip.loopEnd();
	}

	/**
	 * Seconds a direct hurry takes: {@code max(budget, least)}, never longer than what is left at normal speed (of the
	 * clip, or of a direct release under way).
	 */
	private float directHurryDuration() {
		float b = Math.max(Math.max(0, budget), clip.hurryLeast());
		float left = releasedDirect() ? (float) (release + wayOut() - hurry) : clip.length() - playTime(hurry);
		return Math.min(Math.max(0, left), b);
	}

	/** Clip time at {@code at} by the start and release alone (before any hurry). */
	public float playTime(double at) {
		float elapsed = (float) Math.max(0, at - start);
		if (Double.isNaN(release) || at < release) {
			return clip.heldTime(elapsed);
		}
		return clip.heldTime((float) Math.max(0, release - start)) + (float) (at - release);
	}

	private enum HurryWay {
		CROSSFADE, BACKWARD, REST
	}

	private HurryWay hurryWay(float h) {
		if (!clip.hasLoop() || h >= clip.hurryFrom()) {
			return HurryWay.REST;
		}
		return h >= clip.loopStart() ? HurryWay.CROSSFADE : HurryWay.BACKWARD;
	}

	/** Where a hurry past the stretch's start ends: the stretch's end if not past it, else the clip's. */
	private float restEnd(float h) {
		return h < clip.hurryTo() ? clip.hurryTo() : clip.length();
	}

	/** Seconds a hurry from clip time {@code h} takes: {@code max(budget, least)}, never slower than normal. */
	private float hurryDuration(float h) {
		float b = Math.max(Math.max(0, budget), clip.hurryLeast());
		return switch (hurryWay(h)) {
			case CROSSFADE -> Math.min(clip.hurryTo() - clip.hurryFrom(), b);
			case BACKWARD -> Math.min(h, b * h / clip.loopStart());
			case REST -> Math.min(Math.max(0, restEnd(h) - h), b);
		};
	}

	private static int put(float[] times, float[] weights, int n, float t, float weight, boolean keep) {
		if (!keep) {
			return n;
		}
		times[n] = Math.max(0, t);
		weights[n] = weight;
		return n + 1;
	}
}
