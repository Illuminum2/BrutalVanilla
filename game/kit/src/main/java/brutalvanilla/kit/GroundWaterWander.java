package brutalvanilla.kit;

import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import java.util.Random;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A second wander kept to water and shallows (the hippo's {@code day_in_water}, #385): at its hours an idle animal
 * walks to water in reach and swims about there, afloat, within its range of where it went in. Outside its hours, or
 * while {@link GroundRoutine} wants it ashore, {@link GroundCrossing} swims it to land as any animal in water. One that
 * does not {@link Plan#goes} there by itself (the gull's {@code float}) only stays in water it got into.
 * shortcut: it swims in straight lines where its whole body has room, so it does not find its way round an island or a
 * bend.
 */
public final class GroundWaterWander {
	private static final int SECOND = 20;
	/** Blocks across that one swim goes at most. */
	private static final int STEP = 5;
	/** Blocks its range is kept short by, so that the bank it came from stays within the crossing's look for land. */
	private static final int MARGIN = 2;
	/** Blocks between two looks along its line; at a whole block it misses a corner. */
	private static final double LOOK = 0.2;

	/**
	 * {@code speed} in blocks per second ({@code profile.moves.swim}); {@code when}: the times of day it is there.
	 * {@code goes}: whether it walks to water for it.
	 */
	public record Plan(String name, String gait, float speed, double range, Gate when, boolean goes) {
		public Plan(String name, String gait, float speed, double range, Gate when) {
			this(name, gait, speed, range, when, true);
		}
	}

	private final Plan plan;
	private final AnimatedMob mob;
	private final Random random;
	private boolean holds;
	private boolean swimming;
	private boolean going;
	/** Where it went in; null out of the water. */
	private @Nullable Vec3 home;
	private @Nullable Vec3 to;
	private int nextSwim;

	GroundWaterWander(Plan plan, AnimatedMob mob, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.random = random;
	}

	String name() {
		return plan.name();
	}

	String gait() {
		return plan.gait();
	}

	double range() {
		return plan.range();
	}

	/** Whether it is to be in water now: {@link GroundCrossing} then does not swim it to land. */
	boolean holds() {
		return holds;
	}

	/** Whether it is to walk to water now. */
	boolean goes() {
		return holds && plan.goes();
	}

	/** Whether it swims about now. */
	boolean swimming() {
		return swimming;
	}

	/** Whether the walk it is on is the one to its water. */
	boolean going() {
		return going;
	}

	String reason() {
		return to == null ? "still in its water" : "swimming about in its water";
	}

	/**
	 * One tick, before the crossing's: true while it swims about, which then owns its movement.
	 *
	 * @param ashore whether something on land comes first
	 * @param idle   whether nothing else owns it now
	 */
	boolean tick(Phase now, boolean ashore, boolean idle) {
		Level level = mob.level();
		holds = plan.when().open(now) && !ashore;
		// Afloat it bobs at the surface, so the game's isInWater flickers.
		boolean under = !mob.onGround() && water(level, mob.blockPosition().below());
		if (!mob.isInWater() && !under) {
			home = null;
			to = null;
			swimming = false;
			going &= holds && !mob.getNavigation().isDone();
			return false;
		}
		going = false;
		swimming = holds && idle;
		if (!swimming) {
			to = null;
			return false;
		}
		mob.getNavigation().stop();
		Vec3 here = mob.position();
		if (home == null) {
			home = here;
		}
		double surface = SwimDriver.surface(level, mob.isInWater() ? here : here.add(0, -1, 0));
		if (to != null && (Math.hypot(to.x - here.x, to.z - here.z) < 0.5 || mob.tickCount >= nextSwim)) {
			to = null;
			nextSwim = mob.tickCount + random.nextInt(2, 7) * SECOND;
		} else if (to == null && mob.tickCount >= nextSwim) {
			to = target(level, surface);
			nextSwim = mob.tickCount + (to == null ? 1 : 10) * SECOND;
		}
		double dx = to == null ? 0 : to.x - here.x;
		double dz = to == null ? 0 : to.z - here.z;
		double rise = surface - SwimDriver.draught(mob) - mob.getY();
		mob.setDeltaMovement(GroundCrossing.velocity(dx, dz, rise, false, false, plan.speed()));
		if (Math.hypot(dx, dz) > 1e-6) {
			GroundCrossing.head(mob, dx, dz);
		}
		return true;
	}

	/** Whether this is water open to the air, that it may walk to. */
	boolean surfaceAt(BlockPos pos) {
		Level level = mob.level();
		return water(level, pos) && level.getBlockState(pos.above()).isAir();
	}

	/** From land: walks to one of these {@code waters} at {@code walk} blocks per second; false when no whole path leads to any. */
	boolean go(Stream<BlockPos> waters, float walk) {
		Path path = AimNavigation.toAny(mob, waters);
		going = path != null && path.canReach() && mob.getNavigation().moveTo(path, mob.speedModifier(walk));
		return going;
	}

	private @Nullable Vec3 target(Level level, double surface) {
		Vec3 here = mob.position();
		double reach = Math.max(0, plan.range() - MARGIN);
		for (int i = 0; i < 6; i++) {
			Vec3 at = here.add(random.nextInt(-STEP, STEP + 1), 0, random.nextInt(-STEP, STEP + 1));
			if (Math.hypot(at.x - home.x, at.z - home.z) <= reach && open(level, here, at, surface)) {
				return at;
			}
		}
		return null;
	}

	/**
	 * Water all the way there, just under the surface, with room for its body at the height it floats. One still over the
	 * edge it came in by has none at first: it may leave that, but not meet another.
	 */
	private boolean open(Level level, Vec3 from, Vec3 to, double surface) {
		double feet = surface - SwimDriver.draught(mob);
		if (mob.onGround()) {
			feet = Math.max(feet, from.y);
		}
		boolean clear = false;
		int steps = (int) Math.ceil(from.distanceTo(to) / LOOK);
		for (int i = 1; i <= steps; i++) {
			Vec3 at = from.lerp(to, (double) i / steps);
			if (!water(level, BlockPos.containing(at.x, surface - 0.5, at.z))) {
				return false;
			}
			boolean fits = level.noCollision(mob, mob.getDimensions(mob.getPose())
					.makeBoundingBox(at.x, feet, at.z).deflate(1.0E-3));
			if (!fits && (clear || i == steps)) {
				return false;
			}
			clear |= fits;
		}
		return true;
	}

	private static boolean water(Level level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}
}
