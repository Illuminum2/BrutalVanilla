package brutalvanilla.anim;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * A mob's play data as the generator writes it ({@code tools/bb2java.py}, from {@code <mob>.play.json}): one
 * {@link Clip} per clip, as the play file has it, and {@link #rig} to turn them into the player's {@link AnimRig};
 * the mob's {@link Size} from its card.
 */
public final class PlayData {
	private PlayData() {
	}

	/**
	 * One clip's play data, as the play file has it. Seconds and blocks; absent values are null, NaN or empty.
	 * {@code play} is gait, action, gesture, ambient or trim; {@code height} is an action's height while it holds (lying),
	 * {@code hit} the places it gives hit parts while it holds (a head lowered to graze), by the parts' names.
	 */
	public record Clip(String name, String play, float length, boolean loops, List<String> parts,
			List<String> claims, @Nullable String anchor, float stride, float loopStart, float loopEnd,
			List<String> with, Map<String, Float> marks, @Nullable Travel travel, float everyMin, float everyMax,
			@Nullable String of, @Nullable Hurry hurry, float height, List<HitPart> hit) {
	}

	/** The mob's size standing, in blocks: {@code length} along its facing, {@code width} across. */
	public record Size(float length, float height, float width) {
	}

	/**
	 * A hit part the card shapes, in blocks: its centre {@code along} the body from the mob's centre (+ ahead), its
	 * {@code bottom} and {@code top} above the feet standing, its {@code width} across and {@code length} along.
	 */
	public record HitPart(String name, float along, float bottom, float top, float width, float length) {
	}

	/** The server moves the mob {@code forward} blocks between {@code from} and {@code to} seconds. */
	public record Travel(float forward, float from, float to) {
	}

	/** A hurry plays the stretch {@code from} to {@code to} in no less than {@code least} seconds. */
	public record Hurry(float from, float to, float least) {
	}

	/** The player's rig of these clips. */
	public static AnimRig rig(List<Clip> clips) {
		return AnimRig.of(clips.stream().map(PlayData::clip).toList());
	}

	private static brutalvanilla.anim.Clip clip(Clip c) {
		Travel travel = c.travel();
		Hurry hurry = c.hurry();
		return new brutalvanilla.anim.Clip(c.name(), brutalvanilla.anim.Clip.Play.valueOf(c.play().toUpperCase(Locale.ROOT)),
				c.length(), c.loops(), Set.copyOf(c.parts()), Set.copyOf(c.claims()), c.anchor(), c.stride(),
				c.loopStart(), c.loopEnd(), Set.copyOf(c.with()), c.marks(),
				travel == null ? null : new brutalvanilla.anim.Clip.Travel(travel.forward(), travel.from(), travel.to()),
				c.everyMin(), c.everyMax(),
				hurry == null ? null : new brutalvanilla.anim.Clip.Hurry(hurry.from(), hurry.to(), hurry.least()));
	}
}
