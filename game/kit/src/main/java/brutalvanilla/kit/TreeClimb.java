package brutalvanilla.kit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, moves one animal in a tree: up a trunk and about its crown, from block to block, straight and without
 * gravity. A trunk is a column of logs with a free column beside it, a crown the leaves and log tops it can stand on.
 * It passes through leaves, as the crown closes round the trunk. Whoever decides where it goes ({@link ClimbDriver})
 * calls {@link #tick} every tick.
 *
 * <p>It has gravity again as soon as something carries it, or when no log or leaf is left round it: then it falls. The
 * way is not saved, so its owner has to give a reloaded animal its gravity back.
 */
final class TreeClimb {
	/** Highest climb in blocks, and the most crown blocks looked at for a way: they only bound the cost of looking. */
	private static final int HIGHEST = 64, CROWN = 256;
	/** Blocks up or down between two neighbouring places of a crown it still climbs. Provisional: no plan gives one. */
	private static final int STEP = 2;
	private final AnimatedMob mob;
	private final float speed;
	/** The blocks its feet still go to, in order. */
	private final Deque<BlockPos> way = new ArrayDeque<>();
	/** Without gravity, on its way or holding on to the trunk. */
	private boolean holding;

	/** @param speed blocks per second, its {@code profile.moves.climb} gait's */
	TreeClimb(AnimatedMob mob, float speed) {
		this.mob = mob;
		this.speed = speed;
	}

	/** On its way up, down or across. */
	boolean moving() {
		return !way.isEmpty();
	}

	/** In the {@code tree} zone: holding on to a trunk, or on leaves or a log. */
	boolean inTree() {
		return holding || carries(mob.blockPosition().below()) || leaves(mob.blockPosition());
	}

	void go(List<BlockPos> to) {
		way.clear();
		way.addAll(to);
		if (!moving()) {
			return;
		}
		mob.getNavigation().stop();
		mob.stopMove();
		holding = true;
		mob.setNoGravity(true);
	}

	/** Lets go: in the air it falls. */
	void stop() {
		way.clear();
		if (holding) {
			holding = false;
			mob.setNoGravity(false);
		}
	}

	/** Every tick: on along its way. False when it has just lost its hold and falls. */
	boolean tick() {
		if (!holding) {
			return true;
		}
		BlockPos next = way.isEmpty() ? mob.blockPosition() : way.peek();
		if (!mob.isAlive() || !touchesTree(next) || !fits(next)) {
			stop();
			return false;
		}
		mob.setDeltaMovement(Vec3.ZERO);
		mob.resetFallDistance();
		double left = speed / AnimatedMob.TICKS_PER_SECOND;
		while (moving() && left > 0) {
			BlockPos to = way.peek();
			Vec3 step = place(to).subtract(mob.position());
			double length = step.length();
			face(to, step);
			Vec3 at = length <= left ? place(to) : mob.position().add(step.scale(left / length));
			mob.setPos(at.x, at.y, at.z);
			left -= length;
			if (left >= 0) {
				way.remove();
			}
		}
		if (!moving() && floor(mob.blockPosition())) {
			stop();
		}
		return true;
	}

	/**
	 * The way up the trunk beside it, null with none: up along the logs, on through the leaves over it to the top of
	 * them, or onto the trunk's own top when it is bare. Under something solid it ends there, holding on.
	 */
	@Nullable List<BlockPos> up() {
		BlockPos foot = mob.blockPosition();
		for (Direction towards : Direction.Plane.HORIZONTAL) {
			if (!log(foot.relative(towards)) || !log(foot.above().relative(towards))) {
				// A stump or a fallen log is no trunk.
				continue;
			}
			List<BlockPos> up = new ArrayList<>();
			BlockPos at = foot;
			while (up.size() < HIGHEST && fits(at.above())) {
				BlockPos above = at.above();
				boolean trunk = log(above.relative(towards));
				if (!trunk && !leaves(at) && !leaves(above)) {
					if (!carries(at.below()) && fits(above.relative(towards))) {
						up.add(above);
						up.add(above.relative(towards));
					}
					break;
				}
				up.add(above);
				at = above;
			}
			if (!up.isEmpty()) {
				return up;
			}
		}
		return null;
	}

	/** Each place of the crown it can get to within {@code range} blocks across of {@code home}, with the way there. */
	Map<BlockPos, List<BlockPos>> crown(BlockPos home, double range) {
		BlockPos start = mob.blockPosition();
		Map<BlockPos, List<BlockPos>> ways = new LinkedHashMap<>();
		ways.put(start, List.of());
		Deque<BlockPos> open = new ArrayDeque<>(ways.keySet());
		while (!open.isEmpty() && ways.size() < CROWN) {
			BlockPos from = open.remove();
			for (Direction side : Direction.Plane.HORIZONTAL) {
				for (int dy = -STEP; dy <= STEP; dy++) {
					BlockPos to = from.relative(side).above(dy);
					if (ways.containsKey(to) || Math.hypot(to.getX() - home.getX(), to.getZ() - home.getZ()) > range
							|| leaves(to) || !carries(to.below())) {
						continue;
					}
					// Up its own column and across, or across and down the other one.
					List<BlockPos> way = new ArrayList<>(ways.get(from));
					for (int y = 1; y <= dy; y++) {
						way.add(from.above(y));
					}
					for (int y = Math.max(dy, 0); y >= dy; y--) {
						way.add(from.relative(side).above(y));
					}
					if (way.subList(ways.get(from).size(), way.size()).stream().allMatch(this::fits)) {
						ways.put(to, way);
						open.add(to);
					}
				}
			}
		}
		ways.remove(start);
		return Collections.unmodifiableMap(ways);
	}

	/** Leaves on the block it is in or next to it, which it can reach to eat. */
	boolean leavesInReach() {
		return near(mob.blockPosition(), true);
	}

	/** Whether something carries it in this block, so that it need not hold on. */
	boolean floor(BlockPos feet) {
		BlockPos under = feet.below();
		return !leaves(feet) && !level().getBlockState(under).getCollisionShape(level(), under).isEmpty();
	}

	/** Where its feet are in a block: in the middle on a floor, against the bark on a trunk. */
	private Vec3 place(BlockPos feet) {
		Vec3 middle = Vec3.atBottomCenterOf(feet);
		if (!floor(feet)) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (log(feet.relative(side))) {
					return middle.add(side.getUnitVec3().scale(Math.max(0, 0.5 - mob.getBbWidth() / 2)));
				}
			}
		}
		return middle;
	}

	/** Turns to where it goes, or going up or down to the bark. */
	private void face(BlockPos to, Vec3 step) {
		Vec3 ahead = step;
		if (step.horizontalDistance() < Math.abs(step.y)) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (log(to.relative(side))) {
					ahead = side.getUnitVec3();
					break;
				}
			}
		}
		if (ahead.horizontalDistanceSqr() > 1.0E-6) {
			float yaw = (float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90.0F;
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}
	}

	/** Whether its body has room with its feet in this block; leaves give way. */
	private boolean fits(BlockPos feet) {
		for (int y = 0; y < Math.ceil(mob.getBbHeight()); y++) {
			BlockPos pos = feet.above(y);
			BlockState state = level().getBlockState(pos);
			if (!state.is(BlockTags.LEAVES) && !state.getCollisionShape(level(), pos).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	private boolean touchesTree(BlockPos feet) {
		return near(feet, false);
	}

	private boolean near(BlockPos feet, boolean leavesOnly) {
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 1, 1))) {
			if (leavesOnly ? leaves(pos) : carries(pos)) {
				return true;
			}
		}
		return false;
	}

	private boolean carries(BlockPos pos) {
		return log(pos) || leaves(pos);
	}

	private boolean log(BlockPos pos) {
		return level().getBlockState(pos).is(BlockTags.LOGS);
	}

	private boolean leaves(BlockPos pos) {
		return level().getBlockState(pos).is(BlockTags.LEAVES);
	}

	private Level level() {
		return mob.level();
	}
}
