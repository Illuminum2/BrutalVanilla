package brutalvanilla.kit;

import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Its place round food that several eat of, a kill or a carcass: a comer whose side of it is taken goes round to the
 * nearest side with room for its body, and from there straight in. Finding none, or not getting there, it eats where it is.
 */
final class MealPlace {
	/** Blocks from the food within which it looks for its side. */
	private static final double NEAR = 5;
	/** Blocks from the food at which those stand that eat of it, about {@link PredatorFeed#AT_FOOD}; a hunter's own is {@link KillStand}'s. */
	private static final double STANDS = 1.3;
	/** Blocks it leaves between its side and the next, and behind the hindquarters of one it goes round. */
	private static final double BETWEEN = 0.2, BEHIND = 0.5;
	/** Degrees between the sides it tries, and the most it goes round in one straight line. */
	private static final int SIDES = 15, ARC = 45;
	/** Ticks it goes round at most. Provisional. */
	private static final int PATIENCE = 160;

	private final AnimatedMob mob;
	private int left = PATIENCE;

	MealPlace(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Each tick on its way to the food: true while it goes round it, so it neither eats nor walks in yet. */
	boolean goesRound(Vec3 food, float speed) {
		// A scavenger must enter claim range before circling. Otherwise the detour
		// keeps a heavier arrival outside the distance at which the holder gives way.
		if (mob.position().distanceTo(food) > FoodSignal.GIVES_WAY) {
			left = PATIENCE;
			return false;
		}
		return goesRound(food, STANDS, speed);
	}

	/** The same for one that stands so many blocks from the food. */
	boolean goesRound(Vec3 food, double stands, float speed) {
		double away = Math.hypot(mob.getX() - food.x, mob.getZ() - food.z);
		if (away > NEAR) {
			left = PATIENCE;
			return false;
		}
		if (left == 0 || Math.abs(mob.getY() - food.y) > mob.maxUpStep()) {
			return false;
		}
		float side = side(food, mob.position());
		Float free = free(food, side, stands);
		if (free == null || free == side) {
			return false;
		}
		left--;
		if (mob.thinks() || !mob.isMoving()) {
			double round = Math.max(away, stands + mob.bodyLength() / 2 + BEHIND);
			Vec3 to = at(food, side + Mth.clamp(Mth.wrapDegrees(free - side), -ARC, ARC), round);
			if (!open(to) || !StraightWay.safe(mob, to)) {
				left = 0;
				return false;
			}
			mob.move(to, speed);
		}
		return true;
	}

	/** The free side nearest to this one, itself if it is; null with none. */
	private @Nullable Float free(Vec3 food, float side, double stands) {
		List<AnimatedMob> eating = mob.level().getEntitiesOfClass(AnimatedMob.class,
				AABB.ofSize(food, 2 * NEAR, 4, 2 * NEAR), o -> o != mob && (o.action() != null || o.hasWaiting())
						&& Math.hypot(o.getX() - food.x, o.getZ() - food.z) <= Math.max(STANDS + 0.5, o.bodyLength() / 2 + 1));
		for (int turn = 0; turn <= 180; turn += SIDES) {
			for (int way : new int[] {1, -1}) {
				float at = side + way * turn;
				if (eating.stream().allMatch(o -> Math.abs(Mth.wrapDegrees(side(food, o.position()) - at)) >= apart(o))
						&& (turn == 0 || open(at(food, at, stands)))) {
					return at;
				}
			}
		}
		return null;
	}

	/**
	 * Degrees round the food between this animal and that one that keep their sides apart, the same on every side of a long
	 * carcass: a side that is free as it goes round is still free as it goes in.
	 */
	private double apart(AnimatedMob other) {
		double between = (mob.getBbWidth() + other.getBbWidth()) / 2 + BETWEEN;
		return Math.toDegrees(2 * Math.asin(Math.min(1, between / 2 / STANDS)));
	}

	/** Whether it can go straight there and stand there. */
	private boolean open(Vec3 to) {
		return StraightWay.safe(mob, to)
				&& mob.level().noBlockCollision(mob, mob.getBoundingBox().move(to.subtract(mob.position())).deflate(0.05).move(0, 0.1, 0));
	}

	private static float side(Vec3 food, Vec3 of) {
		return (float) Math.toDegrees(Mth.atan2(of.z - food.z, of.x - food.x));
	}

	private Vec3 at(Vec3 food, double side, double away) {
		double angle = Math.toRadians(side);
		return new Vec3(food.x + away * Math.cos(angle), mob.getY(), food.z + away * Math.sin(angle));
	}
}
