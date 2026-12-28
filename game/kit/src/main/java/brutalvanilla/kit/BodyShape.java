package brutalvanilla.kit;

import brutalvanilla.anim.PlayData;
import brutalvanilla.flight.Airframe;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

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
 * {@code (length - side) / 2 >= }{@link #MIN_OVERHANG} at each end gets a part as high as the box at each end along
 * its facing, from the end back to the box, and a shorter one none, as vanilla's single boxes leave it.
 *
 * <p>An action with a height ({@code height} in the card's {@code [play]}) lowers the box to it while it holds; the
 * parts come down with the body by as much, stopping at the ground ({@link #place}). An action can also give a part
 * its own place while it holds ({@code hit} in {@code [play]}: the head lowered to graze), as written.
 *
 * <p>Where the water comes to on it afloat is no share of the box, whose lower part may be legs: the generator measures
 * it on the model ({@code tools/body_heights.py}, {@link #floating}), and likewise how high a wader's belly is
 * ({@link #wading}), how far its strike goes, forward ({@link #striking}) or back ({@link #kicking}), where its mouth is as it
 * eats ({@link #eating}) and how low a swimmer's goes as it feeds off the bed ({@link #grubbing}), and how a climber lies on the bark
 * ({@link #climbing}). How long a diver holds its
 * breath comes from its plan ({@link #breathing}).
 */
public final class BodyShape {
	/**
	 * Where the mouth is while a feeding action holds, standing at scale 1: its lowest and its highest above the feet, and
	 * how far ahead of the middle it is at each. An elephant's trunk goes from one to the other, a grazer's stays down.
	 */
	public record Mouth(float low, float lowAhead, float high, float highAhead) {
		/** Blocks above and below itself that it still takes. */
		private static final double SLACK = 0.25;

		/** The mouth of the same body at another size. */
		Mouth scaled(float by) {
			return new Mouth(low * by, lowAhead * by, high * by, highAhead * by);
		}

		/** Whether it gets to a block whose bottom is so many blocks above its feet. */
		boolean reaches(double bottom) {
			return bottom + 1 >= low - SLACK && bottom <= high + SLACK;
		}

		/** The blocks above its feet the highest block it gets to begins at. */
		int top() {
			return Mth.floor(high + SLACK);
		}

		/** Its height at that block. */
		double height(double bottom) {
			return Mth.clamp(bottom + 0.5, low, high);
		}

		/** How far ahead of the middle it is at that block. */
		double ahead(double bottom) {
			return high == low ? lowAhead : Mth.lerp((height(bottom) - low) / (high - low), lowAhead, highAhead);
		}
	}

	/** The least side of a box: small and thin mobs get this, so they can be hit. */
	public static final float MIN_SIDE = 0.5F;
	/** The least height of a box, standing or lying. */
	public static final float MIN_HEIGHT = 0.5F;
	/** The least overhang of the body beyond the centre box, at each end, that gets derived parts. */
	public static final float MIN_OVERHANG = 0.5F;
	/**
	 * The most a part may reach past the collision box, on any side at any facing: where a ray is clipped against
	 * entities, the kit searches this much further for them than vanilla's block, less a margin
	 * ({@code ProjectileUtilMixin}). It stays within the 3 blocks the server allows a hit past the player's reach to
	 * the collision box. {@code tools/assets.py check} refuses a part, the card's or a derived one, that reaches
	 * further.
	 */
	public static final float REACH = 2.9F;

	private final float length;
	private final float side;
	private final float height;
	private final List<PlayData.HitPart> parts;
	private final Map<String, Float> holdHeights;
	/** Per action, the places it gives parts while it holds, by the parts' names. */
	private final Map<String, Map<String, PlayData.HitPart>> holdParts;
	private final float waterline;
	private final float youngWaterline;
	private final float belly;
	private final float strike;
	private final float kick;
	private final @Nullable Airframe wings;
	private final @Nullable Endurance endurance;
	/** Per feeding action, where its mouth is while it holds. */
	private final Map<String, Mouth> mouths;
	private final float grub;
	private final int breath;
	private final @Nullable Grip grip;

	private BodyShape(float length, float side, float height, List<PlayData.HitPart> parts,
			Map<String, Float> holdHeights, Map<String, Map<String, PlayData.HitPart>> holdParts, float waterline, float youngWaterline, float belly,
			float strike, float kick, @Nullable Airframe wings,
			@Nullable Endurance endurance, Map<String, Mouth> mouths, float grub, int breath,
			@Nullable Grip grip) {
		this.length = length;
		this.side = side;
		this.height = height;
		this.parts = parts;
		this.holdHeights = holdHeights;
		this.holdParts = holdParts;
		this.waterline = waterline;
		this.youngWaterline = youngWaterline;
		this.belly = belly;
		this.strike = strike;
		this.kick = kick;
		this.wings = wings;
		this.endurance = endurance;
		this.mouths = mouths;
		this.grub = grub;
		this.breath = breath;
		this.grip = grip;
	}

	/**
	 * The shape of a mob of {@code size} with the card's hit parts {@code hit} (empty: derived from the size) and the
	 * clips {@code clips}, as its generated play class has them.
	 */
	public static BodyShape of(PlayData.Size size, List<PlayData.HitPart> hit, List<PlayData.Clip> clips) {
		float side = Math.max(size.width(), MIN_SIDE);
		float height = Math.max(size.height(), MIN_HEIGHT);
		Map<String, Float> holdHeights = new HashMap<>();
		Map<String, Map<String, PlayData.HitPart>> holdParts = new HashMap<>();
		for (PlayData.Clip clip : clips) {
			if (!Float.isNaN(clip.height())) {
				holdHeights.put(clip.name(), Math.max(clip.height(), MIN_HEIGHT));
			}
			if (!clip.hit().isEmpty()) {
				holdParts.put(clip.name(), clip.hit().stream()
						.collect(Collectors.toUnmodifiableMap(PlayData.HitPart::name, part -> part)));
			}
		}
		List<PlayData.HitPart> parts = hit.isEmpty() ? derivedParts(size.length(), side, height) : List.copyOf(hit);
		return new BodyShape(size.length(), side, height, parts, Map.copyOf(holdHeights), Map.copyOf(holdParts), height / 2, height / 2,
				Float.NaN, size.length() / 2, size.length() / 2, null, null, Map.of(), Float.NaN,
				Entity.TOTAL_AIR_SUPPLY, null);
	}

	/** This shape of a mob that floats with the water {@code waterline} above its feet; half its height without. */
	public BodyShape floating(float waterline) {
		return floating(waterline, waterline);
	}

	/** The same where the young, built differently, float at a waterline of their own, given at the size of a grown one. */
	public BodyShape floating(float waterline, float youngWaterline) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** This shape of a wader, which goes into water only up to its belly, {@code belly} above its feet. */
	public BodyShape wading(float belly) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** This shape of a flier with these wings. */
	public BodyShape flying(Airframe wings) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** What a flier's flight is worked out from; null for an animal that does not fly. */
	public @Nullable Airframe wings() {
		return wings;
	}

	/** This shape of an animal that runs, and tires of it. */
	public BodyShape running(Endurance endurance) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** How long it holds its run; null for an animal that does not tire on the ground. */
	public @Nullable Endurance endurance() {
		return endurance;
	}

	/** This shape of an animal whose strike meets what is {@code strike} ahead of its middle; half its length without. */
	public BodyShape striking(float strike) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** This shape of an animal whose strike behind it meets what is {@code kick} behind its middle; half its length without. */
	public BodyShape kicking(float kick) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** This shape of an animal whose mouth is there while {@code action} holds. */
	public BodyShape eating(String action, float low, float lowAhead, float high, float highAhead) {
		Map<String, Mouth> all = new HashMap<>(mouths);
		all.put(action, new Mouth(low, lowAhead, high, highAhead));
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, Map.copyOf(all), grub, breath, grip);
	}

	/** This shape of a swimmer that feeds off the bed, with its mouth {@code grub} below its feet; above them if negative. */
	public BodyShape grubbing(float grub) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** This shape of a diver that holds its breath for {@code breath} ticks; the game's own air supply without. */
	public BodyShape breathing(int breath) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** This shape of a climber that lies on the bark like this. */
	public BodyShape climbing(Grip grip) {
		return new BodyShape(length, side, height, parts, holdHeights, holdParts, waterline, youngWaterline, belly, strike, kick, wings,
				endurance, mouths, grub, breath, grip);
	}

	/** How it lies on the bark at scale 1; null for an animal that does not climb. */
	public @Nullable Grip grip() {
		return grip;
	}

	/** Where its mouth is while {@code action} holds, at scale 1; null for one that is no measured feed. */
	public @Nullable Mouth mouth(String action) {
		return mouths.get(action);
	}

	/**
	 * At each end of a body that overhangs the box by at least {@link #MIN_OVERHANG}, a part as wide and high as the
	 * box from the end back to the box, so no gap is left on a body longer than three boxes; a copy of the box where
	 * the overhang is shorter than its side. Else none.
	 */
	private static List<PlayData.HitPart> derivedParts(float length, float side, float height) {
		float overhang = (length - side) / 2.0F;
		if (overhang < MIN_OVERHANG) {
			return List.of();
		}
		float partLength = Math.max(overhang, side);
		float along = (length - partLength) / 2.0F;
		return List.of(new PlayData.HitPart("head", along, 0.0F, height, side, partLength),
				new PlayData.HitPart("rump", -along, 0.0F, height, side, partLength));
	}

	/** The body's length on the card. */
	float length() {
		return length;
	}

	/** The side of the collision box, for the entity type's width. */
	public float side() {
		return side;
	}

	/** The height standing, for the entity type's height. */
	public float height() {
		return height;
	}

	/** From the feet of a grown or a young one up to the water when it floats, standing at scale 1. */
	public float waterline(boolean young) {
		return young ? youngWaterline : waterline;
	}

	/** From a wader's feet up to its belly, standing at scale 1; NaN for any other animal. */
	public float belly() {
		return belly;
	}

	/** From its middle to what its strike meets, its travel included, at scale 1. */
	public float strike() {
		return strike;
	}

	/** From the feet of a swimmer down to its mouth as it feeds off the bed, at scale 1; NaN for any other animal. */
	public float grub() {
		return grub;
	}

	/** How many ticks it holds its breath under water. */
	public int breath() {
		return breath;
	}

	/** From its middle back to what its strike behind it meets, at scale 1. */
	public float kick() {
		return kick;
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

	/** Whether {@code action} gives any part its own place while it holds. */
	public boolean movesParts(String action) {
		return holdParts.containsKey(action);
	}

	/** The parts, as they lie standing, of a mob on a surface whose ground there has its middle at {@code ground}. */
	List<AABB> place(Surface surface, Vec3 ground, double scale) {
		Vec3 ahead = surface.heading().getUnitVec3(), up = surface.out().getUnitVec3(), across = ahead.cross(up);
		return parts.stream().map(part -> {
			Vec3 middle = ground.add(ahead.scale(part.along() * scale));
			Vec3 half = ahead.scale(part.length() * scale / 2).add(across.scale(part.width() * scale / 2));
			return new AABB(middle.subtract(half).add(up.scale(part.bottom() * scale)),
					middle.add(half).add(up.scale(part.top() * scale)));
		}).toList();
	}

	/** {@code place(x, y, z, yaw, scale, boxHeight, null)}: the parts with no action holding that moves one. */
	public List<AABB> place(double x, double y, double z, float yaw, double scale, double boxHeight) {
		return place(x, y, z, yaw, scale, boxHeight, null);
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
	 * unless given their own held position. A part stops at the ground and keeps at least {@link #MIN_HEIGHT}; the derived
	 * copies stay as high as the box.
	 *
	 * <p>While {@code holding} (an action, or null) holds, a part it gives a place to lies there instead, as written:
	 * not lowered with the box.
	 */
	public List<AABB> place(double x, double y, double z, float yaw, double scale, double boxHeight,
			@Nullable String holding) {
		Map<String, PlayData.HitPart> held = holding == null ? Map.of() : holdParts.getOrDefault(holding, Map.of());
		double radians = Math.toRadians(yaw);
		double forwardX = -Math.sin(radians);
		double forwardZ = Math.cos(radians);
		boolean lengthOnZ = Math.abs(forwardZ) >= Math.abs(forwardX);
		double drop = height * scale - boxHeight;
		return parts.stream().map(standing -> {
			PlayData.HitPart part = held.getOrDefault(standing.name(), standing);
			double lower = part == standing ? drop : 0.0;
			double cx = x + forwardX * part.along() * scale;
			double cz = z + forwardZ * part.along() * scale;
			double halfX = (lengthOnZ ? part.width() : part.length()) * scale / 2.0;
			double halfZ = (lengthOnZ ? part.length() : part.width()) * scale / 2.0;
			double bottom = Math.max(0.0, part.bottom() * scale - lower);
			double top = Math.max(part.top() * scale - lower, MIN_HEIGHT * scale);
			return new AABB(cx - halfX, y + bottom, cz - halfZ, cx + halfX, y + top, cz + halfZ);
		}).toList();
	}
}
