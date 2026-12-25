package brutalvanilla.terrain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The place of one of a herd that stands against a threat: five grown ones or more in a ring, fewer in an arc towards the
 * threat, all with their heads outward and the young behind them in the middle. Each keeps its order about the middle, so
 * that no ways cross, and one that stands in the ring already is told to stay. All reckon the same from where they stand,
 * so nothing is told between them. It reads no block.
 *
 * @param outX  the direction it faces there, a unit vector
 * @param away  whether it stands past the front, and so looks outward and not at the threat
 */
public record HerdRing(double x, double z, double outX, double outZ, boolean away) {
	/** The fewest grown ones that close a ring, and the angle between two of an arc. */
	private static final int CLOSED = 5;
	private static final double ARC = Math.toRadians(60);
	/** Room between two in the ring, as a share of their width, and round the young in the middle, in blocks. */
	private static final double ROOM = 1.3, YOUNG_ROOM = 1.5;
	/** How far apart the young stand in the middle. */
	private static final double HUDDLE = 0.8;
	/** The cosine of the angle from the threat's direction up to which one stands at the front. */
	private static final double FRONT = 0.45;

	/** One of the herd where it stands now. */
	public record Member(double x, double z, double width, boolean young) {}

	/** The place of the {@code own}th of the herd; null for one alone. */
	public static @Nullable HerdRing place(List<Member> herd, int own, double threatX, double threatZ) {
		List<Member> grown = new ArrayList<>(herd.stream().filter(member -> !member.young).toList());
		if (herd.size() < 2 || grown.isEmpty()) {
			return null;
		}
		double x = grown.stream().mapToDouble(Member::x).average().orElseThrow();
		double z = grown.stream().mapToDouble(Member::z).average().orElseThrow();
		double toThreat = Math.atan2(threatZ - z, threatX - x);
		double width = grown.stream().mapToDouble(Member::width).max().orElseThrow();
		int size = grown.size();
		boolean ring = size >= CLOSED;
		double step = ring ? 2 * Math.PI / size : ARC;
		// Side by side at the hindquarters, which are the inner end, half a length of about twice the width further in.
		double radius = Math.max(ROOM * width / step, herd.size() > size ? YOUNG_ROOM : 0) + width;
		double middleX = x, middleZ = z;
		if (!ring) {
			// The middle of an arc's places lies before its centre: without this it would walk at the threat for ever.
			double before = 0;
			for (int i = 0; i < size; i++) {
				before += radius * Math.cos((i - (size - 1) / 2.0) * step) / size;
			}
			middleX -= before * Math.cos(toThreat);
			middleZ -= before * Math.sin(toThreat);
		}
		Member me = herd.get(own);
		if (me.young) {
			int nth = (int) herd.subList(0, own).stream().filter(Member::young).count();
			int young = herd.size() - size;
			double at = toThreat + 2 * Math.PI * nth / young, off = young == 1 ? 0 : HUDDLE;
			return new HerdRing(middleX + off * Math.cos(at), middleZ + off * Math.sin(at), Math.cos(toThreat),
					Math.sin(toThreat), false);
		}
		double fromX = middleX, fromZ = middleZ;
		grown.sort(Comparator.comparingDouble(member -> turn(Math.atan2(member.z - fromZ, member.x - fromX) - toThreat)));
		double first = toThreat - (size - 1) / 2.0 * step;
		if (ring) {
			// Turned so that all together have the shortest way.
			double sin = 0, cos = 0;
			for (int i = 0; i < size; i++) {
				double off = Math.atan2(grown.get(i).z - middleZ, grown.get(i).x - middleX) - i * step;
				sin += Math.sin(off);
				cos += Math.cos(off);
			}
			first = Math.atan2(sin, cos);
		}
		double at = first + grown.indexOf(me) * step;
		return new HerdRing(middleX + radius * Math.cos(at), middleZ + radius * Math.sin(at), Math.cos(at), Math.sin(at),
				Math.cos(at - toThreat) < FRONT);
	}

	/** An angle within half a turn to either side. */
	private static double turn(double angle) {
		return Math.atan2(Math.sin(angle), Math.cos(angle));
	}
}
