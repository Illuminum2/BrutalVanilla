package brutalvanilla.anim;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * One clip's play data (play file format 3): what the {@link AnimPlayer} needs to know to play it. The keyframes
 * stay with the client's {@code AnimationDefinition}; this is plain Java, so the server uses the same timing (when an
 * action has played out, its marks and travel). Seconds and blocks; absent numbers are {@link Float#NaN}.
 *
 * @param name the clip's name, the model's animation of that name
 * @param play its slot: a gait (carrier), an action, a gesture (one-shot adder), an ambient (looping adder) or a
 *     trim (offsets a {@link GaitSource} lays on its gaits by weight)
 * @param length length in seconds
 * @param loops whether its keyframes loop (gaits and ambients)
 * @param parts the model parts its keyframes move
 * @param claims the parts it claims: other clips' keys on them are silenced by this clip's weight
 * @param anchor an adder's root-most keyed part: when that part is claimed, the whole adder goes quiet
 * @param stride a gait's blocks per cycle
 * @param loopStart an action's loop section start
 * @param loopEnd an action's loop section end
 * @param with the gaits an action may play over (the mob may move during it at those gaits)
 * @param marks named moments in seconds, such as an attack's {@code hit}
 * @param travel an action's forward movement, made by the server, not by the clip
 * @param everyMin a gesture's shortest wait in seconds before it plays again
 * @param everyMax a gesture's longest wait
 * @param hurry an action's hurry stretch, null for the default (the whole way out, no least)
 */
public record Clip(String name, Play play, float length, boolean loops, Set<String> parts, Set<String> claims,
		@Nullable String anchor, float stride, float loopStart, float loopEnd, Set<String> with,
		Map<String, Float> marks, @Nullable Travel travel, float everyMin, float everyMax, @Nullable Hurry hurry) {

	/** A clip's slot in the player. */
	public enum Play {
		GAIT, ACTION, GESTURE, AMBIENT, TRIM
	}

	/** The server moves the mob {@code forward} blocks between {@code from} and {@code to} seconds into the clip. */
	public record Travel(float forward, float from, float to) {
	}

	/**
	 * What a hurry plays: the stretch {@code from} to {@code to} seconds of the clip, in no less than {@code least}
	 * seconds (see {@link ActionState}).
	 */
	public record Hurry(float from, float to, float least) {
	}

	public Clip {
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(play, "play");
		parts = Set.copyOf(parts);
		claims = Set.copyOf(claims);
		with = Set.copyOf(with);
		marks = Map.copyOf(marks);
		if (!(length > 0)) {
			throw new IllegalArgumentException("clip " + name + ": length must be positive, was " + length);
		}
		if (Float.isNaN(loopStart) != Float.isNaN(loopEnd)
				|| !Float.isNaN(loopStart) && !(0 <= loopStart && loopStart < loopEnd && loopEnd <= length)) {
			throw new IllegalArgumentException("clip " + name + ": loop section must be 0 <= start < end <= length "
					+ length + " or absent, was " + loopStart + ".." + loopEnd);
		}
		if (play == Play.GAIT && !Float.isNaN(stride) && !(stride > 0)) {
			throw new IllegalArgumentException("gait " + name + " needs a positive stride, was " + stride);
		}
		if (play == Play.GESTURE && !(Float.isNaN(everyMin) && Float.isNaN(everyMax))
				&& !(0 <= everyMin && everyMin <= everyMax)) {
			throw new IllegalArgumentException("gesture " + name + ": need 0 <= every min <= max, was " + everyMin
					+ ".." + everyMax);
		}
		if (anchor != null && !parts.contains(anchor)) {
			throw new IllegalArgumentException("clip " + name + ": anchor " + anchor + " is not one of its parts");
		}
		if (hurry != null && !((hasLoop() ? loopEnd : 0) <= hurry.from() && hurry.from() < hurry.to()
				&& hurry.to() <= length && hurry.least() > 0)) {
			throw new IllegalArgumentException("clip " + name + ": hurry must have loop end <= from < to <= length and "
					+ "least > 0, was " + hurry);
		}
	}

	/** A gait: claims its support, played by distance. */
	public static Clip gait(String name, float length, float stride, List<String> parts, List<String> claims) {
		return new Clip(name, Play.GAIT, length, true, Set.copyOf(parts), Set.copyOf(claims), null, stride, Float.NaN,
				Float.NaN, Set.of(), Map.of(), null, Float.NaN, Float.NaN, null);
	}

	/** An action without loop section, marks or travel, which no gait may play under. */
	public static Clip action(String name, float length, List<String> parts, List<String> claims) {
		return new Clip(name, Play.ACTION, length, false, Set.copyOf(parts), Set.copyOf(claims), null, Float.NaN,
				Float.NaN, Float.NaN, Set.of(), Map.of(), null, Float.NaN, Float.NaN, null);
	}

	/** A gesture: claims what it moves, plays every {@code everyMin..everyMax} seconds (NaN: only when asked). */
	public static Clip gesture(String name, float length, List<String> parts, String anchor, float everyMin,
			float everyMax) {
		return new Clip(name, Play.GESTURE, length, false, Set.copyOf(parts), Set.copyOf(parts), anchor, Float.NaN,
				Float.NaN, Float.NaN, Set.of(), Map.of(), null, everyMin, everyMax, null);
	}

	/** An ambient: loops on top of everything, claims nothing. */
	public static Clip ambient(String name, float length, List<String> parts, String anchor) {
		return new Clip(name, Play.AMBIENT, length, true, Set.copyOf(parts), Set.of(), anchor, Float.NaN, Float.NaN,
				Float.NaN, Set.of(), Map.of(), null, Float.NaN, Float.NaN, null);
	}

	/** A trim: a still pose, weighed by the source of the gaits it lies on. */
	public static Clip trim(String name, float length, List<String> parts) {
		return new Clip(name, Play.TRIM, length, false, Set.copyOf(parts), Set.of(), null, Float.NaN, Float.NaN,
				Float.NaN, Set.of(), Map.of(), null, Float.NaN, Float.NaN, null);
	}

	/** This clip with the loop section {@code [start, end]} in seconds. */
	public Clip withLoop(float start, float end) {
		return new Clip(name, play, length, loops, parts, claims, anchor, stride, start, end, with, marks, travel,
				everyMin, everyMax, hurry);
	}

	/** This action with the gaits it may play over ({@code with}). */
	public Clip withGaits(Set<String> gaits) {
		return new Clip(name, play, length, loops, parts, claims, anchor, stride, loopStart, loopEnd, gaits, marks,
				travel, everyMin, everyMax, hurry);
	}

	/** This clip with the hurry stretch {@code [from, to]} and the shortest hurry {@code least}, in seconds. */
	public Clip withHurry(float from, float to, float least) {
		return new Clip(name, play, length, loops, parts, claims, anchor, stride, loopStart, loopEnd, with, marks,
				travel, everyMin, everyMax, new Hurry(from, to, least));
	}

	/** Start of the stretch a hurry plays: the play data's, else the loop section's end (0 without one). */
	public float hurryFrom() {
		return hurry != null ? hurry.from() : hasLoop() ? loopEnd : 0;
	}

	/** End of the stretch a hurry plays: the play data's, else the clip's end. */
	public float hurryTo() {
		return hurry != null ? hurry.to() : length;
	}

	/** Shortest time a hurry may take, 0 without the play data's. */
	public float hurryLeast() {
		return hurry != null ? hurry.least() : 0;
	}

	public boolean hasLoop() {
		return !Float.isNaN(loopStart);
	}

	/** A gait's natural speed in blocks per second: one stride per cycle. */
	public float naturalSpeed() {
		return stride / length;
	}

	/** The time of a mark in seconds. */
	public float mark(String mark) {
		Float time = marks.get(mark);
		if (time == null) {
			throw new IllegalArgumentException("clip " + name + " has no mark " + mark);
		}
		return time;
	}

	/**
	 * Clip time of an action held for {@code elapsed} seconds since its start: straight on until the loop section's
	 * end, then round the loop section. So a viewer that joins late lands in the loop section, not on the way in.
	 * Without a loop section the clip plays straight on (a non-looping clip holds its last key).
	 */
	public float heldTime(float elapsed) {
		if (!hasLoop() || elapsed < loopEnd) {
			return elapsed;
		}
		return loopStart + (elapsed - loopStart) % (loopEnd - loopStart);
	}
}
