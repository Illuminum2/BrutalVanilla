package brutalvanilla.kit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, moves one animal in a tree: up a trunk and about its crown, from block to block, straight and without
 * gravity. A trunk is a column of logs with a free column beside it, a crown the leaves and log tops it can stand on.
 * It passes through leaves, as the crown closes round the trunk. Whoever decides where it goes ({@link ClimbDriver},
 * {@link GroundClimb}) calls {@link #tick} every tick.
 *
 * <p>It has gravity on a level step from one floor to the next, where it moves in a gait of the ground. Onto a floor one
 * block higher or lower next to it it hops, and only climbs the rest of its way. It has it for good as soon as something carries it at the end, or when no log or leaf is left round it: then it falls. The
 * way is not saved, only that it has no gravity: its owner calls {@link #resume} or gives it its gravity back.
 */
final class TreeClimb {
	/** Blocks up or down that it looks for the foot of a trunk in, as the ground routine for food. */
	private static final int LAYERS = 2;
	/** Highest climb in blocks, and the most blocks of a crown, and in and round one, looked at for a way: they only bound the cost of looking. */
	private static final int HIGHEST = 64, CROWN = 256, AROUND = 2048;
	/** Blocks up or down between two neighbouring places of a crown it still climbs. Provisional: no plan gives one. */
	private static final int STEP = 2;
	/** Ticks of a hop and how high in blocks it arches, about a jump up one block. Provisional, by eye. */
	private static final int HOP_TICKS = 10;
	private static final double HOP_ARCH = 0.4;

	/** A hop from one floor to the next. */
	private record Hop(Vec3 from, BlockPos to, int age) {
	}

	private final AnimatedMob mob;
	private final float speed;
	/** The blocks its feet still go to, in order. */
	private final Deque<BlockPos> way = new ArrayDeque<>();
	/** Without gravity, on its way or holding on to the trunk. */
	private boolean holding;
	/** On its way along a floor or hopping to the next, on its own feet. */
	private boolean level;
	private @Nullable Hop hop;

	/** @param speed blocks per second, its {@code profile.moves.climb} gait's */
	TreeClimb(AnimatedMob mob, float speed) {
		this.mob = mob;
		this.speed = speed;
	}

	/** On its way up, down or across. */
	boolean moving() {
		return hop != null || !way.isEmpty();
	}

	/** The gait it moves in: this one up, down and past what does not carry it, and one of the ground along a floor. */
	String gait(String climbing) {
		return level ? mob.rig().gaitFor(speed).name() : climbing;
	}

	/** In the {@code tree} zone: holding on to a trunk, or on leaves or a log. */
	boolean inTree() {
		return holding || inTree(feet());
	}

	/**
	 * Its feet. Where its middle is over air at the rim of a crown but its body still rests on the tree, those on what
	 * carries it, or a nudge over the edge would count as down on the ground.
	 */
	BlockPos feet() {
		BlockPos feet = mob.blockPosition();
		if (holding || !mob.onGround() || inTree(feet) || floor(feet)) {
			return feet;
		}
		return mob.mainSupportingBlockPos.filter(this::carries).map(BlockPos::above).orElse(feet);
	}

	/** Whether these feet are on leaves or a log, or among leaves. */
	boolean inTree(BlockPos feet) {
		return carries(feet.below()) || leaves(feet);
	}

	/** The first tick after a reload: one saved without gravity holds on where it is, and falls if no tree is left there. */
	void resume() {
		holding |= mob.isNoGravity();
	}

	/**
	 * Whether any animal is up a tree, out of reach from the ground: without gravity at a trunk or branch, or on leaves or
	 * logs at least two high. One on a fallen log is not.
	 */
	static boolean up(LivingEntity animal) {
		Level level = animal.level();
		BlockPos feet = animal.blockPosition();
		if (animal.isNoGravity() && !animal.onGround()) {
			return BlockPos.betweenClosedStream(feet.offset(-1, -1, -1), feet.offset(1, 1, 1))
					.anyMatch(pos -> carries(level, pos));
		}
		BlockPos under = feet.below(), lower = under.below();
		return (carries(level, under) || level.getBlockState(feet).is(BlockTags.LEAVES)) && (carries(level, lower)
				|| level.getBlockState(lower).getCollisionShape(level, lower).isEmpty());
	}

	/** Holding on where nothing carries it. */
	boolean holding() {
		return holding;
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
		// Known before the first tick, or it would show the climb for one.
		hop = hop == null ? nextHop() : hop;
		level = hop != null || along(way.peek());
		mob.setNoGravity(!level);
	}

	/** Whether a floor goes on from its own to that place. */
	private boolean along(BlockPos to) {
		BlockPos at = mob.blockPosition();
		return to.getY() == at.getY() && floor(at) && floor(to);
	}

	/** Lets go: in the air it falls. */
	void stop() {
		way.clear();
		hop = null;
		level = false;
		if (holding) {
			holding = false;
			mob.setNoGravity(false);
			mob.setSurface(null);
		}
	}

	/** Every tick: on along its way. False when it has just lost its hold and falls. */
	boolean tick() {
		return tick(true);
	}

	/** {@code goes}: false to stay where it is for this tick, holding on. */
	boolean tick(boolean goes) {
		if (!holding) {
			return true;
		}
		BlockPos next = hop != null ? hop.to : way.isEmpty() ? mob.blockPosition() : way.peek();
		if (!mob.isAlive() || !touchesTree(next) || !fits(next)) {
			stop();
			return false;
		}
		mob.setDeltaMovement(Vec3.ZERO);
		mob.resetFallDistance();
		double left = speed / AnimatedMob.TICKS_PER_SECOND;
		level &= moving();
		if (hop == null && goes) {
			hop = nextHop();
		}
		if (hop != null) {
			hop(hop);
			left = 0;
		}
		while (goes && moving() && left > 0) {
			BlockPos to = way.peek();
			Vec3 step = place(to).subtract(mob.position());
			double length = step.length();
			face(to, step);
			mob.setSurface(surface(to, step));
			level = step.y == 0 && floor(mob.blockPosition()) && floor(to);
			Vec3 at = length <= left ? place(to) : mob.position().add(step.scale(left / length));
			mob.setPos(at.x, at.y, at.z);
			left -= length;
			if (left >= 0) {
				way.remove();
				hop = nextHop();
				if (hop != null) {
					break;
				}
			}
		}
		mob.setNoGravity(!level);
		if (!moving()) {
			if (floor(mob.blockPosition())) {
				stop();
			} else {
				mob.setSurface(held(mob.blockPosition()));
			}
		}
		return true;
	}

	/** Whether it is faster on the ground than on a trunk: one that is not only crawls there, and climbs even one block. */
	private boolean hops() {
		return mob.rig().gaitSpeed(mob.rig().gaitFor(Float.MAX_VALUE)) > speed;
	}

	/** The hop its way goes on with, taken off the way; null where it goes on otherwise. */
	private @Nullable Hop nextHop() {
		if (way.size() < 2 || !hops() || !floor(mob.blockPosition())) {
			return null;
		}
		BlockPos from = mob.blockPosition();
		BlockPos over = way.remove(), to = way.peek();
		BlockPos step = to.subtract(from);
		if (Math.abs(step.getY()) == 1 && Math.abs(step.getX()) + Math.abs(step.getZ()) == 1 && floor(to)) {
			way.remove();
			return new Hop(mob.position(), to, 0);
		}
		way.addFirst(over);
		return null;
	}

	/** One tick on through the air, and down on the other floor at the end. */
	private void hop(Hop now) {
		Vec3 to = place(now.to);
		double done = (now.age + 1.0) / HOP_TICKS;
		Vec3 at = now.from.lerp(to, done).add(0, 4 * HOP_ARCH * done * (1 - done), 0);
		face(to.subtract(now.from));
		mob.setSurface(null);
		mob.setPos(at.x, at.y, at.z);
		level = true;
		hop = now.age + 1 < HOP_TICKS ? new Hop(now.from, now.to, now.age + 1) : null;
	}

	/**
	 * The foot of the nearest trunk within these blocks across, null with none. Away from a {@code threat}, only one the
	 * animal is nearer to than the threat is.
	 */
	@Nullable BlockPos foot(double within, @Nullable Vec3 threat) {
		BlockPos feet = mob.blockPosition();
		int reach = (int) Math.ceil(within) + 1;
		BlockPos best = null;
		double bestDistance = within * within;
		for (BlockPos log : BlockPos.betweenClosed(feet.offset(-reach, -LAYERS, -reach), feet.offset(reach, LAYERS, reach))) {
			if (!log(log) || !log(log.above())) {
				continue;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos foot = log.relative(side);
				double distance = foot.distSqr(feet);
				if (distance <= bestDistance && floor(foot) && !inTree(foot) && up(foot) != null && (threat == null
						|| foot.distToCenterSqr(threat) > foot.distToCenterSqr(mob.position()))) {
					best = foot;
					bestDistance = distance;
				}
			}
		}
		return best;
	}

	/** The way to the ground down the nearest trunk of its crown within these blocks, null with none. */
	@Nullable List<BlockPos> down(double range) {
		BlockPos start = feet();
		Map<BlockPos, List<BlockPos>> places = new LinkedHashMap<>();
		places.put(start, List.of());
		places.putAll(crown(start, range));
		for (var place : places.entrySet()) {
			List<BlockPos> tops = new ArrayList<>(List.of(place.getKey()));
			Direction.Plane.HORIZONTAL.forEach(side -> tops.add(place.getKey().relative(side)));
			for (BlockPos top : tops) {
				List<BlockPos> way = new ArrayList<>(place.getValue());
				BlockPos at = top;
				while (fits(at) && way.size() < HIGHEST + CROWN) {
					way.add(at);
					if (floor(at) && !inTree(at)) {
						return way;
					}
					at = at.below();
					if (!leaves(at) && besideLog(at) == null) {
						break;
					}
				}
			}
		}
		return null;
	}

	/**
	 * The way to a place to hang under a branch, null with none: the nearest place of its crown with one right overhead,
	 * else out from the trunk just under the crown. Empty when it is at one.
	 */
	@Nullable List<BlockPos> toBranch(BlockPos home, double range) {
		if (underBranch(mob.blockPosition())) {
			return List.of();
		}
		for (var place : crown(home, range).entrySet()) {
			if (underBranch(place.getKey())) {
				return place.getValue();
			}
		}
		List<BlockPos> down = down(range);
		for (int i = 0; down != null && i < down.size(); i++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos out = down.get(i).relative(side);
				if (carries(down.get(i).above()) && underBranch(out)) {
					List<BlockPos> way = new ArrayList<>(down.subList(0, i + 1));
					way.add(out);
					return way;
				}
			}
		}
		return null;
	}

	/** The shortest way through free blocks and leaves to a place of the tree that carries it, null with none. */
	@Nullable List<BlockPos> toFloor() {
		return round(at -> inTree(at) && floor(at));
	}

	/** The shortest such way to the ground, null with none: round the branches where {@link #down} finds none straight down. */
	@Nullable List<BlockPos> toGround() {
		return round(at -> !inTree(at) && floor(at));
	}

	private @Nullable List<BlockPos> round(Predicate<BlockPos> there) {
		BlockPos start = feet();
		Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
		cameFrom.put(start, start);
		Deque<BlockPos> open = new ArrayDeque<>(List.of(start));
		while (!open.isEmpty() && cameFrom.size() < AROUND) {
			BlockPos at = open.remove();
			if (there.test(at)) {
				Deque<BlockPos> way = new ArrayDeque<>();
				for (BlockPos step = at; !step.equals(start); step = cameFrom.get(step)) {
					way.push(step);
				}
				return List.copyOf(way);
			}
			for (Direction side : Direction.values()) {
				BlockPos next = at.relative(side);
				if (!cameFrom.containsKey(next) && fits(next) && touchesTree(next)) {
					cameFrom.put(next, at);
					open.add(next);
				}
			}
		}
		return null;
	}

	/** Whether an animal here can grip leaves or a log right above it, off the ground and with no trunk in its way. */
	boolean underBranch(BlockPos feet) {
		return carries(feet.above()) && !leaves(feet) && fits(feet) && besideLog(feet) == null
				&& (inTree(feet) || !floor(feet));
	}

	/**
	 * The way up the trunk beside these feet, null with none: up along the logs, on through the leaves over it to the top of
	 * them, or onto the trunk's own top when it is bare. Under something solid it ends there, holding on.
	 */
	@Nullable List<BlockPos> up(BlockPos foot) {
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
		BlockPos start = feet();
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
		return near(feet(), true);
	}

	/** Whether something carries it in this block, so that it need not hold on. */
	boolean floor(BlockPos feet) {
		BlockPos under = feet.below();
		return !leaves(feet) && !level().getBlockState(under).getCollisionShape(level(), under).isEmpty();
	}

	/**
	 * Where its feet are in a block: in the middle on a floor, against the bark on a trunk. At the foot of one it comes
	 * down as far out as its body behind it needs, where there is room.
	 */
	private Vec3 place(BlockPos feet) {
		Vec3 middle = Vec3.atBottomCenterOf(feet);
		Direction bark = besideLog(feet);
		if (bark == null) {
			return middle;
		}
		if (!floor(feet)) {
			return middle.add(bark.getUnitVec3().scale(Math.max(0, 0.5 - mob.getBbWidth() / 2)));
		}
		Vec3 out = middle.add(bark.getOpposite().getUnitVec3().scale(Math.max(0, (mob.bodyLength() - 1) / 2)));
		boolean room = !inTree(feet) && floor(BlockPos.containing(out))
				&& level().noCollision(mob, mob.getBoundingBox().move(out.subtract(mob.position())));
		return room ? out : middle;
	}

	/** Turns to where it goes, going up to the bark and going down away from it, as it steps off there. */
	private void face(BlockPos to, Vec3 step) {
		Vec3 ahead = step;
		if (step.horizontalDistance() < Math.abs(step.y)) {
			Direction bark = besideLog(to);
			ahead = bark == null ? step : (step.y > 0 ? bark : bark.getOpposite()).getUnitVec3();
		}
		face(ahead);
	}

	/** What carries it on this step: the trunk's or crown's side it goes along, null on or over the rim of a floor. */
	private @Nullable Surface surface(BlockPos to, Vec3 step) {
		if (step.lengthSqr() < 1.0E-6) {
			return mob.surface();
		}
		Direction heading = Direction.getApproximateNearest(step);
		return heading.getAxis().isHorizontal() && floor(to) ? null : trunk(mob.blockPosition(), to, heading);
	}

	/** What it holds on to as it stays here: the trunk beside it, null with none, as under a branch. */
	private @Nullable Surface held(BlockPos feet) {
		Surface now = mob.surface();
		Surface held = trunk(feet, feet, now == null ? Direction.UP : now.heading());
		return held != null && log(feet.relative(held.towards())) ? held : null;
	}

	/** The side of either block it goes along: the one it is on already before others, a log before leaves; null with none. */
	private @Nullable Surface trunk(BlockPos from, BlockPos to, Direction heading) {
		Surface now = mob.surface();
		return Direction.Plane.HORIZONTAL.stream().filter(side -> side.getAxis() != heading.getAxis())
				.filter(side -> carries(from.relative(side)) || carries(to.relative(side)))
				.min(Comparator.comparing((Direction side) -> !log(from.relative(side)) && !log(to.relative(side)))
						.thenComparing(side -> now == null || side != now.towards()))
				.map(side -> new Surface(side, heading)).orElse(null);
	}

	/** Turns this way, whatever its height. */
	void face(Vec3 ahead) {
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

	/** The side of these feet a log is on, null with none. */
	private @Nullable Direction besideLog(BlockPos feet) {
		return Direction.Plane.HORIZONTAL.stream().filter(side -> log(feet.relative(side))).findFirst().orElse(null);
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
		return carries(level(), pos);
	}

	private static boolean carries(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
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
