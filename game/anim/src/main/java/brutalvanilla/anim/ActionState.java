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
 */
public record ActionState(@Nullable Clip clip, double start, double release, double hurry, float budget,
		double cut) {
	/** Seconds over which a hurried action crossfades from its pose to its loop section's end. */
	public static final float HURRY_BLEND = 0.1F;

	/** No action, and none was cut. */
	public static final ActionState NONE = new ActionState(null, 0, Double.NaN, Double.NaN, 0, Double.NaN);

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
			return hurry + hurryDuration(playTime(hurry));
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
