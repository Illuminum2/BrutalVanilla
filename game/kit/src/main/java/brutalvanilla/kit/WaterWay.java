package brutalvanilla.kit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.phys.Vec3;

/**
 * A way through the water round what stops a swimmer that goes straight (#385, #448): block by block with room for its
 * whole body, at the height it floats, or for one that dives also up and down. {@link SwimDriver} asks for one only once
 * something is in its way.
 * shortcut: it keeps clear of blocks, not of other animals, and gives up past {@link #MOST} blocks looked at.
 */
final class WaterWay {
	/** Provisional: blocks from its start it looks, and how many at most. */
	private static final int REACH = 24, MOST = 1500;
	/** Blocks between two looks along a straight stretch; at half a block it misses a corner just ahead. */
	private static final double STEP = 0.2;

	private record Open(BlockPos pos, double cost, double guess) {}

	private WaterWay() {}

	/**
	 * The turning points from the mob to {@code to}, without its start and {@code to} itself; empty when none is found
	 * or needed.
	 *
	 * @param dives whether it swims below the surface too; else it floats, and stands where the water is too thin for that
	 * @param draught blocks its feet are below the surface where it swims highest: a diver does not get over a shelf with
	 *     less water
	 */
	static List<Vec3> find(AnimatedMob mob, Vec3 to, boolean dives, double draught) {
		int top = (int) SwimDriver.surface(mob.level(), mob.position()) - 1;
		BlockPos start = dives ? mob.blockPosition() : mob.blockPosition().atY(top);
		BlockPos goal = dives ? BlockPos.containing(to) : BlockPos.containing(to.x, top, to.z);
		// From a block's floor to its feet.
		double above = dives ? SwimDriver.IN_BLOCK : Math.max(0, 1 - draught);
		return goal.equals(start) ? List.of() : find(mob, start, goal::equals, pos -> pos.distManhattan(goal), dives, above,
				dives ? draught : 0);
	}

	/** The turning points afloat to the nearest of these blocks of water, and the last of them there; empty when none is found. */
	static List<Vec3> afloat(AnimatedMob mob, Predicate<BlockPos> there, double draught) {
		int top = (int) SwimDriver.surface(mob.level(), mob.position()) - 1;
		return find(mob, mob.blockPosition().atY(top), there, pos -> 0, false, Math.max(0, 1 - draught), 0);
	}

	private static List<Vec3> find(AnimatedMob mob, BlockPos start, Predicate<BlockPos> there, ToIntFunction<BlockPos> left,
			boolean dives, double above, double draught) {
		// A body wider than its block may lie where the middle of that block has no room for it.
		boolean centred = fits(mob, start, above, draught)
				&& straight(mob, mob.position(), feet(mob, start, above, draught));
		Map<BlockPos, BlockPos> from = new HashMap<>();
		Map<BlockPos, Double> costs = new HashMap<>();
		PriorityQueue<Open> open = new PriorityQueue<>(Comparator.comparingDouble(Open::guess));
		open.add(new Open(start, 0, 0));
		costs.put(start, 0.0);
		for (int looked = 0; looked < MOST && !open.isEmpty(); looked++) {
			Open next = open.poll();
			if (there.test(next.pos)) {
				return turns(mob, next.pos, from, above, draught, centred);
			}
			if (next.cost > costs.get(next.pos)) {
				continue;
			}
			for (Direction side : Direction.values()) {
				BlockPos pos = next.pos.relative(side);
				double cost = next.cost + 1;
				if (!dives && side.getAxis() == Direction.Axis.Y || pos.distManhattan(start) > 2 * REACH
						|| Math.max(Math.abs(pos.getX() - start.getX()), Math.abs(pos.getZ() - start.getZ())) > REACH
						|| cost >= costs.getOrDefault(pos, Double.POSITIVE_INFINITY) || !fits(mob, pos, above, draught)
						|| !centred && next.pos.equals(start) && !straight(mob, mob.position(),
								feet(mob, pos, above, draught))) {
					continue;
				}
				costs.put(pos, cost);
				from.put(pos, next.pos);
				open.add(new Open(pos, cost, cost + left.applyAsInt(pos)));
			}
		}
		return List.of();
	}

	/**
	 * From where it is over its blocks, without those it can cut straight past; over the start's own only if it is
	 * {@code centred}.
	 */
	private static List<Vec3> turns(AnimatedMob mob, BlockPos goal, Map<BlockPos, BlockPos> from, double above,
			double draught, boolean centred) {
		List<Vec3> way = new ArrayList<>();
		for (BlockPos pos = goal; pos != null; pos = from.get(pos)) {
			way.addFirst(feet(mob, pos, above, draught));
		}
		if (!centred) {
			way.removeFirst();
		}
		way.addFirst(mob.position());
		List<Vec3> turns = new ArrayList<>();
		int at = 0;
		while (at < way.size() - 1) {
			int next = way.size() - 1;
			while (next > at + 1 && !straight(mob, way.get(at), way.get(next))) {
				next--;
			}
			turns.add(way.get(next));
			at = next;
		}
		return turns;
	}

	private static boolean straight(AnimatedMob mob, Vec3 from, Vec3 to) {
		int steps = (int) Math.ceil(from.distanceTo(to) / STEP);
		for (int i = 1; i < steps; i++) {
			if (!fits(mob, from.lerp(to, (double) i / steps))) {
				return false;
			}
		}
		return true;
	}

	private static Vec3 feet(AnimatedMob mob, BlockPos pos, double above, double draught) {
		Vec3 floor = Vec3.atBottomCenterOf(pos);
		return new Vec3(floor.x, Math.min(floor.y + above, SwimDriver.surface(mob.level(), floor) - draught), floor.z);
	}

	private static boolean fits(AnimatedMob mob, BlockPos pos, double above, double draught) {
		return mob.level().getFluidState(pos).is(FluidTags.WATER) && fits(mob, feet(mob, pos, above, draught));
	}

	/** Whether its feet are in water there and its body in no block. */
	private static boolean fits(AnimatedMob mob, Vec3 feet) {
		return mob.level().getFluidState(BlockPos.containing(feet)).is(FluidTags.WATER)
				&& mob.level().noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(feet).deflate(1.0E-3));
	}
}
