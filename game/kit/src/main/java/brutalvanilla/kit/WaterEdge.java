package brutalvanilla.kit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.function.Predicate;

/**
 * The bank as a hunter sees it that strikes from the water and can leave it (the crocodile): what stands there within a
 * lunge counts as in the shallows, it lies in wait where the water comes nearest to what stands further off, and it takes
 * its kill back in.
 */
final class WaterEdge {
	/** Provisional: blocks from its middle to prey on the bank at which it bursts out. */
	static final double LUNGE = 4.5;
	/** Provisional: blocks at which it notices an animal on land and drifts towards it. */
	static final double NOTICES = 16;
	/** Provisional: ticks its burst carries it on over land. */
	static final int CARRIES = 20;
	/** Provisional: blocks per second it drags its kill back over the edge. */
	static final double DRAGS = 1;
	/** Provisional: blocks from the water within which prey stands at its edge. */
	private static final int BESIDE = 2;
	/** Blocks around an animal on land, or its kill, in which it looks for water, and layers up and down. */
	private static final int LOOKS = 8, LAYERS = 2;

	private WaterEdge() {
	}

	/** Whether an animal on land stands at the edge: at most 75 blocks are looked at. */
	static boolean at(Entity other) {
		BlockPos feet = other.blockPosition();
		Level level = other.level();
		if (!other.onGround() || Wading.water(level, feet)) {
			return false;
		}
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-BESIDE, -2, -BESIDE), feet.offset(BESIDE, 0, BESIDE))) {
			if (Wading.surface(level, pos)) {
				return true;
			}
		}
		return false;
	}

	/** The surface water nearest to a point, in one of these zones for this animal; null with none near. At most 1445 blocks. */
	static @Nullable Vec3 nearest(AnimatedMob mob, BlockPos to, Set<String> zones) {
		Predicate<BlockPos> fits = pos -> Wading.surface(mob.level(), pos) && zones.contains(
				SwimDriver.zoneAt(mob.level(), Vec3.atBottomCenterOf(pos), mob.getBbHeight(), GroundSite.GRASS));
		BlockPos found = KillCarry.nearest(to, LOOKS, LAYERS, fits);
		return found == null ? null : Vec3.atBottomCenterOf(found);
	}
}
