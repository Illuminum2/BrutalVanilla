package brutalvanilla.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How a bird whose plan has no water gets out of some that comes over its head, before anything else it does: it swims to
 * the nearest land as every animal does ({@link GroundCrossing}), and with none it gets up on it takes off from the water
 * now and then. Water it can stand in with its head out it is left to.
 */
final class OutOfWater {
	/** Blocks per second it swims at least: at the pace that some walk on land it would take minutes to a shore (estimate). */
	private static final float PADDLES = 1;
	/** Blocks per tick it goes up at while it runs over the water for its speed (estimate). */
	private static final double PATTERS = 0.15;
	/** Ticks it swims before it tries its wings, long enough to a shore near by, and those it tries them for (estimates). */
	private static final int SWIMS = 20 * Wings.SECOND, FLIES = 15 * Wings.SECOND;
	/** Blocks ahead and over all round it that it takes off towards, and those above the water at which it is out of it. */
	private static final double OFF = 16, OVER = 8, CLEAR = 3;

	private final AnimatedMob mob;
	private final GroundCrossing crossing;
	private final double speed;
	private boolean on;
	private int swum;
	/** Where it takes off from and towards; null while it swims. */
	private @Nullable Vec3 from, off;

	/**
	 * @param walk  blocks per second on the ground
	 * @param speed blocks per second it flies off at
	 */
	OutOfWater(AnimatedMob mob, float walk, double speed) {
		this.mob = mob;
		this.speed = speed;
		crossing = new GroundCrossing(new GroundPlan.Crossing("swim_ashore", "walk", Math.max(walk, PADDLES)), mob, walk);
	}

	/** Whether it is under water, or on its feet or afloat in some that is over its head. */
	boolean isDue() {
		return mob.isEyeInFluid(FluidTags.WATER)
				|| !mob.wings().aloft() && mob.isInWater() && overHead(mob, mob.blockPosition());
	}

	/** Whether it is getting out now. */
	boolean isOn() {
		return on;
	}

	String name() {
		return crossing.name();
	}

	void begin() {
		on = true;
		swum = 0;
		off = null;
	}

	/** Each tick from {@link #begin} on: whether it is still getting out. */
	boolean tick() {
		swum++;
		if (off == null && swum > SWIMS && !mob.isEyeInFluid(FluidTags.WATER)) {
			from = mob.position();
			Vec3 ahead = from.add(Vec3.directionFromRotation(0, mob.getYRot()).scale(OFF));
			off = new Vec3(ahead.x, mob.wings().highestAround() + OVER, ahead.z);
		}
		if (off != null) {
			if (swum <= SWIMS + FLIES) {
				return takesOff();
			}
			// Nothing to fly up into, as under a low roof: it swims on.
			mob.wings().stop();
			begin();
		}
		boolean breathes = crossing.comesUp(false);
		on = crossing.tick(true) || breathes;
		return on;
	}

	/**
	 * Its leap alone does not give a heavy one the speed it needs to stay up: as over the ground it runs on, here over the
	 * water. It has its wings until it is well above.
	 */
	private boolean takesOff() {
		Wings wings = mob.wings();
		wings.circle(off, wings.soarRadius(), speed, Wings.HARD);
		if (!wings.aloft()) {
			// It would sink while it gets ready to leap.
			crossing.tick(false);
		} else if (mob.isInWater()) {
			Vec3 now = mob.getDeltaMovement();
			mob.setDeltaMovement(now.x, Math.max(now.y, PATTERS), now.z);
		}
		on = !wings.aloft() || mob.getY() < from.y + CLEAR;
		return on;
	}

	/**
	 * Whether water there comes over its eyes as it stands on the bottom.
	 *
	 * @param feet the block of its feet: in the water, or in the air right above it
	 */
	static boolean overHead(AnimatedMob mob, BlockPos feet) {
		Level level = mob.level();
		BlockPos top = Wading.water(level, feet) || Wading.top(level, feet) > 0 ? feet : feet.below();
		if (!Wading.water(level, top)) {
			return false;
		}
		BlockPos bottom = top;
		while (Wading.water(level, top.above()) && !SwimDriver.falling(level, top.above())) {
			top = top.above();
		}
		double least = top.getY() + level.getFluidState(top).getHeight(level, top) - mob.getEyeHeight();
		while (bottom.getY() >= least && Wading.top(level, bottom) == 0 && Wading.water(level, bottom.below())) {
			bottom = bottom.below();
		}
		return bottom.getY() + Wading.top(level, bottom) < least;
	}
}
