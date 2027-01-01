package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Sweep;
import brutalvanilla.kit.GroundPlan.Tip;
import net.minecraft.world.phys.Vec3;

/** First touch of a turning, extending front and a translating axis-aligned box. Times are fractions of one tick. */
record StrikeSweep(double yaw, double turn, Front before, Front after) {
	static StrikeSweep of(float from, float to, Sweep sweep, double scale, double lift) {
		return new StrikeSweep(Math.toRadians(from), Math.toRadians(Math.IEEEremainder(to - from, 360)),
				Front.of(sweep.before(), scale, lift), Front.of(sweep.hit(), scale, lift));
	}

	double first(Vec3 from, Vec3 to, double halfX, double height, double halfZ) {
		return new Crossing(this, from, to, halfX, height, halfZ).first(false);
	}

	boolean blocked(Vec3 from, Vec3 to, double halfX, double height, double halfZ) {
		return new Crossing(this, from, to, halfX, height, halfZ).first(true) >= 0;
	}

	/** Earlier solids stop the full front. For an existing overlap, ignore a wall behind the target. */
	StrikeSweep lane(double touch, Vec3 target) {
		double limit = touch == 0 ? Math.max(0, -target.x * Math.sin(yaw) + target.z * Math.cos(yaw))
				: Double.POSITIVE_INFINITY;
		return new StrikeSweep(yaw, turn * touch, before.toShoulder(limit), before.interpolate(after, touch).toShoulder(limit));
	}

	double cornerError() {
		double reach = Math.max(before.far, after.far) + Math.max(before.width, after.width);
		double growth = Math.max(Math.abs(after.far - before.far), Math.abs(after.near - before.near))
				+ Math.abs(after.width - before.width);
		return error(reach, growth);
	}

	// A corner p rotating through angle w traces R(w*t) p(t). Its second derivative has length at most
	// w² |p| + 2 |w| |p'|. A chord misses the curve by at most 1/8 of that bound times the interval length².
	private double error(double radius, double travel) {
		return Math.abs(turn) * (Math.abs(turn) * radius + 2 * travel) / 8;
	}

	record Front(double near, double far, double width, double bottom, double top) {
		static Front of(Tip tip, double scale, double lift) {
			return new Front(tip.near() * scale, tip.far() * scale, tip.halfWidth() * scale,
					lift + tip.bottom() * scale, lift + tip.top() * scale);
		}

		Front toShoulder(double limit) {
			return new Front(0, Math.min(far, limit), width, bottom, top);
		}

		Front interpolate(Front end, double t) {
			return new Front(near + (end.near - near) * t, far + (end.far - far) * t, width + (end.width - width) * t,
					bottom + (end.bottom - bottom) * t, top + (end.top - top) * t);
		}

		double high(double along, double side) {
			return along * (along < 0 ? near : far) + Math.abs(side) * width;
		}
	}

	/** Overlap on the front axes, world axes and height. Both signs of each separating axis must pass. */
	private record Overlap(double near, double far, double left, double right, double west, double east,
			double north, double south, double bottom, double top) {
		boolean touches() {
			return near >= 0 && far >= 0 && left >= 0 && right >= 0 && west >= 0 && east >= 0
					&& north >= 0 && south >= 0 && bottom >= 0 && top >= 0;
		}

		Interval possible(Overlap end, double error) {
			var interval = new Interval();
			interval.positive(near + error, end.near + error);
			interval.positive(far + error, end.far + error);
			interval.positive(left + error, end.left + error);
			interval.positive(right + error, end.right + error);
			interval.positive(west + error, end.west + error);
			interval.positive(east + error, end.east + error);
			interval.positive(north + error, end.north + error);
			interval.positive(south + error, end.south + error);
			interval.positive(bottom, end.bottom);
			interval.positive(top, end.top);
			return interval;
		}
	}

	private static final class Crossing {
		private final StrikeSweep path;
		private final Vec3 from, to;
		private final double halfX, height, halfZ, error;

		// Limit work on nearly tangent turns. Unresolved intervals can veto a hit but never award one.
		private int remaining = 128;

		Crossing(StrikeSweep path, Vec3 from, Vec3 to, double halfX, double height, double halfZ) {
			this.path = path;
			this.from = from;
			this.to = to;
			this.halfX = halfX;
			this.height = height;
			this.halfZ = halfZ;

			// In the front's axes the *other* corners rotate. A maximum over corners obeys the same upper bound.
			double radius = Math.max(Math.abs(from.x), Math.abs(to.x)) + Math.max(Math.abs(from.z), Math.abs(to.z))
					+ halfX + halfZ;
			double travel = Math.abs(to.x - from.x) + Math.abs(to.z - from.z);
			error = Math.max(path.cornerError(), path.error(radius, travel));
		}

		private Overlap sample(double t) {
			Front front = path.before.interpolate(path.after, t);
			Vec3 point = from.lerp(to, t);
			double angle = path.yaw + path.turn * t;
			double x = -Math.sin(angle), z = Math.cos(angle);
			double along = point.x * x + point.z * z, side = point.z * x - point.x * z;
			double depth = Math.abs(x) * halfX + Math.abs(z) * halfZ;
			double width = Math.abs(z) * halfX + Math.abs(x) * halfZ + front.width;
			return new Overlap(along + depth - front.near, front.far + depth - along, width + side, width - side,
					front.high(-x, z) + halfX + point.x, front.high(x, z) + halfX - point.x,
					front.high(-z, x) + halfZ + point.z, front.high(z, x) + halfZ - point.z,
					point.y + height - front.bottom, front.top - point.y);
		}

		double first(boolean solid) {
			return first(0, sample(0), 1, sample(1), solid);
		}

		private double first(double lo, Overlap a, double hi, Overlap b, boolean solid) {
			if (a.touches()) {
				return lo;
			}
			double length = hi - lo;
			Interval interval = a.possible(b, error * length * length);
			if (interval.from > interval.to) {
				return -1;
			}
			// With fixed heading all ten distances are linear. On a turn the bound only excludes times.
			if (path.turn == 0) {
				return interval.from;
			}
			if (--remaining <= 0) {
				return solid ? lo : -1;
			}
			if (length <= 0x1.0p-22) {
				double t = lo + length * (interval.from + interval.to) / 2;
				if (sample(t).touches()) {
					return t;
				}
				return b.touches() ? hi : solid ? lo : -1;
			}
			double mid = (lo + hi) / 2;
			Overlap centre = sample(mid);
			double early = first(lo, a, mid, centre, solid);
			return early >= 0 ? early : first(mid, centre, hi, b, solid);
		}
	}

	private static final class Interval {
		double from, to = 1;

		/** Intersect with the part of [0,1] where a linearly changing separation is non-negative. */
		void positive(double start, double end) {
			if (start < 0 && end < 0) {
				to = -1;
			} else if (start < 0) {
				from = Math.max(from, start / (start - end));
			} else if (end < 0) {
				to = Math.min(to, start / (start - end));
			}
		}
	}
}
