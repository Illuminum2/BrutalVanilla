package brutalvanilla.kit;

import brutalvanilla.anim.PlayData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.AABB;

/**
 * A mob's hit shape, from its card (size, {@code [hit]}) and its actions' heights ({@link PlayData}), never typed per
 * mob. All in blocks; the rules for authors are in {@code docs/mobs/hitboxes.md}.
 *
 * <p>One square box stands at the centre: the collision box, which is also hit. Its side is the card's width and its
 * height the card's height, each at least {@link #MIN_SIDE} and {@link #MIN_HEIGHT}, so a small or thin mob (a
 * standing eagle) gets a slightly generous box rather than an exact one and stays hittable.
 *
 * <p>At most two hit-only parts, so three boxes in all, never a chain tracing the body. The card shapes them
 * ({@code [hit]}: the head above the ground, the rump); without that, a long body that sticks out of the box by
 * {@code (length - side) / 2 >= }{@link #MIN_OVERHANG} at each end gets a copy of the box at each end along its
 * facing, and a shorter one none, as vanilla's single boxes leave it.
 *
 * <p>An action with a height ({@code height} in the card's {@code [play]}) lowers the box to it while it holds; the
 * parts come down with the body by as much, stopping at the ground ({@link #place}).
 */
public final class BodyShape {
	/** The least side of a box: small and thin mobs get this, so they can be hit. */
	public static final float MIN_SIDE = 0.5F;
	/** The least height of a box, standing or lying. */
	public static final float MIN_HEIGHT = 0.5F;
	/** The least overhang of the body beyond the centre box, at each end, that gets derived parts. */
	public static final float MIN_OVERHANG = 0.5F;

	private final float side;
	private final float height;
	private final List<PlayData.HitPart> parts;
	private final Map<String, Float> holdHeights;

	private BodyShape(float side, float height, List<PlayData.HitPart> parts, Map<String, Float> holdHeights) {
		this.side = side;
		this.height = height;
		this.parts = parts;
		this.holdHeights = holdHeights;
	}

	/**
	 * The shape of a mob of {@code size} with the card's hit parts {@code hit} (empty: derived from the size) and the
	 * clips {@code clips}, as its generated play class has them.
	 */
	public static BodyShape of(PlayData.Size size, List<PlayData.HitPart> hit, List<PlayData.Clip> clips) {
		float side = Math.max(size.width(), MIN_SIDE);
		float height = Math.max(size.height(), MIN_HEIGHT);
		Map<String, Float> holdHeights = new HashMap<>();
		for (PlayData.Clip clip : clips) {
			if (!Float.isNaN(clip.height())) {
				holdHeights.put(clip.name(), Math.max(clip.height(), MIN_HEIGHT));
			}
		}
		List<PlayData.HitPart> parts = hit.isEmpty() ? derivedParts(size.length(), side, height) : List.copyOf(hit);
		return new BodyShape(side, height, parts, Map.copyOf(holdHeights));
	}

	/** A copy of the box at each end of a body that overhangs it by at least {@link #MIN_OVERHANG}; else none. */
	private static List<PlayData.HitPart> derivedParts(float length, float side, float height) {
		float overhang = (length - side) / 2.0F;
		if (overhang < MIN_OVERHANG) {
			return List.of();
		}
		return List.of(new PlayData.HitPart("head", overhang, 0.0F, height, side, side),
				new PlayData.HitPart("rump", -overhang, 0.0F, height, side, side));
	}

	/** The side of the collision box, for the entity type's width. */
	public float side() {
		return side;
	}

	/** The height standing, for the entity type's height. */
	public float height() {
		return height;
	}

	/** The hit parts as the mob stands at scale 1, facing +z. */
	public List<PlayData.HitPart> parts() {
		return parts;
	}

	/** Whether the mob has hit parts besides its collision box. */
	public boolean hasParts() {
		return !parts.isEmpty();
	}

	/** The boxes in all: the collision box and the parts. */
	public int boxes() {
		return 1 + parts.size();
	}

	/** The height while {@code action} holds, or NaN if it keeps the standing height. */
	public float holdHeight(String action) {
		Float h = holdHeights.get(action);
		return h == null ? Float.NaN : h;
	}

	/**
	 * The parts in the world, for a mob whose feet are at {@code x, y, z}, whose body faces {@code yaw} degrees
	 * (Minecraft's: 0 is +z, 90 is -x), at {@code scale} (its box's side over {@link #side}) and whose box is now
	 * {@code boxHeight} high.
	 *
	 * <p>Each part's centre lies {@code along} on the facing. Its box stays axis-aligned: its length lies on the axis
	 * nearest the facing and its width on the other, so at the four quarter turns it is exact and in between its
	 * corners are off by at most half the difference of length and width.
	 *
	 * <p>A lower box (an action holding) lowers the parts by as much as the box came down: they move with the body
	 * and never stick up out of it. A part stops at the ground and keeps at least {@link #MIN_HEIGHT}; the derived
	 * copies stay as high as the box.
	 */
	public List<AABB> place(double x, double y, double z, float yaw, double scale, double boxHeight) {
		double radians = Math.toRadians(yaw);
		double forwardX = -Math.sin(radians);
		double forwardZ = Math.cos(radians);
		boolean lengthOnZ = Math.abs(forwardZ) >= Math.abs(forwardX);
		double drop = height * scale - boxHeight;
		return parts.stream().map(part -> {
			double cx = x + forwardX * part.along() * scale;
			double cz = z + forwardZ * part.along() * scale;
			double halfX = (lengthOnZ ? part.width() : part.length()) * scale / 2.0;
			double halfZ = (lengthOnZ ? part.length() : part.width()) * scale / 2.0;
			double bottom = Math.max(0.0, part.bottom() * scale - drop);
			double top = Math.max(part.top() * scale - drop, MIN_HEIGHT * scale);
			return new AABB(cx - halfX, y + bottom, cz - halfZ, cx + halfX, y + top, cz + halfZ);
		}).toList();
	}
}
