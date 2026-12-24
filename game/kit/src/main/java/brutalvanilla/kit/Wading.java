package brutalvanilla.kit;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a wader, a bird whose legs get wet and whose belly stays dry ({@link BodyShape#belly}), stands and fishes. Most
 * water is a whole block deep and comes over its back, so it fishes that from the bank. Every other animal keeps the
 * zones of {@link SwimDriver#zoneAt}.
 */
final class Wading {
	/** What may lie on the ground it stands on, in blocks, such as snow. */
	private static final double COVER = 0.5;

	/** Provisional: blocks from one zone within which a hunter bound to it still gets at what is in the next. */
	private static final int BESIDE = 2;

	private Wading() {
	}

	/** The zone at a point, where for a wader water over its belly is no shallows. */
	static String zoneAt(AnimatedMob mob, Vec3 at, GroundSite site) {
		String zone = SwimDriver.zoneAt(mob.level(), at, mob.getBbHeight(), site);
		BlockPos pos = BlockPos.containing(at);
		if (!wades(mob) || !water(mob.level(), pos)) {
			return zone;
		}
		return thin(mob, pos) ? "shallows" : zone.equals("shallows") ? "water" : zone;
	}

	/** The zone it fishes in standing at a point: for a wader the bank's edge is as good as the shallows. */
	static String standingAt(AnimatedMob mob, Vec3 at, GroundSite site) {
		// Half a block up, as mud or a path leaves the feet in its own block.
		BlockPos feet = BlockPos.containing(at.add(0, 0.5, 0));
		boolean edge = wades(mob) && !water(mob.level(), BlockPos.containing(at)) && stands(mob.level(), feet)
				&& BlockPos.betweenClosedStream(feet.offset(-1, -1, -1), feet.offset(1, -1, 1))
						.anyMatch(pos -> surface(mob.level(), pos));
		return edge ? "shallows" : zoneAt(mob, at, site);
	}

	/** The zone of a catch in the top block of water at a point: for a wader what it reaches from the bank is shallows. */
	static String catchAt(AnimatedMob mob, Vec3 at, GroundSite site) {
		return bank(mob, BlockPos.containing(at)) != null ? "shallows" : zoneAt(mob, at, site);
	}

	/** The feet nearest a wader on the bank beside this top block of water; null with none, or where it can stand in it. */
	static @Nullable BlockPos bank(AnimatedMob mob, BlockPos pos) {
		if (!wades(mob) || !surface(mob.level(), pos) || thin(mob, pos)) {
			return null;
		}
		BlockPos nearest = null;
		for (BlockPos feet : BlockPos.betweenClosed(pos.offset(-1, 1, -1), pos.offset(1, 1, 1))) {
			if (stands(mob.level(), feet) && (nearest == null
					|| feet.distToCenterSqr(mob.position()) < nearest.distToCenterSqr(mob.position()))) {
				nearest = feet.immutable();
			}
		}
		return nearest;
	}

	private static boolean wades(AnimatedMob mob) {
		return !Float.isNaN(mob.shape().belly());
	}

	/** Whether a point is in one of these zones for this animal, or so near to one that it could snatch what is there. */
	static boolean beside(AnimatedMob mob, Vec3 at, Set<String> zones) {
		if (zones.contains(zoneAt(mob, at, GroundSite.GRASS))) {
			return true;
		}
		BlockPos pos = BlockPos.containing(at);
		return BlockPos.betweenClosedStream(pos.offset(-BESIDE, -1, -BESIDE), pos.offset(BESIDE, 1, BESIDE))
				.anyMatch(near -> (water(mob.level(), near) || stands(mob.level(), near))
						&& zones.contains(zoneAt(mob, Vec3.atBottomCenterOf(near), GroundSite.GRASS)));
	}

	/** Water one block deep or less that leaves its belly dry. */
	private static boolean thin(AnimatedMob mob, BlockPos pos) {
		Level level = mob.level();
		if (!surface(level, pos)) {
			return false;
		}
		double floor = top(level, pos);
		if (floor == 0 && water(level, pos.below()) && top(level, pos.below()) < 1) {
			return false;
		}
		FluidState fluid = level.getFluidState(pos);
		return fluid.getHeight(level, pos) - floor <= mob.shape().belly() * mob.getBbWidth() / mob.shape().side();
	}

	/** Dry feet on something solid. */
	private static boolean stands(Level level, BlockPos feet) {
		return !water(level, feet) && top(level, feet) <= COVER && top(level, feet.below()) > COVER;
	}

	/** How high in its block what stands there reaches, 0 with nothing. */
	private static double top(Level level, BlockPos pos) {
		var shape = level.getBlockState(pos).getCollisionShape(level, pos);
		return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
	}

	private static boolean surface(Level level, BlockPos pos) {
		return water(level, pos) && !water(level, pos.above());
	}

	private static boolean water(Level level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}
}
