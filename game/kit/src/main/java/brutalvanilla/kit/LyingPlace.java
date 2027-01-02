package brutalvanilla.kit;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Whether a body has no water under any of its length where it lies down, and which way it lies for that. The game moves
 * an animal by a square box as wide as it is, so a long one ended up with half of itself over the water. Asked where a
 * place is chosen, not each tick: at most some 100 blocks are read for a body of 4 blocks.
 */
final class LyingPlace {
	/** Blocks at each end that may stick out: a muzzle or a rump over the edge looks right. Provisional. */
	static final double ENDS = 0.3;
	/** Blocks beyond its own length within which it lies by the water. Provisional. */
	private static final double BY_WATER = 0.2;
	/** The ways it may lie, as turns from the one it likes best. */
	private static final int[] TURNS = {0, 45, -45, 90, -90, 135, -135, 180};
	private static final int SIDES = 8;
	/** Provisional: degrees a tick it turns before it lies down. */
	private static final float TURN = 6;

	private final AnimatedMob mob;
	/** The way it turns to before it lies down, null while it does not. */
	private @Nullable Float to;

	LyingPlace(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Whether it must turn first to lie on dry ground here, the way it likes or the nearest to it; with none it lies as it is. */
	boolean turnsFirst(float likes) {
		Float way = way(mob, mob.position(), likes);
		to = way == null || Math.abs(Mth.wrapDegrees(way - mob.getYRot())) <= TURN ? null : way;
		return to != null;
	}

	/** Each tick it is free: turns on to that way; false once it is there. */
	boolean turns() {
		if (to == null) {
			return false;
		}
		float off = Mth.wrapDegrees(to - mob.getYRot());
		mob.setYRot(mob.getYRot() + Mth.clamp(off, -TURN, TURN));
		mob.setYBodyRot(mob.getYRot());
		if (Math.abs(off) <= TURN) {
			to = null;
		}
		return true;
	}

	void stop() {
		to = null;
	}

	/** The way nearest to {@code likes}, in degrees, in which all of it lies on dry ground at these feet; null with none. */
	static @Nullable Float way(AnimatedMob mob, Vec3 feet, float likes) {
		return way(mob, feet, likes, 0);
	}

	/** When facing food, turning to any other dry heading would put it out of reach. */
	static boolean dryFacing(AnimatedMob mob, Vec3 feet, float yaw) {
		return loaded(mob, feet, 0) && holds(mob, feet, yaw, 0, mob.groundActions != null);
	}

	private static boolean loaded(AnimatedMob mob, Vec3 feet, double spare) {
		return mob.groundActions == null || mob.groundActions.corridor(feet, feet,
				Math.hypot(mob.bodyLength() / 2 + spare, mob.getBbWidth() / 2 + spare));
	}

	/** The same with this many blocks to spare on all sides, for one that may stop so far from these feet. */
	static @Nullable Float way(AnimatedMob mob, Vec3 feet, float likes, double spare) {
		if (!loaded(mob, feet, spare)) {
			return null;
		}
		for (int turn : TURNS) {
			if (holds(mob, feet, likes + turn, spare, false)) {
				return Mth.wrapDegrees(likes + turn);
			}
		}
		return null;
	}

	/** Whether all of it, and {@code spare} blocks round it, is over dry ground at these feet, turned this way. */
	private static boolean holds(AnimatedMob mob, Vec3 feet, float yaw, double spare, boolean needsFloor) {
		double half = Math.max(0, mob.bodyLength() / 2 - ENDS) + spare;
		double side = mob.getBbWidth() / 2 + spare;
		Vec3 ahead = Vec3.directionFromRotation(0, yaw);
		int steps = Math.max(1, Mth.ceil(2 * half));
		for (int i = 0; i <= steps; i++) {
			double along = half * (2.0 * i / steps - 1);
			for (int s = -1; s <= 1; s += 2) {
				if (!dry(mob.level(), BlockPos.containing(feet.x + ahead.x * along - ahead.z * side * s, feet.y + 0.1,
						feet.z + ahead.z * along + ahead.x * side * s), needsFloor)) {
					return false;
				}
			}
		}
		return true;
	}

	/** For a measured bite the flank must have a floor, not merely an absence of water. */
	private static boolean dry(Level level, BlockPos at, boolean needsFloor) {
		for (int down = 0; down <= 2; down++) {
			BlockPos pos = at.below(down);
			if (water(level, pos)) {
				return false;
			}
			if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
				return !needsFloor || down <= 1;
			}
		}
		return !needsFloor;
	}

	/** The way with its head to the land, away from the water beside it; as it stands with none beside it. */
	static float inland(AnimatedMob mob, Vec3 feet) {
		Vec3 water = beside(mob, feet);
		return water.horizontalDistance() < 0.01 ? mob.getYRot()
				: (float) (Mth.atan2(-water.z, -water.x) * Mth.RAD_TO_DEG) - 90;
	}

	/** Whether it is by the water there, so that it slides in at once. */
	static boolean byWater(AnimatedMob mob, Vec3 feet) {
		return beside(mob, feet).horizontalDistance() >= 0.01;
	}

	/** Whether such a block lies between these feet and water beside its length there. */
	static boolean behind(AnimatedMob mob, Vec3 feet, Predicate<BlockPos> bank) {
		int reach = reach(mob);
		for (int i = 0; i < SIDES; i++) {
			Vec3 to = Vec3.directionFromRotation(0, i * 360.0F / SIDES);
			boolean passed = false;
			for (int blocks = 1; blocks <= reach; blocks++) {
				BlockPos pos = BlockPos.containing(feet.x + to.x * blocks, feet.y + 0.1, feet.z + to.z * blocks);
				if (water(mob.level(), pos) || water(mob.level(), pos.below())) {
					if (passed) {
						return true;
					}
					break;
				}
				passed |= bank.test(pos);
			}
		}
		return false;
	}

	/** Blocks from its middle within which water is beside it. */
	private static int reach(AnimatedMob mob) {
		return Mth.ceil(mob.bodyLength() / 2 + BY_WATER);
	}

	/** The sum of the directions in which water lies beside its length there. */
	private static Vec3 beside(AnimatedMob mob, Vec3 feet) {
		Vec3 sum = Vec3.ZERO;
		int reach = reach(mob);
		for (int i = 0; i < SIDES; i++) {
			Vec3 to = Vec3.directionFromRotation(0, i * 360.0F / SIDES);
			for (int blocks = 1; blocks <= reach; blocks++) {
				BlockPos pos = BlockPos.containing(feet.x + to.x * blocks, feet.y + 0.1, feet.z + to.z * blocks);
				if (water(mob.level(), pos) || water(mob.level(), pos.below())) {
					// The nearer the water, the more it counts, so a corner of it does not turn the animal round.
					sum = sum.add(to.scale(1.0 / blocks));
					break;
				}
			}
		}
		return sum;
	}

	private static boolean water(Level level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}
}
