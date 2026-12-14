package brutalvanilla.kit;

import brutalvanilla.anim.PlayData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A mob's hit shape, derived from its size on the card and its actions' heights ({@link PlayData}), never typed per
 * mob. All in blocks.
 *
 * <p>One square box stands at the centre: the collision box, which is also hit. Its side is the card's width and its
 * height the card's height, each at least {@link #MIN_SIDE} and {@link #MIN_HEIGHT}, so a small or thin mob (a
 * standing eagle) gets a slightly generous box rather than an exact one and stays hittable.
 *
 * <p>A long body sticks out of that box at both ends by {@code (length - side) / 2}. When that is at least
 * {@link #MIN_OVERHANG}, the mob gets two hit-only parts, one box of the same side at each end along its facing, their
 * centres {@link #partOffset} from the mob's: three boxes in all, never more, and never a chain tracing the body.
 * Shorter overhangs stay unhit, as vanilla's single boxes leave them.
 *
 * <p>An action with a height ({@code height} in the card's {@code [play]}) lowers all boxes to it while it holds.
 */
public final class BodyShape {
	/** The least side of a box: small and thin mobs get this, so they can be hit. */
	public static final float MIN_SIDE = 0.5F;
	/** The least height of a box, standing or lying. */
	public static final float MIN_HEIGHT = 0.5F;
	/** The least overhang of the body beyond the centre box, at each end, that gets a hit part. */
	public static final float MIN_OVERHANG = 0.5F;

	private final float side;
	private final float height;
	private final float partOffset;
	private final Map<String, Float> holdHeights;

	private BodyShape(float side, float height, float partOffset, Map<String, Float> holdHeights) {
		this.side = side;
		this.height = height;
		this.partOffset = partOffset;
		this.holdHeights = holdHeights;
	}

	/** The shape of a mob of {@code size} whose clips are {@code clips}, as its generated play class has them. */
	public static BodyShape of(PlayData.Size size, List<PlayData.Clip> clips) {
		float side = Math.max(size.width(), MIN_SIDE);
		float overhang = (size.length() - side) / 2.0F;
		Map<String, Float> holdHeights = new HashMap<>();
		for (PlayData.Clip clip : clips) {
			if (!Float.isNaN(clip.height())) {
				holdHeights.put(clip.name(), Math.max(clip.height(), MIN_HEIGHT));
			}
		}
		return new BodyShape(side, Math.max(size.height(), MIN_HEIGHT), overhang >= MIN_OVERHANG ? overhang : 0.0F,
				Map.copyOf(holdHeights));
	}

	/** The side of each box, for the entity type's width. */
	public float side() {
		return side;
	}

	/** The height standing, for the entity type's height. */
	public float height() {
		return height;
	}

	/** Whether the mob has the two hit parts at its ends. */
	public boolean hasParts() {
		return partOffset > 0.0F;
	}

	/** How far each part's centre is from the mob's, along its facing; 0 without parts. */
	public float partOffset() {
		return partOffset;
	}

	/** The boxes in all: 1, or 3 with the parts. */
	public int boxes() {
		return hasParts() ? 3 : 1;
	}

	/** The height while {@code action} holds, or NaN if it keeps the standing height. */
	public float holdHeight(String action) {
		Float h = holdHeights.get(action);
		return h == null ? Float.NaN : h;
	}
}
