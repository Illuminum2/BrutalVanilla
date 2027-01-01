package brutalvanilla.kit;

import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The game's walking, for any width. It sends a mob to a point half its whole blocks of width from the middle of each
 * path node, but calls the node reached only less than half its width from that middle. For a width of exactly 1 or 2
 * blocks both are the same distance, so a mob that stands on the point never gets there and stays (#385). Here it has
 * also reached a node once it stands where the path sends it.
 *
 * <p>The game also misses steps that are too high to walk up. It takes the ground under thin snow for the height of a
 * node, looks for a wide mob's node only at one corner of its body, where the ground may lie lower, and calls such a node
 * reached before the mob is up there. The mob then pushed against the step for good; here it jumps. One that flees
 * jumps before it runs into a step, as its hunter does ({@link HuntWay}): else it would stand there for half a second.
 *
 * <p>For the same reason the game lets a wide mob turn for the next node too early. Where that would take it over a drop,
 * it goes on to the point here first. From there the next point may lie diagonally over a corner with nothing under a
 * body one block wide but lava or a drop: it goes there by the two straight sides instead.
 */
final class AimNavigation extends GroundPathNavigation {
	/** Blocks along each axis from the point it is sent to at which it is there. */
	private static final double THERE = 0.1;
	/** Blocks from the point it is sent to within which the game may let it turn for the next. */
	private static final double TURNS = 2;
	/** Blocks a body that ends at a block's edge stays short of the next one. */
	private static final double EDGE = 1.0E-4;

	/** Blocks up that the game's jump takes a mob. */
	private static final double JUMP = 1.2;

	/**
	 * Places, the nearest first, that one search looks for a way to at once: enough for the edge of a pool where a wide
	 * body has no room and for the water behind it. Provisional, for its cost.
	 */
	static final int PLACES = 100;

	/** Nodes of its way from the next on that it looks at for a step up: at a run it jumps two blocks before one. */
	private static final int LOOKS_ON = 3;
	/** Blocks in front of it at which it jumps up a step, and the ticks its jump takes to get a block up: a run needs more. */
	private static final double STEP_AHEAD = 0.4, RISES = 3;

	/** Blocks beside and above a point within which it is over it: a jump takes it a block and a quarter up. */
	private static final double OVER = 0.5, PASSES_OVER = 1.5;

	/** Where it goes before the next node, and on which path; null with nothing between. */
	private @Nullable Vec3 via;
	private @Nullable Path viaOn;

	AimNavigation(Mob mob, Level level) {
		super(mob, level);
	}

	/** No way of one that floats leads through water with a lid on it: the game leads a body below a block high there. */
	@Override
	protected PathFinder createPathFinder(int maxVisitedNodes) {
		nodeEvaluator = new WalkNodeEvaluator() {
			@Override
			public PathType getPathType(PathfindingContext context, int x, int y, int z) {
				PathType type = super.getPathType(context, x, y, z);
				return type == PathType.WATER && canFloat() && Breath.lidded(context.level(), new BlockPos(x, y, z))
						? PathType.BLOCKED : type;
			}
		};
		return new PathFinder(nodeEvaluator, maxVisitedNodes);
	}

	/**
	 * The way to the one of the first {@link #PLACES} of these it gets to at least cost, {@link Path#getTarget} says which;
	 * where that cannot be reached, as near as it gets, and null with no places. The nearest place alone may have none: a
	 * path's node covers the blocks a wide body needs to the east and south of it, so along the west and north of what it
	 * goes to that body has room only a block further in. One search for all of them, not one each.
	 */
	static @Nullable Path toAny(Mob mob, Stream<BlockPos> places) {
		return mob.getNavigation().createPath(places.limit(PLACES).map(BlockPos::immutable).collect(Collectors.toSet()), 0);
	}

	/** Where its way leads, also one it was given without a search ({@link RunWay}): the game remembers searches only. */
	@Override
	public @Nullable BlockPos getTargetPos() {
		return path == null ? super.getTargetPos() : path.getTarget();
	}

	/** As the ground beside its way changed: to where it goes now, not to where the game last searched a way. */
	@Override
	public void recomputePath() {
		BlockPos to = getTargetPos();
		if (to == null || to.equals(super.getTargetPos()) || !canUpdatePath()) {
			super.recomputePath();
			return;
		}
		path = null;
		path = createPath(to, 0);
	}

	@Override
	public void tick() {
		if (!isDone() && mob instanceof AnimatedMob animal && animal.groundActions != null
				&& !animal.groundActions.follow(path)) {
			stop();
			mob.getMoveControl().setWait();
			return;
		}
		if (!isDone() && via == null && flees() && passes()) {
			path.advance();
		}
		super.tick();
		if (!isDone() && via != null && viaOn == path) {
			mob.getMoveControl().setWantedPosition(via.x, via.y, via.z, speedModifier);
		}
		if (!isDone() && mob instanceof AnimatedMob animal && animal.groundActions != null
				&& animal.groundActions.turningToStroll()) {
			return;
		}
		if (!isDone() && mob.onGround() && (mob.horizontalCollision && higher(path.getNextNodeIndex()) || flees() && stepsUp())
				&& (!(mob instanceof AnimatedMob animal) || animal.defenceGuard == null || animal.defenceGuard.permits(null))) {
			mob.getJumpControl().jump();
		}
	}

	/**
	 * Whether it is over the next point, on a step above or in the air, and may go on to the one after. The game calls a
	 * point a block lower not reached, and none in the air: on a slope an animal at a run turned back at every step.
	 */
	private boolean passes() {
		if (path.getNextNodeIndex() + 1 >= path.getNodeCount()) {
			return false;
		}
		Vec3 aim = path.getNextEntityPos(mob);
		double above = mob.getY() - aim.y;
		return above >= 0 && above <= PASSES_OVER && aim.subtract(mob.position()).horizontalDistance() < OVER && !cutsCorner(aim);
	}

	/** Whether one of the next nodes lies up a step that it is about to run into: it may be there before it turns to that node. */
	private boolean stepsUp() {
		int next = path.getNextNodeIndex();
		double ahead = Math.max(STEP_AHEAD, RISES * mob.getKnownSpeed().horizontalDistance());
		return IntStream.range(next, Math.min(next + LOOKS_ON, path.getNodeCount()))
				.filter(node -> path.getNode(node).y > mob.getY() && higher(node)).limit(1)
				.anyMatch(node -> StraightWay.stepAhead(mob, path.getEntityPosAtNode(mob, node), ahead));
	}

	private boolean flees() {
		return mob instanceof AnimatedMob animal && animal.flight() != null;
	}

	private boolean higher(int node) {
		return getGroundY(path.getEntityPosAtNode(mob, node)) - mob.getY() > mob.maxUpStep();
	}

	@Override
	protected void followThePath() {
		if (via != null && viaOn == path && !there(via)) {
			doStuckDetection(getTempMobPos());
			return;
		}
		via = null;
		Vec3 aim = path.getNextEntityPos(mob);
		if (there(aim)) {
			path.advance();
			if (!path.isDone()) {
				via = aside(aim, path.getNextEntityPos(mob));
				viaOn = path;
				if (via != null) {
					return;
				}
			}
		}
		if (path.isDone()) {
			return;
		}
		if (cutsCorner(aim)) {
			doStuckDetection(getTempMobPos());
		} else {
			super.followThePath();
		}
	}

	private boolean there(Vec3 point) {
		return Math.abs(point.x - mob.getX()) < THERE && Math.abs(point.z - mob.getZ()) < THERE
				&& Math.abs(point.y - mob.getY()) < getMaxVerticalDistanceToWaypoint();
	}

	/** Whether the next point of its way lies higher than the game's own jump takes it. */
	boolean hops() {
		return !isDone() && path.getNextEntityPos(mob).y - mob.getY() > JUMP;
	}

	/** The corner to go by where nothing would carry its body on the diagonal to the next point; null with no need or none. */
	private @Nullable Vec3 aside(Vec3 from, Vec3 to) {
		if (mob.getBbWidth() < 1 || from.x == to.x || from.z == to.z || from.y != to.y || carried(from, to)) {
			return null;
		}
		return Stream.of(new Vec3(to.x, from.y, from.z), new Vec3(from.x, from.y, to.z))
				.filter(corner -> carried(from, corner) && carried(corner, to)).findFirst().orElse(null);
	}

	/** Whether something solid lies under some part of its body all the way. */
	private boolean carried(Vec3 from, Vec3 to) {
		double reach = mob.getBbWidth() / 2 - EDGE;
		if (mob instanceof AnimatedMob animal && animal.groundActions != null
				&& !animal.groundActions.corridor(from, to, reach)) {
			return false;
		}
		int steps = Mth.ceil(from.distanceTo(to) * 4);
		return IntStream.rangeClosed(0, steps).mapToObj(i -> from.lerp(to, (double) i / steps).add(0, -0.5, 0))
				.allMatch(at -> BlockPos.betweenClosedStream(BlockPos.containing(at.add(-reach, 0, -reach)),
						BlockPos.containing(at.add(reach, 0, reach)))
						.anyMatch(pos -> !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()));
	}

	/** Whether a wide mob near this point would leave safe ground if it turned for the next one now. */
	private boolean cutsCorner(Vec3 aim) {
		int next = path.getNextNodeIndex() + 1;
		return mob.getBbWidth() >= 1 && next < path.getNodeCount()
				&& aim.subtract(mob.position()).horizontalDistance() < TURNS
				&& !StraightWay.safe(mob, path.getEntityPosAtNode(mob, next));
	}

	/** The highest ground under the whole body, with the snow that lies there. */
	@Override
	protected double getGroundY(Vec3 target) {
		double reach = mob.getBbWidth() / 2 - EDGE;
		if (mob instanceof AnimatedMob animal && animal.groundActions != null
				&& !animal.groundActions.corridor(target, target, reach)) {
			return target.y;
		}
		return BlockPos.betweenClosedStream(BlockPos.containing(target.add(-reach, 0, -reach)),
				BlockPos.containing(target.add(reach, 0, reach))).mapToDouble(this::ground).max().orElseThrow();
	}

	private double ground(BlockPos at) {
		BlockState state = level.getBlockState(at);
		VoxelShape cover = state.getCollisionShape(level, at);
		return cover.isEmpty() || state.is(BlockTags.DOORS) ? super.getGroundY(Vec3.atBottomCenterOf(at))
				: at.getY() + cover.max(Direction.Axis.Y);
	}
}
