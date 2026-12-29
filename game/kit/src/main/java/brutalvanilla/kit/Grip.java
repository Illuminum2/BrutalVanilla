package brutalvanilla.kit;

import net.minecraft.util.Mth;

/**
 * How a climber lies on the bark, in blocks, measured on its model in its gait there ({@code tools/body_heights.py},
 * {@code grip}), and from that how it slides over the edge of what it climbs.
 *
 * @param underside its underside above its paws
 * @param chest     the front end of its underside ahead of its middle
 * @param hips      the rear end of its underside behind its middle
 */
public record Grip(float underside, float chest, float hips, Leg front, Leg hind) {
	/**
	 * A leg.
	 *
	 * @param ahead  its joint ahead of the middle of the body
	 * @param height its joint above the paws
	 * @param length from the joint to the paw
	 */
	public record Leg(float ahead, float height, float length) {
	}

	/**
	 * A body on its way over an edge.
	 *
	 * @param turned radians it has turned, from 0 on the first face to a right angle on the second
	 * @param sunk   blocks its underside is nearer to the edge than its legs hold it on a face
	 * @param front  radians its front legs reach further ahead than in their gait
	 * @param hind   radians its hind legs reach further back than in their gait
	 */
	public record Over(double turned, double sunk, double front, double hind) {
	}

	private static final double RIGHT_ANGLE = Math.PI / 2;
	/** The furthest back under its body a leg swings for a hold, in radians. Provisional, by eye. */
	private static final double UNDER = Math.PI / 3;
	/** The share of a half body at least that it takes to lie down before the edge and to rise past it. */
	private static final double EASE = 0.1;

	/** The same body at another size. */
	Grip scaled(float by) {
		return new Grip(underside * by, chest * by, hips * by, new Leg(front.ahead * by, front.height * by, front.length * by),
				new Leg(hind.ahead * by, hind.height * by, hind.length * by));
	}

	/**
	 * Over an outer edge that is so many blocks ahead of its middle: it lies down on its underside as its head goes past,
	 * turns while the edge passes from the chest to the hips, always touching them, and rises onto its paws again.
	 *
	 * @param half half its length: how far before and past the edge it lies as on any face
	 */
	Over over(double edge, double half) {
		double chest = Math.min(this.chest, half * (1 - EASE)), hips = Math.min(this.hips, half * (1 - EASE));
		double turned = RIGHT_ANGLE * smooth((chest - edge) / (chest + hips));
		double lies = edge > 0 ? smooth((half - edge) / (half - chest)) : smooth((half + edge) / (half - hips));
		double sunk = lies * underside;
		return new Over(turned, sunk, lies * reach(front, edge, turned, sunk, true), lies * reach(hind, edge, turned, sunk, false));
	}

	private static double smooth(double share) {
		return Mth.smoothstep((float) Mth.clamp(share, 0, 1));
	}

	/** Radians a leg turns outwards along the body so that its paw comes down on the first bark there is under it. */
	private static double reach(Leg leg, double edge, double turned, double sunk, boolean front) {
		// Its joint from the edge: past it along the first face, and in through that face.
		double along = leg.ahead - edge, above = leg.height - sunk;
		double past = along * Math.cos(turned) + above * Math.sin(turned);
		double in = along * Math.sin(turned) - above * Math.cos(turned);
		// Directions as angles from "past" to "in": straight ahead is at `turned`, the bark is behind both faces.
		double behindFirst = Math.asin(Mth.clamp(-in / leg.length, -1, 1));
		double behindSecond = Math.acos(Mth.clamp(-past / leg.length, -1, 1));
		double first = Math.max(behindFirst, behindSecond), last = Math.min(Math.PI - behindFirst, 2 * Math.PI - behindSecond);
		double hold = first > last ? Math.atan2(Math.max(0, -in), Math.min(0, -past)) : front ? first : last;
		double out = front ? turned + RIGHT_ANGLE - hold : hold - turned - RIGHT_ANGLE;
		return Mth.clamp(out, -UNDER, RIGHT_ANGLE) - Math.acos(Math.min(1, leg.height / leg.length));
	}
}
